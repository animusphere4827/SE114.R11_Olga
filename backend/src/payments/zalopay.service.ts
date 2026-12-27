import {
    BadGatewayException, BadRequestException, ConflictException,
    ForbiddenException, Injectable, NotFoundException, ServiceUnavailableException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { createHmac, timingSafeEqual } from 'node:crypto';
import type { User } from '../generated/prisma/client';
import { Env } from '../config/env';
import { PrismaService } from '../prisma/prisma.service';
import { NotificationsService } from '../notifications/notifications.service';

@Injectable()
export class ZaloPayService {
    constructor(
        private readonly prisma: PrismaService,
        private readonly config: ConfigService<Env, true>,
        private readonly notifications: NotificationsService,
    ) { }

    private hmac(key: string, data: string) {
        return createHmac('sha256', key).update(data).digest('hex');
    }

    /** R18: so MAC với thời gian hằng, tránh dò MAC qua độ trễ phản hồi. */
    private macEquals(expected: string, actual: unknown): boolean {
        if (typeof actual !== 'string') return false;
        const a = Buffer.from(expected, 'utf8');
        const b = Buffer.from(actual, 'utf8');
        return a.length === b.length && timingSafeEqual(a, b);
    }

    /** Mã giao dịch phải bắt đầu bằng ngày yymmdd theo giờ Việt Nam (GMT+7). */
    private appTransId(orderId: bigint) {
        const vn = new Date(Date.now() + 7 * 3600 * 1000);
        const yymmdd = vn.toISOString().slice(2, 10).replace(/-/g, '');
        return `${yymmdd}_${orderId}_${Date.now() % 1_000_000}`;
    }

    async createOrder(user: User, shippingInfoId: number) {
        const order = await this.prisma.shipping_info.findUnique({
            where: { shipping_info_id: BigInt(shippingInfoId) },
            include: { payments: true, shipping_info_details: true },
        });
        if (!order) throw new NotFoundException('Không tìm thấy đơn hàng');
        if (order.user_id !== user.user_id) throw new ForbiddenException('Đơn này không phải của bạn');
        if (order.payment_method !== 'ZaloPay') throw new BadRequestException('Đơn này không chọn thanh toán ZaloPay');
        if (order.status === 'Cancelled') throw new ConflictException('Đơn đã bị hủy');
        if (!order.payments || order.payments.status !== 'Pending') throw new ConflictException('Đơn đã thanh toán hoặc không thể thanh toán');

        const appId = this.config.get('ZALOPAY_APP_ID', { infer: true });
        const key1 = this.config.get('ZALOPAY_KEY1', { infer: true });
        const callbackUrl = this.config.get('ZALOPAY_CALLBACK_URL', { infer: true });
        if (!appId || !key1 || !callbackUrl) {
            throw new ServiceUnavailableException('Thanh toán ZaloPay chưa được cấu hình');
        }
        const appTransId = this.appTransId(order.shipping_info_id);
        const appTime = Date.now();
        const appUser = `user_${user.user_id}`;
        const amount = Math.round(Number(order.total_price)); // VND, số nguyên, lấy từ DB
        const item = JSON.stringify(
            order.shipping_info_details.map((d) => ({ id: Number(d.food_item_id), name: d.food_name_snapshot, quantity: d.quantity })),
        );
        const embedData = JSON.stringify({ shippingInfoId: Number(order.shipping_info_id) });

        // Thứ tự ký theo tài liệu ZaloPay v2
        const mac = this.hmac(key1, [appId, appTransId, appUser, amount, appTime, embedData, item].join('|'));

        const res = await fetch(`${this.config.get('ZALOPAY_ENDPOINT', { infer: true })}/create`, {
            method: 'POST',
            // R18: không để request treo vô hạn khi sandbox chậm
            signal: AbortSignal.timeout(15_000),
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: new URLSearchParams({
                app_id: String(appId),
                app_user: appUser,
                app_trans_id: appTransId,
                app_time: String(appTime),
                amount: String(amount),
                item,
                embed_data: embedData,
                description: `Kryptchi - Thanh toan don hang #${order.shipping_info_id}`,
                bank_code: '',
                callback_url: callbackUrl,
                mac,
            }),
        }).catch(() => {
            throw new BadGatewayException('Không kết nối được ZaloPay, vui lòng thử lại');
        });
        if (!res.ok) throw new BadGatewayException(`ZaloPay phản hồi HTTP ${res.status}`);
        const data = (await res.json().catch(() => ({ return_code: -1, return_message: 'Phản hồi ZaloPay không hợp lệ' }))) as {
            return_code: number; return_message: string; sub_return_message?: string;
            order_url?: string; zp_trans_token?: string; order_token?: string;
        };
        if (data.return_code !== 1) {
            throw new BadGatewayException(`ZaloPay từ chối: ${data.sub_return_message ?? data.return_message}`);
        }

        // Lưu mã giao dịch để B11 (callback) tìm lại đúng đơn
        await this.prisma.payments.update({
            where: { shipping_info_id: order.shipping_info_id },
            data: { provider_transaction_id: appTransId },
        });

        return {
            shippingInfoId: Number(order.shipping_info_id),
            appTransId,
            amount,
            zpTransToken: data.zp_trans_token,
            orderUrl: data.order_url,
        };
    }
    /** B11: ZaloPay gọi về khi khách trả xong. Luôn trả 200, kết quả nằm ở return_code. */
    async handleCallback(body: { data?: string; mac?: string }) {
        const key2 = this.config.get('ZALOPAY_KEY2', { infer: true });
        if (!key2 || !body?.data || !body.mac || !this.macEquals(this.hmac(key2, body.data), body.mac)) {
            return { return_code: -1, return_message: 'mac not equal' };
        }
        try {
            const data = JSON.parse(body.data) as { app_trans_id: string; amount: number };
            const payment = await this.prisma.payments.findFirst({
                where: { provider_transaction_id: data.app_trans_id },
                include: { shipping_info: true },
            });
            if (!payment) return { return_code: 0, return_message: 'order not found' };
            // ZaloPay có thể gọi lại nhiều lần, đã xử lý thì báo thành công luôn
            if (payment.status === 'Succeeded') return { return_code: 1, return_message: 'success' };
            if (Math.round(Number(payment.amount)) !== Number(data.amount)) {
                return { return_code: 2, return_message: 'amount mismatch' };
            }
            await this.prisma.payments.update({
                where: { payment_id: payment.payment_id },
                data: { status: 'Succeeded', paid_at: new Date() },
            });
            await this.notifications.notify(
                payment.shipping_info.user_id,
                'Thanh toán thành công',
                `Đơn #${payment.shipping_info_id} đã thanh toán qua ZaloPay`,
            );
            return { return_code: 1, return_message: 'success' };
        } catch {
            return { return_code: 0, return_message: 'server error' }; // 0 = ZaloPay sẽ gọi lại
        }
    }
}