import { Body, Controller, Delete, Get, Param, ParseIntPipe, Post, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { Roles } from '../auth/roles.guard';
import { ApiDoc } from '../common/api-docs';
import { parseBody } from '../fooditems/food-item.dto';
import { AppointmentsService } from './appointments.service';
import { BookSchema, CodeSchema, RatingSchema, ReasonSchema, SlotsSchema } from './roomcy.dto';

const STATUS = [{ name: 'status', desc: 'Pending | Confirmed | Completed | NoShow | Cancelled | Rejected | Expired' }];

@ApiTags('roomcy: lịch hẹn')
@ApiBearerAuth()
@Controller()
export class AppointmentsController {
  constructor(private readonly appts: AppointmentsService) { }

  // ---------------- khung giờ (chủ trọ)

  @ApiDoc('UC16: khung giờ của phòng (chủ trọ)')
  @Roles('Owner')
  @Get('rooms/:id/slots')
  slots(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.appts.ownerSlots(user, id);
  }

  @ApiDoc('UC16: mở khung giờ theo ngày (giờ Việt Nam)', { body: { date: '2026-12-26', times: ['09:00', '09:30'], durationMinutes: 30 } })
  @Roles('Owner')
  @Post('rooms/:id/slots')
  createSlots(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.appts.createSlots(user, id, parseBody(SlotsSchema, body));
  }

  @ApiDoc('UC16: xóa khung giờ chưa có lịch hẹn')
  @Roles('Owner')
  @Delete('slots/:id')
  deleteSlot(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.appts.deleteSlot(user, id);
  }

  // ---------------- khách

  @ApiDoc('UC09: đặt lịch xem phòng', { body: { slotId: 1, note: 'Đi cùng bạn', partySize: 2 } })
  @Roles('User')
  @Post('appointments')
  book(@CurrentDbUser() user: User, @Body() body: unknown) {
    return this.appts.book(user, parseBody(BookSchema, body));
  }

  @ApiDoc('UC10: lịch hẹn của tôi', { query: STATUS })
  @Get('appointments')
  mine(@CurrentDbUser() user: User, @Query('status') status?: string) {
    return this.appts.mine(user, status);
  }

  @ApiDoc('Chi tiết lịch hẹn kèm lịch sử (khách hoặc chủ trọ của phòng)')
  @Get('appointments/:id')
  detail(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.appts.detail(user, id);
  }

  @ApiDoc('UC10/UC17: hủy lịch hẹn (chủ trọ phải có lý do)', { body: { reason: 'Bận đột xuất' } })
  @Post('appointments/:id/cancel')
  cancel(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.appts.cancel(user, id, parseBody(ReasonSchema, body).reason);
  }

  @ApiDoc('UC11: đánh giá phòng sau buổi xem đã hoàn tất', { body: { stars: 5, comment: 'Phòng sạch' } })
  @Roles('User')
  @Post('appointments/:id/rating')
  rate(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.appts.rate(user, id, parseBody(RatingSchema, body));
  }

  // ---------------- chủ trọ

  @ApiDoc('UC12: tổng quan kênh chủ trọ')
  @Roles('Owner')
  @Get('landlord/dashboard')
  dashboard(@CurrentDbUser() user: User) {
    return this.appts.dashboard(user);
  }

  @ApiDoc('UC17: lịch hẹn các phòng của tôi', { query: STATUS })
  @Roles('Owner')
  @Get('landlord/appointments')
  forLandlord(@CurrentDbUser() user: User, @Query('status') status?: string) {
    return this.appts.forLandlord(user, status);
  }

  @ApiDoc('UC17: xác nhận lịch hẹn')
  @Roles('Owner')
  @Post('appointments/:id/confirm')
  confirm(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.appts.confirm(user, id);
  }

  @ApiDoc('UC17: từ chối lịch hẹn (bắt buộc lý do)', { body: { reason: 'Phòng đang sửa' } })
  @Roles('Owner')
  @Post('appointments/:id/reject')
  reject(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.appts.reject(user, id, parseBody(ReasonSchema, body).reason);
  }

  @ApiDoc('UC18: nhập mã gặp mặt để hoàn tất buổi xem', { body: { code: '0427' } })
  @Roles('Owner')
  @Post('appointments/:id/complete')
  complete(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.appts.complete(user, id, parseBody(CodeSchema, body).code);
  }

  @ApiDoc('UC18: báo khách không đến (sau giờ hẹn 30 phút)')
  @Roles('Owner')
  @Post('appointments/:id/no-show')
  noShow(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.appts.noShow(user, id);
  }
}
