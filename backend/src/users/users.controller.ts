import { Controller, Get } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { DecodedIdToken } from 'firebase-admin/auth';
import { CurrentUser } from '../auth/current-user.decorator';
import { UsersService } from './users.service';

@ApiTags('users')
@ApiBearerAuth()
@Controller('users')
export class UsersController {
  constructor(private readonly users: UsersService) {}

  /** Thông tin người dùng hiện tại (app gọi ngay sau khi đăng nhập Firebase). */
  @Get('me')
  me(@CurrentUser() token: DecodedIdToken) {
    return this.users.syncFromFirebase(token);
  }
}
