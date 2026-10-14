import { createParamDecorator, ExecutionContext, ForbiddenException } from '@nestjs/common';
import type { User } from '../generated/prisma/client';
import type { AuthedRequest } from './firebase-auth.guard';

/** User trong DB của người gọi API. Chưa đăng ký (POST users/register) thì trả 403. */
export const CurrentDbUser = createParamDecorator((_data: unknown, ctx: ExecutionContext): User => {
  const user = ctx.switchToHttp().getRequest<AuthedRequest>().dbUser;
  if (!user) throw new ForbiddenException('Tài khoản chưa đăng ký');
  return user;
});
