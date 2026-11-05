import { Module } from '@nestjs/common';
import { NotificationsModule } from '../notifications/notifications.module';
import { PaymentsController } from './payments.controller';
import { ZaloPayService } from './zalopay.service';

@Module({ imports: [NotificationsModule], controllers: [PaymentsController], providers: [ZaloPayService] })
export class PaymentsModule { }