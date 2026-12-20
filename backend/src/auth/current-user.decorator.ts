import { createParamDecorator, ExecutionContext } from '@nestjs/common';
import type { AuthedRequest } from './supabase-auth.guard';
import type { AuthUser } from './supabase-auth.service';

/** Người dùng Supabase Auth đang gọi API. */
export const CurrentUser = createParamDecorator(
  (_data: unknown, ctx: ExecutionContext): AuthUser =>
    ctx.switchToHttp().getRequest<AuthedRequest>().user,
);
