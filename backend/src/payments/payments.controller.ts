import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { z } from 'zod';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { parseBody } from '../fooditems/food-item.dto';
import { ZaloPayService } from './zalopay.service';
import { Body, Controller, HttpCode, Post } from '@nestjs/common';
import { Public } from '../auth/public.decorator';
import { ApiDoc } from '../common/api-docs';

const CreateZaloPaySchema = z.object({ shippingInfoId: z.coerce.number().int().positive() });

@ApiTags('payments')
@ApiBearerAuth()
@Controller('payments/zalopay')
export class PaymentsController {
    constructor(private readonly zalopay: ZaloPayService) { }

    @ApiDoc('Tạo giao dịch ZaloPay cho đơn', { body: { shippingInfoId: 3 }, res: { shippingInfoId: 3, appTransId: '261107_3_123456', amount: 45000, zpTransToken: '...', orderUrl: 'https://qcgateway.zalopay.vn/...' } })
    @Post('create')
    create(@CurrentDbUser() user: User, @Body() body: unknown) {
        const { shippingInfoId } = parseBody(CreateZaloPaySchema, body);
        return this.zalopay.createOrder(user, shippingInfoId);
    }
    @ApiDoc('ZaloPay gọi về khi trả xong (app không gọi)', { body: { data: '{"app_trans_id":"..."}', mac: '...' }, res: { return_code: 1, return_message: 'success' } })
    @Public()
    @Post('callback')
    @HttpCode(200)
    callback(@Body() body: { data?: string; mac?: string }) {
        return this.zalopay.handleCallback(body);
    }
}