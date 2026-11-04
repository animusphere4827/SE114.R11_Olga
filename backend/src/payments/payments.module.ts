import { Module } from '@nestjs/common';
import { PaymentsController } from './payments.controller';
import { ZaloPayService } from './zalopay.service';

@Module({ controllers: [PaymentsController], providers: [ZaloPayService] })
export class PaymentsModule { }