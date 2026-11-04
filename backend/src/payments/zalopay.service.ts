import {
    BadGatewayException, BadRequestException, ConflictException,
    ForbiddenException, Injectable, NotFoundException,
} from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { createHmac } from 'node:crypto';
import type { User } from '../generated/prisma/client';
import { Env } from '../config/env';
import { PrismaService } from '../prisma/prisma.service';

@Injectable()
export class ZaloPayService {
    constructor(
        private readonly prisma: PrismaService,
        private readonly config: ConfigService<Env, true>,
    ) { }

    private hmac(key: string, data: string) {
        return createHmac('sha256', key).update(data).digest('hex');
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
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: new URLSearchParams({
                app_id: String(appId),
                app_user: appUser,
                app_trans_id: appTransId,
                app_time: String(appTime),
                amount: String(amount),
                item,
                embed_data: embedData,
                description: `CrypterFood - Thanh toan don hang #${order.shipping_info_id}`,
                bank_code: '',
                callback_url: this.config.get('ZALOPAY_CALLBACK_URL', { infer: true }),
                mac,
            }),
        });
        const data = (await res.json()) as {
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
}