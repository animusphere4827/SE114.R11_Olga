import {
  BadRequestException,
  ConflictException,
  Injectable,
  NotFoundException,
} from '@nestjs/common';
import type { User } from '../generated/prisma/client';
import { normalizePhone } from '../auth/phone';
import type { AuthUser } from '../auth/supabase-auth.service';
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
   * App gửi {name, role, phoneNumber} ngay sau khi đăng ký email + mật khẩu.
   * Số điện thoại dùng để liên lạc khi giao hàng; nếu token đã xác thực SĐT (tài khoản OTP cũ) thì lấy từ token.
   */
  async register(
    token: AuthUser,
    existing: User | null,
    body: { name?: unknown; role?: unknown; phoneNumber?: unknown },
  ) {
    if (existing) throw new ConflictException('Tài khoản đã đăng ký');

    const name = typeof body?.name === 'string' ? body.name.trim() : '';
    if (!name) throw new BadRequestException('Thiếu tên');
    const role = body?.role === 'Owner' ? 'Owner' : body?.role === 'User' ? 'User' : null;
    if (!role) throw new BadRequestException('role phải là User hoặc Owner');
    const phone =
      normalizePhone(token.phone) ??
      normalizePhone(typeof body?.phoneNumber === 'string' ? body.phoneNumber : null);
    if (!phone || !/^0\d{9,10}$/.test(phone)) throw new BadRequestException('Số điện thoại không hợp lệ');

    const taken = await this.prisma.user.findUnique({ where: { phone_number: phone } });
    if (taken) throw new ConflictException('Số điện thoại đã được đăng ký');

    // RoomCy: chủ trọ (role Owner) tự tạo nhà trọ sau khi đăng ký, không tạo sẵn quán như C-Food
    const user = await this.prisma.user.create({
      data: { supabase_uid: token.uid, phone_number: phone, full_name: name, role },
    });

    // Đúng tên trường RegisterResponse trong ApiService.kt
    return {
      id: toNum(user.user_id),
      phoneNumber: user.phone_number,
      name: user.full_name,
      pfpUrl: user.profile_image_url,
    };
  }

  async ownedRestaurant(user: User) {
    const r = await this.prisma.restaurants.findUnique({ where: { owner_user_id: user.user_id } });
    if (!r) throw new NotFoundException('Chưa có nhà hàng');
    return { restaurantId: toNum(r.restaurant_id) };
  }
}
