import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { z } from 'zod';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { parseBody } from '../fooditems/food-item.dto';
import { ZaloPayService } from './zalopay.service';
import { Body, Controller, HttpCode, Post } from '@nestjs/common';
import { Public } from '../auth/public.decorator';

const CreateZaloPaySchema = z.object({ shippingInfoId: z.coerce.number().int().positive() });

@ApiTags('payments')
@ApiBearerAuth()
@Controller('payments/zalopay')
export class PaymentsController {
    constructor(private readonly zalopay: ZaloPayService) { }

    @Post('create')
    create(@CurrentDbUser() user: User, @Body() body: unknown) {
        const { shippingInfoId } = parseBody(CreateZaloPaySchema, body);
        return this.zalopay.createOrder(user, shippingInfoId);
    }
    @Public()
    @Post('callback')
    @HttpCode(200)
    callback(@Body() body: { data?: string; mac?: string }) {
        return this.zalopay.handleCallback(body);
    }
}