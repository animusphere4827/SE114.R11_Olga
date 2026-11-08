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
import { ApiDoc, EX, Q } from '../common/api-docs';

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
  @ApiDoc('Mọi đơn của khách', { query: Q.PAGE, res: [EX.order] })
  @Get()
  all(@CurrentDbUser() user: User, @Query() q: Record<string, string>) {
    return this.orders.listForUser(user, null, q);
  }

  @ApiDoc('Chi tiết đơn (khách hoặc chủ quán)', { res: EX.order })
  @Get('detail/:id')
  detail(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.detail(user, id);
  }

  @ApiDoc('Lịch sử trạng thái đơn', { res: [{ oldStatus: 'Pending', newStatus: 'Approved', changedBy: 1, changedAt: '2026-11-07T15:08:34' }] })
  @Get('history/:id')
  history(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.history(user, id);
  }

  /** shippinginfo/owner/pending | approved | delivering | delivered | completed */
  @ApiDoc('Owner: đơn của quán theo trạng thái (pending|approved|delivering|delivered|completed)', { query: Q.PAGE, res: [EX.order] })
  @Roles('Owner', 'Admin')
  @Get('owner/:status')
  ownerList(@CurrentDbUser() user: User, @Param('status') status: string, @Query() q: Record<string, string>) {
    return this.orders.listForOwner(user, statusOf(status), q);
  }

  /** shippinginfo/pending | approved | delivering | delivered | completed */
  @ApiDoc('Khách: đơn theo trạng thái (pending|approved|delivering|delivered|completed)', { query: Q.PAGE, res: [EX.order] })
  @Get(':status')
  userList(@CurrentDbUser() user: User, @Param('status') status: string, @Query() q: Record<string, string>) {
    return this.orders.listForUser(user, statusOf(status), q);
  }

  @ApiDoc('Tạo đơn, tổng tiền tính ở server', { body: EX.orderBody, res: { id: 3 } })
  @Post('order')
  create(@CurrentDbUser() user: User, @Body() body: Record<string, never>) {
    return this.orders.create(user, body);
  }

  @ApiDoc('Owner duyệt đơn (Pending → Approved). Đơn ZaloPay phải trả tiền trước')
  @Roles('Owner', 'Admin')
  @Post(':id/approve')
  approve(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.approve(user, id);
  }

  @ApiDoc('Owner bắt đầu giao (Approved → Delivering)')
  @Roles('Owner', 'Admin')
  @Post(':id/deliver')
  deliver(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.deliver(user, id);
  }

  @ApiDoc('Owner báo đã giao (Delivering → Delivered)')
  @Roles('Owner', 'Admin')
  @Post(':id/setdelivered')
  setDelivered(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.setDelivered(user, id);
  }

  @ApiDoc('Khách xác nhận đã nhận (Delivered → Completed)')
  @Post(':id/setcompleted')
  setCompleted(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.orders.setCompleted(user, id);
  }

  @ApiDoc('Khách đánh giá đơn đã hoàn thành', { body: { star: 5, comment: 'Ngon' } })
  @Post(':id/rating')
  rate(
    @CurrentDbUser() user: User,
    @Param('id', ParseIntPipe) id: number,
    @Body() body: { star?: unknown; comment?: unknown },
  ) {
    return this.orders.rate(user, id, body);
  }
}
