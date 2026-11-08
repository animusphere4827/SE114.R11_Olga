import { Body, Controller, Delete, Get, Post, Query, Req } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { DecodedIdToken } from 'firebase-admin/auth';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { CurrentUser } from '../auth/current-user.decorator';
import type { AuthedRequest } from '../auth/firebase-auth.guard';
import { Roles } from '../auth/roles.guard';
import { toUserInfo, UsersService } from './users.service';
import { ApiDoc, EX } from '../common/api-docs';

@ApiTags('users')
@ApiBearerAuth()
@Controller('users')
export class UsersController {
  constructor(private readonly users: UsersService) {}

  /** Lần đầu đăng nhập Firebase: tạo dòng users. Body {name, role}. */
  @ApiDoc('Tạo tài khoản sau khi đăng nhập Firebase lần đầu', { body: { name: 'Nguyen Van A', role: 'User | Owner' }, res: EX.user })
  @Post('register')
  register(
    @CurrentUser() token: DecodedIdToken,
    @Req() req: AuthedRequest,
    @Body() body: { name?: unknown; role?: unknown },
  ) {
    return this.users.register(token, req.dbUser, body);
  }

  /** App gọi sau khi đăng nhập để lấy role và điều hướng màn hình. */
  @ApiDoc('Thông tin user đang đăng nhập', { res: EX.user })
  @Get('info')
  info(@CurrentDbUser() user: User) {
    return toUserInfo(user);
  }

  /** Giữ lại cho tương thích với bản cũ, giống users/info. */
  @ApiDoc('Thông tin user đang đăng nhập (giống info)', { res: EX.user })
  @Get('me')
  me(@CurrentDbUser() user: User) {
    return toUserInfo(user);
  }

  @ApiDoc('Đăng ký FCM token của máy', { body: { deviceToken: 'fcm-token...' } })
  @Post('device-token')
  addDeviceToken(@CurrentDbUser() user: User, @Body() body: { deviceToken?: unknown }) {
    return this.users.addDeviceToken(user, body?.deviceToken);
  }

  @ApiDoc('Xóa FCM token khi đăng xuất', { query: [{ name: 'deviceToken' }] })
  @Delete('device-token')
  removeDeviceToken(@CurrentDbUser() user: User, @Query('deviceToken') deviceToken?: string) {
    return this.users.removeDeviceToken(user, deviceToken);
  }

  @ApiDoc('Owner: id quán của mình', { res: { restaurantId: 1 } })
  @Roles('Owner', 'Admin')
  @Get('ownedrestaurant')
  ownedRestaurant(@CurrentDbUser() user: User) {
    return this.users.ownedRestaurant(user);
  }
}
