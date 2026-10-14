import { ForbiddenException, Inject, Injectable, Logger, NotFoundException } from '@nestjs/common';
import type { Messaging } from 'firebase-admin/messaging';
import type { notifications, User } from '../generated/prisma/client';
import { toLocalDateTime, toNum } from '../common/serialize';
import { FIREBASE_MESSAGING } from '../firebase/firebase.module';
import { PrismaService } from '../prisma/prisma.service';

/** Đúng tên trường Notification trong ApiService.kt */
const toNotificationDto = (n: notifications) => ({
  id: toNum(n.notification_id),
  title: n.title,
  content: n.content,
  dateTime: toLocalDateTime(n.created_at),
  isRead: n.is_read,
});

// Token FCM đã hết hiệu lực (app gỡ, đổi máy...) thì xóa khỏi DB
const DEAD_TOKEN_CODES = new Set([
  'messaging/registration-token-not-registered',
  'messaging/invalid-registration-token',
]);

@Injectable()
export class NotificationsService {
  private readonly logger = new Logger(NotificationsService.name);

  constructor(
    private readonly prisma: PrismaService,
    @Inject(FIREBASE_MESSAGING) private readonly messaging: Messaging,
  ) {}

  /**
   * Ghi thông báo vào DB rồi gửi push FCM tới mọi máy của user.
   * Lỗi ở đây không được làm hỏng request chính (đơn đã tạo/đã đổi trạng thái rồi), nên chỉ ghi log.
   */
  async notify(userId: bigint, title: string, content: string): Promise<void> {
    try {
      await this.prisma.notifications.create({ data: { user_id: userId, title, content } });
      await this.push(userId, title, content);
    } catch (e) {
      this.logger.warn(`Không gửi được thông báo cho user ${userId}: ${String(e)}`);
    }
  }

  async list(user: User) {
    const rows = await this.prisma.notifications.findMany({
      where: { user_id: user.user_id },
      orderBy: { created_at: 'desc' },
    });
    return rows.map(toNotificationDto);
  }

  /** Mở một thông báo: trả về và đánh dấu đã đọc */
  async read(user: User, id: number) {
    const n = await this.prisma.notifications.findUnique({ where: { notification_id: BigInt(id) } });
    if (!n) throw new NotFoundException('Không tìm thấy thông báo');
    if (n.user_id !== user.user_id) throw new ForbiddenException('Không có quyền');
    const updated = n.is_read
      ? n
      : await this.prisma.notifications.update({
          where: { notification_id: n.notification_id },
          data: { is_read: true },
        });
    return toNotificationDto(updated);
  }

  private async push(userId: bigint, title: string, body: string) {
    const rows = await this.prisma.device_tokens.findMany({ where: { user_id: userId } });
    if (!rows.length) return;
    const tokens = rows.map((r) => r.device_token);

    // Gửi khối "notification" vì PushNotificationService của app đọc notification.title/body
    const res = await this.messaging.sendEachForMulticast({ tokens, notification: { title, body } });

    const dead = res.responses
      .map((r, i) => (!r.success && DEAD_TOKEN_CODES.has(r.error?.code ?? '') ? tokens[i] : null))
      .filter((t): t is string => t !== null);
    if (dead.length) {
      await this.prisma.device_tokens.deleteMany({ where: { device_token: { in: dead } } });
    }
  }
}
