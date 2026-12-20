import { Body, Controller, Get, Post, Req } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { CurrentUser } from '../auth/current-user.decorator';
import type { AuthedRequest } from '../auth/supabase-auth.guard';
import type { AuthUser } from '../auth/supabase-auth.service';
import { Roles } from '../auth/roles.guard';
import { toUserInfo, UsersService } from './users.service';
import { ApiDoc, EX } from '../common/api-docs';

@ApiTags('users')
@ApiBearerAuth()
@Controller('users')
export class UsersController {
  constructor(private readonly users: UsersService) {}

  /** Ngay sau auth/signup: tạo dòng users. Body {name, role, phoneNumber}. */
  @ApiDoc('Tạo hồ sơ sau khi đăng ký email + mật khẩu', {
    body: { name: 'Nguyen Van A', role: 'User | Owner', phoneNumber: '0900000001' },
    res: EX.user,
  })
  @Post('register')
  register(
    @CurrentUser() token: AuthUser,
    @Req() req: AuthedRequest,
    @Body() body: { name?: unknown; role?: unknown; phoneNumber?: unknown },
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

  @ApiDoc('Owner: id quán của mình', { res: { restaurantId: 1 } })
  @Roles('Owner', 'Admin')
  @Get('ownedrestaurant')
  ownedRestaurant(@CurrentDbUser() user: User) {
    return this.users.ownedRestaurant(user);
  }
}
