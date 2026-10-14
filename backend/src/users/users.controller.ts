import { Body, Controller, Delete, Get, Post, Query, Req } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { DecodedIdToken } from 'firebase-admin/auth';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { CurrentUser } from '../auth/current-user.decorator';
import type { AuthedRequest } from '../auth/firebase-auth.guard';
import { Roles } from '../auth/roles.guard';
import { toUserInfo, UsersService } from './users.service';

@ApiTags('users')
@ApiBearerAuth()
@Controller('users')
export class UsersController {
  constructor(private readonly users: UsersService) {}

  /** Lần đầu đăng nhập Firebase: tạo dòng users. Body {name, role}. */
  @Post('register')
  register(
    @CurrentUser() token: DecodedIdToken,
    @Req() req: AuthedRequest,
    @Body() body: { name?: unknown; role?: unknown },
  ) {
    return this.users.register(token, req.dbUser, body);
  }

  /** App gọi sau khi đăng nhập để lấy role và điều hướng màn hình. */
  @Get('info')
  info(@CurrentDbUser() user: User) {
    return toUserInfo(user);
  }

  /** Giữ lại cho tương thích với bản cũ, giống users/info. */
  @Get('me')
  me(@CurrentDbUser() user: User) {
    return toUserInfo(user);
  }

  @Post('device-token')
  addDeviceToken(@CurrentDbUser() user: User, @Body() body: { deviceToken?: unknown }) {
    return this.users.addDeviceToken(user, body?.deviceToken);
  }

  @Delete('device-token')
  removeDeviceToken(@CurrentDbUser() user: User, @Query('deviceToken') deviceToken?: string) {
    return this.users.removeDeviceToken(user, deviceToken);
  }

  @Roles('Owner', 'Admin')
  @Get('ownedrestaurant')
  ownedRestaurant(@CurrentDbUser() user: User) {
    return this.users.ownedRestaurant(user);
  }
}
