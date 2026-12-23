import { Injectable, Logger, OnModuleDestroy, OnModuleInit } from '@nestjs/common';
import { AppointmentsService } from './appointments.service';

const EVERY_MS = 5 * 60 * 1000;

/** UC19, UC20: mỗi 5 phút cho lịch hẹn hết hạn và gửi nhắc lịch. Chạy trong tiến trình API. */
@Injectable()
export class AppointmentJobs implements OnModuleInit, OnModuleDestroy {
  private readonly logger = new Logger(AppointmentJobs.name);
  private timer?: NodeJS.Timeout;
  private running = false;

  constructor(private readonly appts: AppointmentsService) { }

  onModuleInit() {
    if (process.env.NODE_ENV === 'test') return;
    this.timer = setInterval(() => void this.tick(), EVERY_MS);
    this.timer.unref();
  }

  onModuleDestroy() {
    if (this.timer) clearInterval(this.timer);
  }

  async tick(now = new Date()) {
    if (this.running) return;
    this.running = true;
    try {
      const expired = await this.appts.expire(now);
      const reminded = await this.appts.remind(now);
      if (expired || reminded) this.logger.log(`Hết hạn ${expired} lịch, nhắc ${reminded} lịch`);
    } catch (e) {
      this.logger.error(`Việc định kỳ lịch hẹn lỗi: ${String(e)}`);
    } finally {
      this.running = false;
    }
  }
}
