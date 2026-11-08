import { Module } from '@nestjs/common';
import { ConfigModule } from '@nestjs/config';
import { APP_FILTER, APP_GUARD } from '@nestjs/core';
import { AllExceptionsFilter } from './common/http-exception.filter';
import { FirebaseAuthGuard } from './auth/firebase-auth.guard';
import { RolesGuard } from './auth/roles.guard';
import { validateEnv } from './config/env';
import { FirebaseModule } from './firebase/firebase.module';
import { HealthController } from './health/health.controller';
import { PrismaModule } from './prisma/prisma.module';
import { UsersModule } from './users/users.module';
import { FoodItemsModule } from './fooditems/fooditems.module';
import { CartModule } from './cart/cart.module';
import { ShippingInfoModule } from './shippinginfo/shippinginfo.module';
import { NotificationsModule } from './notifications/notifications.module';
import { CategoriesModule } from './categories/categories.module';
import { StorageModule } from './storage/storage.module';
import { ImagesModule } from './images/images.module';
import { PaymentsModule } from './payments/payments.module';

@Module({
  imports: [
    ConfigModule.forRoot({ isGlobal: true, validate: validateEnv }),
    PrismaModule,
    FirebaseModule,
    UsersModule,
    FoodItemsModule,
    CategoriesModule,
    StorageModule,
    ImagesModule,
    CartModule,
    ShippingInfoModule,
    NotificationsModule,
    PaymentsModule,
  ],
  controllers: [HealthController],
  providers: [
    // Thứ tự quan trọng: xác thực token trước, rồi mới kiểm tra role
    { provide: APP_GUARD, useClass: FirebaseAuthGuard },
    { provide: APP_GUARD, useClass: RolesGuard },
    // R07: mọi lỗi trả về cùng định dạng {statusCode, error, message, details?, path, timestamp}
    { provide: APP_FILTER, useClass: AllExceptionsFilter },
  ],
})
export class AppModule { }
