import {
  Body,
  Controller,
  Get,
  NotFoundException,
  Param,
  ParseIntPipe,
  Post,
  Query,
} from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { Roles } from '../auth/roles.guard';
import { ShippingInfoService, STATUS_BY_PATH } from './shippinginfo.service';

function statusOf(path: string) {
  const status = STATUS_BY_PATH[path];
  if (!status) throw new NotFoundException();
  return status;
}

@ApiTags('shippinginfo')
@ApiBearerAuth()
@Controller('shippinginfo')
export class ShippingInfoController {
  constructor(private readonly orders: ShippingInfoService) { }

  /** Tab "Lịch sử": mọi đơn của khách */
  @Get()
  all(@CurrentDbUser() user: User, @Query() q: Record<string, string>) {
    return this.orders.listForUser(user, null, q);
  }

  @Get('detail/:id')
  detail(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.detail(user, id);
  }

  @Get('history/:id')
  history(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.history(user, id);
  }

  /** shippinginfo/owner/pending | approved | delivering | delivered | completed */
  @Roles('Owner', 'Admin')
  @Get('owner/:status')
  ownerList(@CurrentDbUser() user: User, @Param('status') status: string, @Query() q: Record<string, string>) {
    return this.orders.listForOwner(user, statusOf(status), q);
  }

  /** shippinginfo/pending | approved | delivering | delivered | completed */
  @Get(':status')
  userList(@CurrentDbUser() user: User, @Param('status') status: string, @Query() q: Record<string, string>) {
    return this.orders.listForUser(user, statusOf(status), q);
  }

  @Post('order')
  create(@CurrentDbUser() user: User, @Body() body: Record<string, never>) {
    return this.orders.create(user, body);
  }

  @Roles('Owner', 'Admin')
  @Post(':id/approve')
  approve(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.approve(user, id);
  }

  @Roles('Owner', 'Admin')
  @Post(':id/deliver')
  deliver(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.deliver(user, id);
  }

  @Roles('Owner', 'Admin')
  @Post(':id/setdelivered')
  setDelivered(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.setDelivered(user, id);
  }

  @Post(':id/setcompleted')
  setCompleted(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.setCompleted(user, id);
  }

  @Post(':id/rating')
  rate(
    @CurrentDbUser() user: User,
    @Param('id', ParseIntPipe) id: number,
    @Body() body: { star?: unknown; comment?: unknown },
  ) {
    return this.orders.rate(user, id, body);
  }
}
