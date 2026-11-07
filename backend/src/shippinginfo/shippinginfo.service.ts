import {
  BadRequestException,
  ConflictException,
  ForbiddenException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import type { User } from '../generated/prisma/client';
import { Prisma } from '../generated/prisma/client';
import { qInt, toLocalDateTime } from '../common/serialize';
import { FOOD_SELECT, FoodRow } from '../fooditems/food.mapper';
import { NotificationsService } from '../notifications/notifications.service';
import { PrismaService } from '../prisma/prisma.service';
import { ORDER_INCLUDE, OrderWithRelations, toShippingInfo } from './order.mapper';

export type OrderStatus = 'Pending' | 'Approved' | 'Delivering' | 'Delivered' | 'Completed';

/** Đoạn đường dẫn app gọi -> giá trị status trong DB */
export const STATUS_BY_PATH: Record<string, OrderStatus> = {
  pending: 'Pending',
  approved: 'Approved',
  delivering: 'Delivering',
  delivered: 'Delivered',
  completed: 'Completed',
};

type CreateOrderBody = {
  restaurantId?: unknown;
  shippingInfoDetails?: { foodItemId?: unknown; amount?: unknown }[];
  userNote?: unknown;
  paymentMethod?: unknown;
  address?: { name?: unknown; longitude?: unknown; latitude?: unknown };
};

@Injectable()
export class ShippingInfoService {
  constructor(
    private readonly prisma: PrismaService,
    private readonly notifications: NotificationsService,
  ) { }

  // ---------- Danh sách và chi tiết ----------

  /** Đơn của khách; status = null là tất cả (tab "Lịch sử") */
  listForUser(user: User, status: OrderStatus | null, q: Record<string, string | undefined>) {
    return this.list({ user_id: user.user_id, ...(status ? { status } : {}) }, q);
  }

  /** Đơn của quán do người gọi sở hữu */
  listForOwner(user: User, status: OrderStatus, q: Record<string, string | undefined>) {
    return this.list({ status, restaurants: { owner_user_id: user.user_id } }, q);
  }

  async detail(user: User, id: number) {
    const order = await this.findOrder(id);
    const isBuyer = order.user_id === user.user_id;
    const isOwner = order.restaurants.owner_user_id === user.user_id;
    if (!isBuyer && !isOwner && user.role !== 'Admin') throw new ForbiddenException('Không có quyền xem đơn này');
    return (await this.toDtos([order]))[0];
  }

  async history(user: User, id: number) {
    const order = await this.findOrder(id);
    const isBuyer = order.user_id === user.user_id;
    const isOwner = order.restaurants.owner_user_id === user.user_id;
    if (!isBuyer && !isOwner && user.role !== 'Admin') throw new ForbiddenException('Không có quyền xem đơn này');
    const rows = await this.prisma.order_status_history.findMany({
      where: { shipping_info_id: order.shipping_info_id },
      orderBy: { changed_at: 'asc' },
    });
    return rows.map((h) => ({
      oldStatus: h.old_status,
      newStatus: h.new_status,
      changedBy: h.changed_by === null ? null : Number(h.changed_by),
      changedAt: toLocalDateTime(h.changed_at),
    }));
  }

  // ---------- Tạo đơn ----------

  async create(user: User, body: CreateOrderBody) {
    const restaurantId = qInt(String(body?.restaurantId ?? ''), -1);
    if (restaurantId <= 0) throw new BadRequestException('Thiếu restaurantId');

    // Gộp các dòng trùng món
    const amounts = new Map<number, number>();
    for (const d of body?.shippingInfoDetails ?? []) {
      const foodId = qInt(String(d?.foodItemId ?? ''), -1);
      const amount = qInt(String(d?.amount ?? ''), -1);
      if (foodId <= 0 || amount <= 0) throw new BadRequestException('Món hoặc số lượng không hợp lệ');
      amounts.set(foodId, (amounts.get(foodId) ?? 0) + amount);
    }
    if (!amounts.size) throw new BadRequestException('Đơn chưa có món nào');

    // App Kotlin cũ gửi "Momo" khi chọn ZaloPay
    const method = body?.paymentMethod === 'Momo' ? 'ZaloPay' : body?.paymentMethod;
    if (method !== 'Cash' && method !== 'ZaloPay') {
      throw new BadRequestException('paymentMethod phải là Cash hoặc ZaloPay');
    }

    const addressName = typeof body?.address?.name === 'string' ? body.address.name.trim() : '';
    if (!addressName) throw new BadRequestException('Vui lòng chọn địa chỉ nhận hàng');
    const lat = Number(body?.address?.latitude);
    const lng = Number(body?.address?.longitude);

    // Lấy giá từ DB, không tin giá client gửi
    const foods = await this.prisma.food_items.findMany({
      where: { food_item_id: { in: [...amounts.keys()].map((id) => BigInt(id)) } },
    });
    if (foods.length !== amounts.size) throw new BadRequestException('Có món không tồn tại');
    for (const f of foods) {
      if (f.restaurant_id !== BigInt(restaurantId)) throw new BadRequestException(`Món ${f.name} không thuộc quán này`);
      if (!f.available) throw new BadRequestException(`Món ${f.name} đang tạm hết`);
    }

    const lines = foods.map((f) => {
      const quantity = amounts.get(Number(f.food_item_id))!;
      return {
        food_item_id: f.food_item_id,
        food_name_snapshot: f.name,
        quantity,
        unit_price: f.price,
        line_total: f.price.mul(quantity),
      };
    });
    const total = lines.reduce((sum, l) => sum.add(l.line_total), new Prisma.Decimal(0));

    const order = await this.prisma.$transaction(async (tx) => {
      const created = await tx.shipping_info.create({
        data: {
          user_id: user.user_id,
          restaurant_id: BigInt(restaurantId),
          total_price: total,
          user_note: typeof body?.userNote === 'string' ? body.userNote : null,
          status: 'Pending',
          payment_method: method,
          address_name: addressName,
          latitude: Number.isFinite(lat) ? lat : null,
          longitude: Number.isFinite(lng) ? lng : null,
          shipping_info_details: { create: lines },
        },
        include: { restaurants: true },
      });
      await tx.payments.create({
        data: { shipping_info_id: created.shipping_info_id, method, amount: total, status: 'Pending' },
      });
      await tx.order_status_history.create({
        data: { shipping_info_id: created.shipping_info_id, old_status: null, new_status: 'Pending', changed_by: user.user_id },
      });
      return created;
    });

    await this.notifications.notify(
      order.restaurants.owner_user_id,
      'Đơn hàng mới',
      `Đơn #${order.shipping_info_id} từ ${user.full_name} đang chờ duyệt`,
      { type: 'new_order', orderId: String(order.shipping_info_id) },
    );
    return { id: Number(order.shipping_info_id) };
  }

  // ---------- Chuyển trạng thái ----------

  /** Owner: Pending -> Approved */
  approve(user: User, id: number) {
    return this.transition(user, id, 'Pending', 'Approved', 'owner', 'Quán đã nhận đơn #{id}');
  }

  /** Owner: Approved -> Delivering */
  deliver(user: User, id: number) {
    return this.transition(user, id, 'Approved', 'Delivering', 'owner', 'Đơn #{id} đang được giao');
  }

  /** Owner: Delivering -> Delivered */
  setDelivered(user: User, id: number) {
    return this.transition(user, id, 'Delivering', 'Delivered', 'owner', 'Đơn #{id} đã giao, vui lòng xác nhận');
  }

  /** Khách: Delivered -> Completed */
  setCompleted(user: User, id: number) {
    return this.transition(user, id, 'Delivered', 'Completed', 'buyer', 'Khách đã nhận đơn #{id}');
  }

  // ---------- Đánh giá ----------

  async rate(user: User, id: number, body: { star?: unknown; comment?: unknown }) {
    const order = await this.findOrder(id);
    if (order.user_id !== user.user_id) throw new ForbiddenException('Chỉ người đặt mới được đánh giá');
    if (order.status !== 'Completed') throw new ConflictException('Chỉ đánh giá được đơn đã hoàn thành');
    const star = Number(body?.star);
    if (!Number.isInteger(star) || star < 1 || star > 5) throw new BadRequestException('star phải từ 1 đến 5');

    const existed = await this.prisma.ratings.findUnique({ where: { shipping_info_id: order.shipping_info_id } });
    if (existed) throw new ConflictException('Đơn này đã được đánh giá');

    await this.prisma.ratings.create({
      data: {
        shipping_info_id: order.shipping_info_id,
        user_id: user.user_id,
        star,
        comment: typeof body?.comment === 'string' ? body.comment : null,
      },
    });
    await this.notifications.notify(
      order.restaurants.owner_user_id,
      'Đánh giá mới',
      `Đơn #${order.shipping_info_id} được đánh giá ${star} sao`,
      { type: 'rating', orderId: String(order.shipping_info_id) },
    );
  }

  // ---------- Nội bộ ----------

  private async transition(
    user: User,
    id: number,
    from: OrderStatus,
    to: OrderStatus,
    actor: 'owner' | 'buyer',
    message: string,
  ) {
    const order = await this.findOrder(id);
    const allowed =
      actor === 'owner'
        ? order.restaurants.owner_user_id === user.user_id || user.role === 'Admin'
        : order.user_id === user.user_id;
    if (!allowed) throw new ForbiddenException('Không có quyền với đơn này');
    if (order.status !== from) {
      throw new ConflictException(`Đơn đang ở trạng thái ${order.status}, không chuyển sang ${to} được`);
    }
    if (to === 'Approved' && order.payment_method === 'ZaloPay' && order.payments?.status !== 'Succeeded') {
      throw new ConflictException('Đơn ZaloPay chưa thanh toán, chưa duyệt được');
    }

    await this.prisma.$transaction(async (tx) => {
      // Điều kiện status = from để hai request cùng lúc không chuyển trạng thái hai lần
      const { count } = await tx.shipping_info.updateMany({
        where: { shipping_info_id: order.shipping_info_id, status: from },
        data: { status: to, ...(to === 'Delivered' ? { arrived_time: new Date() } : {}) },
      });
      if (count !== 1) throw new ConflictException('Đơn vừa được cập nhật, vui lòng tải lại');

      await tx.order_status_history.create({
        data: { shipping_info_id: order.shipping_info_id, old_status: from, new_status: to, changed_by: user.user_id },
      });

      if (to === 'Completed') {
        for (const d of order.shipping_info_details) {
          await tx.food_items.update({
            where: { food_item_id: d.food_item_id },
            data: { sold_amount: { increment: d.quantity } },
          });
        }
        // Đơn tiền mặt: nhận hàng xong coi như đã thanh toán
        await tx.payments.updateMany({
          where: { shipping_info_id: order.shipping_info_id, method: 'Cash', status: 'Pending' },
          data: { status: 'Succeeded', paid_at: new Date() },
        });
      }
    });

    const notifyUserId = actor === 'owner' ? order.user_id : order.restaurants.owner_user_id;
    await this.notifications.notify(notifyUserId, 'Cập nhật đơn hàng', message.replace('{id}', String(id)), {
      type: 'order_status',
      orderId: String(id),
    });
  }

  private async findOrder(id: number): Promise<OrderWithRelations> {
    const order = await this.prisma.shipping_info.findUnique({
      where: { shipping_info_id: BigInt(id) },
      include: ORDER_INCLUDE,
    });
    if (!order) throw new NotFoundException('Không tìm thấy đơn hàng');
    return order;
  }

  private async list(where: Prisma.shipping_infoWhereInput, q: Record<string, string | undefined>) {
    const page = Math.max(0, qInt(q.pageNumber, 0));
    const size = Math.min(100, Math.max(1, qInt(q.pageSize, 10)));
    const orders = await this.prisma.shipping_info.findMany({
      where,
      include: ORDER_INCLUDE,
      orderBy: [{ order_time: 'desc' }, { shipping_info_id: 'desc' }],
      skip: page * size,
      take: size,
    });
    return this.toDtos(orders); // hết dữ liệu -> []
  }

  /** Lấy thông tin món của mọi đơn trong một lần truy vấn */
  private async toDtos(orders: OrderWithRelations[]) {
    const ids = [...new Set(orders.flatMap((o) => o.shipping_info_details.map((d) => d.food_item_id)))];
    const rows = ids.length
      ? await this.prisma.$queryRaw<FoodRow[]>`${FOOD_SELECT} WHERE f.food_item_id IN (${Prisma.join(ids)})`
      : [];
    const foods = new Map(rows.map((r) => [String(r.food_item_id), r]));
    return orders.map((o) => toShippingInfo(o, foods));
  }
}
