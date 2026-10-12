import {
  CanActivate,
  ExecutionContext,
  Inject,
  Injectable,
  UnauthorizedException,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import type { Auth, DecodedIdToken } from 'firebase-admin/auth';
import type { Request } from 'express';
import { FIREBASE_AUTH } from '../firebase/firebase.module';
import { IS_PUBLIC_KEY } from './public.decorator';

export type AuthedRequest = Request & { user: DecodedIdToken };

/**
 * Guard toàn cục: mọi route đều cần header "Authorization: Bearer <Firebase ID token>",
 * trừ route gắn @Public().
 */
@Injectable()
export class FirebaseAuthGuard implements CanActivate {
  constructor(
    @Inject(FIREBASE_AUTH) private readonly auth: Auth,
    private readonly reflector: Reflector,
  ) {}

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
      return true;
    } catch {
      throw new UnauthorizedException('Token không hợp lệ hoặc đã hết hạn');
    }
  }
}
