import {
  CanActivate,
  ExecutionContext,
  Injectable,
  UnauthorizedException,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import type { Request } from 'express';
import type { User } from '../generated/prisma/client';
import { PrismaService } from '../prisma/prisma.service';
import { normalizePhone } from './phone';
import { IS_PUBLIC_KEY } from './public.decorator';
import { AuthUser, SupabaseAuthService } from './supabase-auth.service';

/** user: người dùng Supabase Auth; dbUser: dòng trong bảng users (null nếu chưa đăng ký). */
export type AuthedRequest = Request & { user: AuthUser; dbUser: User | null };

/**
 * Guard toàn cục: mọi route đều cần header "Authorization: Bearer <Supabase access token>",
 * trừ route gắn @Public().
 */
@Injectable()
export class SupabaseAuthGuard implements CanActivate {
  constructor(
    private readonly auth: SupabaseAuthService,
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
      throw new UnauthorizedException('Thiếu access token');
    }

    req.user = await this.auth.verifyToken(token);
    req.dbUser = await this.findDbUser(req.user);
    return true;
  }

  /** Tìm user theo supabase_uid; chưa có thì liên kết với tài khoản cũ cùng số điện thoại. */
  private async findDbUser(token: AuthUser): Promise<User | null> {
    const byUid = await this.prisma.user.findUnique({ where: { supabase_uid: token.uid } });
    if (byUid) return byUid;

    const phone = normalizePhone(token.phone);
    if (!phone) return null;
    const byPhone = await this.prisma.user.findUnique({ where: { phone_number: phone } });
    if (!byPhone || byPhone.supabase_uid) return null;
    return this.prisma.user.update({
      where: { user_id: byPhone.user_id },
      data: { supabase_uid: token.uid },
    });
  }
}
