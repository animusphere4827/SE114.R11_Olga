import { Controller, Get, Param, ParseIntPipe } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { NotificationsService } from './notifications.service';

@ApiTags('notifications')
@ApiBearerAuth()
@Controller('users/notifications')
export class NotificationsController {
  constructor(private readonly notifications: NotificationsService) {}

  @Get()
  list(@CurrentDbUser() user: User) {
    return this.notifications.list(user);
  }

  @Get(':id')
  read(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.notifications.read(user, id);
  }
}
