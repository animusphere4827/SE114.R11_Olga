import { Injectable } from '@nestjs/common';
import type { DecodedIdToken } from 'firebase-admin/auth';
import { PrismaService } from '../prisma/prisma.service';

@Injectable()
export class UsersService {
  constructor(private readonly prisma: PrismaService) {}

  /** Lần đầu đăng nhập thì tạo user trong PostgreSQL, các lần sau cập nhật email. */
  syncFromFirebase(token: DecodedIdToken) {
    return this.prisma.user.upsert({
      where: { firebaseUid: token.uid },
      create: {
        firebaseUid: token.uid,
        email: token.email ?? null,
        displayName: (token.name as string | undefined) ?? null,
      },
      update: { email: token.email ?? null },
    });
  }
}
