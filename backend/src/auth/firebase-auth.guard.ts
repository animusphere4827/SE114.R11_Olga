import {
  CanActivate,
  ExecutionContext,
  Inject,
  Injectable,
  ServiceUnavailableException,
  UnauthorizedException,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import type { Auth, DecodedIdToken } from 'firebase-admin/auth';
import type { Request } from 'express';
import { FIREBASE_AUTH } from '../firebase/firebase.module';
import type { User } from '../generated/prisma/client';
import { PrismaService } from '../prisma/prisma.service';
import { normalizePhone } from './phone';
import { IS_PUBLIC_KEY } from './public.decorator';

/** user: token Firebase đã giải mã; dbUser: dòng trong bảng users (null nếu chưa đăng ký). */
export type AuthedRequest = Request & { user: DecodedIdToken; dbUser: User | null };

/**
 * Guard toàn cục: mọi route đều cần header "Authorization: Bearer <Firebase ID token>",
 * trừ route gắn @Public().
 */
@Injectable()
export class FirebaseAuthGuard implements CanActivate {
  constructor(
    @Inject(FIREBASE_AUTH) private readonly auth: Auth,
    private readonly reflector: Reflector,
    private readonly prisma: PrismaService,
  ) { }

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const isPublic = this.reflector.getAllAndOverride<boolean>(IS_PUBLIC_KEY, [
      context.getHandler(),
      context.getClass(),
    ]);
    if (isPublic) return true;

    const req = context.switchToHttp().getRequest<AuthedRequest>();
    const header = req.headers.authorization ?? '';
    const [scheme, token] = header.split(' ');
    if (scheme !== 'Bearer' || !token) {
      throw new UnauthorizedException('Thiếu Firebase ID token');
    }

    try {
      // checkRevoked = true: token của tài khoản đã bị thu hồi/khóa sẽ bị từ chối
      req.user = await this.auth.verifyIdToken(token, true);
    } catch (err) {
      const code = (err as { code?: string }).code ?? '';
      // Lỗi kết nối tới Firebase: không phải lỗi của token → 503 để app thử lại, không đăng xuất
      if (
        code === 'app/network-error' ||
        code === 'app/network-timeout' ||
        code === 'auth/internal-error'
      ) {
        throw new ServiceUnavailableException('Không kết nối được Firebase, vui lòng thử lại');
      }
      // Còn lại (hết hạn, sai chữ ký, bị thu hồi, tài khoản bị khóa...) → 401
      throw new UnauthorizedException('Token không hợp lệ hoặc đã hết hạn');
    }
    req.dbUser = await this.findDbUser(req.user);
    return true;
  }

  /** Tìm user theo firebase_uid; chưa có thì liên kết với tài khoản cũ cùng số điện thoại. */
  private async findDbUser(token: DecodedIdToken): Promise<User | null> {
    const byUid = await this.prisma.user.findUnique({ where: { firebase_uid: token.uid } });
    if (byUid) return byUid;

    const phone = normalizePhone(token.phone_number);
    if (!phone) return null;
    const byPhone = await this.prisma.user.findUnique({ where: { phone_number: phone } });
    if (!byPhone || byPhone.firebase_uid) return null;
    return this.prisma.user.update({
      where: { user_id: byPhone.user_id },
      data: { firebase_uid: token.uid },
    });
  }
}
