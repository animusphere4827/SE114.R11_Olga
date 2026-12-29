import { BadRequestException } from '@nestjs/common';
import type { z } from 'zod';

/** Kiểm tra body theo schema, sai thì trả 400 kèm danh sách lỗi. */
export function parseBody<T>(schema: z.ZodType<T>, body: unknown): T {
  const r = schema.safeParse(body ?? {});
  if (!r.success) {
    throw new BadRequestException(r.error.issues.map((i) => `${i.path.join('.') || 'body'}: ${i.message}`));
  }
  return r.data;
}
