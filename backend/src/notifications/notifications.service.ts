import { Injectable, Logger } from '@nestjs/common';
import { PrismaService } from '../prisma/prisma.service';

@Injectable()
export class NotificationsService {
  private readonly logger = new Logger(NotificationsService.name);

  constructor(private readonly prisma: PrismaService) {}

  /**
   * Ghi thông báo cho một user. Lỗi ở đây không được làm hỏng request chính
   * (đơn đã tạo/đã đổi trạng thái rồi), nên chỉ ghi log.
   * Bước FCM sẽ gửi push ở đây.
   */
  async notify(userId: bigint, title: string, content: string): Promise<void> {
    try {
      await this.prisma.notifications.create({ data: { user_id: userId, title, content } });
    } catch (e) {
      this.logger.warn(`Không ghi được thông báo cho user ${userId}: ${String(e)}`);
    }
  }
}
