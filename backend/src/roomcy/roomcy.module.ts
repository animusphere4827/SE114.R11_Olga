import { Module } from '@nestjs/common';
import { NotificationsModule } from '../notifications/notifications.module';
import { AppointmentJobs } from './appointment-jobs';
import { AppointmentsController } from './appointments.controller';
import { AppointmentsService } from './appointments.service';
import { RoomsController } from './rooms.controller';
import { RoomsService } from './rooms.service';

@Module({
  imports: [NotificationsModule],
  controllers: [RoomsController, AppointmentsController],
  providers: [RoomsService, AppointmentsService, AppointmentJobs],
})
export class RoomcyModule { }
