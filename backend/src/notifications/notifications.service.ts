import { ForbiddenException, Injectable, Logger, NotFoundException } from '@nestjs/common';
import type { notifications, User } from '../generated/prisma/client';
import { toLocalDateTime, toNum } from '../common/serialize';
import { PrismaService } from '../prisma/prisma.service';

/** Đúng tên trường Notification trong ApiService.kt */
const toNotificationDto = (n: notifications) => ({
  id: toNum(n.notification_id),
  title: n.title,
  content: n.content,
  dateTime: toLocalDateTime(n.created_at),
  isRead: n.is_read,
});

@Injectable()
export class NotificationsService {
  private readonly logger = new Logger(NotificationsService.name);

  constructor(private readonly prisma: PrismaService) {}

  /**
   * Ghi thông báo vào DB. App đang mở sẽ tự tải về và hiện thông báo trên máy.
   * Lỗi ở đây không được làm hỏng request chính (đơn đã tạo/đã đổi trạng thái rồi), nên chỉ ghi log.
   */
  async notify(userId: bigint, title: string, content: string): Promise<void> {
    try {
      await this.prisma.notifications.create({ data: { user_id: userId, title, content } });
    } catch (e) {
      this.logger.warn(`Không lưu được thông báo cho user ${userId}: ${String(e)}`);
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
}
