import {
  CanActivate,
  ExecutionContext,
  ForbiddenException,
  Injectable,
  SetMetadata,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import type { AuthedRequest } from './supabase-auth.guard';

export type Role = 'User' | 'Owner' | 'Admin';
export const ROLES_KEY = 'roles';

/** Giới hạn route theo role trong bảng users, ví dụ @Roles('Owner', 'Admin'). */
export const Roles = (...roles: Role[]) => SetMetadata(ROLES_KEY, roles);

@Injectable()
export class RolesGuard implements CanActivate {
  constructor(private readonly reflector: Reflector) {}

  canActivate(context: ExecutionContext): boolean {
    const roles = this.reflector.getAllAndOverride<Role[] | undefined>(ROLES_KEY, [
      context.getHandler(),
      context.getClass(),
    ]);
    if (!roles?.length) return true;

    const user = context.switchToHttp().getRequest<AuthedRequest>().dbUser;
    if (!user) throw new ForbiddenException('Tài khoản chưa đăng ký');
    if (!roles.includes(user.role as Role)) throw new ForbiddenException('Không có quyền');
    return true;
  }
}
