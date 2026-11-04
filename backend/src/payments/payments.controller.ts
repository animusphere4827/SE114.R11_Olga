import { Body, Controller, Post } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import { z } from 'zod';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { parseBody } from '../fooditems/food-item.dto';
import { ZaloPayService } from './zalopay.service';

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
}