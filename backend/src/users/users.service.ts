import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import type { DecodedIdToken } from 'firebase-admin/auth';
import type { User } from '../generated/prisma/client';
import { normalizePhone } from '../auth/phone';
import { toNum } from '../common/serialize';
import { PrismaService } from '../prisma/prisma.service';

/** Đúng tên trường UserInfo trong ApiService.kt */
export function toUserInfo(u: User) {
  return {
    name: u.full_name,
    phoneNumber: u.phone_number,
    role: u.role,
    pfpUrl: u.profile_image_url,
  };
}

@Injectable()
export class UsersService {
  constructor(private readonly prisma: PrismaService) {}

  /**
   * App gửi {phoneNumber, password, name, role}. Với Firebase chỉ dùng name và role,
   * số điện thoại lấy từ token, password bỏ qua.
   */
  async register(token: DecodedIdToken, existing: User | null, body: { name?: unknown; role?: unknown }) {
    if (existing) throw new ConflictException('Tài khoản đã đăng ký');

    const name = typeof body?.name === 'string' ? body.name.trim() : '';
    if (!name) throw new BadRequestException('Thiếu tên');
    const role = body?.role === 'Owner' ? 'Owner' : body?.role === 'User' ? 'User' : null;
    if (!role) throw new BadRequestException('role phải là User hoặc Owner');
    const phone = normalizePhone(token.phone_number);
    if (!phone) throw new BadRequestException('Token chưa xác thực số điện thoại');

    const taken = await this.prisma.user.findUnique({ where: { phone_number: phone } });
    if (taken) throw new ConflictException('Số điện thoại đã được đăng ký');

    const user = await this.prisma.$transaction(async (tx) => {
      const created = await tx.user.create({
        data: { firebase_uid: token.uid, phone_number: phone, full_name: name, role },
      });
      // Chủ quán cần có sẵn một quán để dùng các màn quản lý
      if (role === 'Owner') {
        await tx.restaurants.create({
          data: { owner_user_id: created.user_id, name: `Quán của ${name}` },
        });
      }
      return created;
    });

    // Đúng tên trường RegisterResponse trong ApiService.kt
    return {
      id: toNum(user.user_id),
      phoneNumber: user.phone_number,
      name: user.full_name,
      pfpUrl: user.profile_image_url,
    };
  }

  async addDeviceToken(user: User, deviceToken: unknown) {
    if (typeof deviceToken !== 'string' || !deviceToken) {
      throw new BadRequestException('Thiếu deviceToken');
    }
    // device_token là UNIQUE: máy đổi tài khoản thì chuyển token sang user mới
    await this.prisma.device_tokens.upsert({
      where: { device_token: deviceToken },
      create: { device_token: deviceToken, user_id: user.user_id },
      update: { user_id: user.user_id },
    });
  }

  async removeDeviceToken(user: User, deviceToken: string | undefined) {
    if (!deviceToken) throw new BadRequestException('Thiếu deviceToken');
    await this.prisma.device_tokens.deleteMany({
      where: { device_token: deviceToken, user_id: user.user_id },
    });
  }

  async ownedRestaurant(user: User) {
    const r = await this.prisma.restaurants.findUnique({ where: { owner_user_id: user.user_id } });
    if (!r) throw new NotFoundException('Chưa có nhà hàng');
    return { restaurantId: toNum(r.restaurant_id) };
  }
}
