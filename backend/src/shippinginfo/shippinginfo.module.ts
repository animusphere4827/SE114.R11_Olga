import { Module } from '@nestjs/common';
import { NotificationsModule } from '../notifications/notifications.module';
import { ShippingInfoController } from './shippinginfo.controller';
import { ShippingInfoService } from './shippinginfo.service';

@Module({
  imports: [NotificationsModule],
  controllers: [ShippingInfoController],
  providers: [ShippingInfoService],
})
export class ShippingInfoModule {}
