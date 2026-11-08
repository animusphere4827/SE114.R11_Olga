import {
  ArgumentsHost,
  Catch,
  ExceptionFilter,
  HttpException,
  HttpStatus,
  Logger,
} from '@nestjs/common';
import type { Request, Response } from 'express';
import { Prisma } from '../generated/prisma/client';

/** Định dạng lỗi thống nhất cho app (R07). */
export type ErrorBody = {
  statusCode: number;
  error: string;
  /** Câu thông báo có thể hiện thẳng cho người dùng */
  message: string;
  /** Danh sách lỗi chi tiết (ví dụ lỗi validate từng trường) */
  details?: string[];
  path: string;
  timestamp: string;
};

const REASON: Record<number, string> = {
  400: 'Bad Request',
  401: 'Unauthorized',
  403: 'Forbidden',
  404: 'Not Found',
  409: 'Conflict',
  413: 'Payload Too Large',
  415: 'Unsupported Media Type',
  422: 'Unprocessable Entity',
  500: 'Internal Server Error',
  502: 'Bad Gateway',
  503: 'Service Unavailable',
};

/** Lỗi Prisma hay gặp → mã HTTP có nghĩa thay vì 500 */
function fromPrisma(e: Prisma.PrismaClientKnownRequestError): { status: number; message: string } | null {
  switch (e.code) {
    case 'P2002':
      return { status: HttpStatus.CONFLICT, message: 'Dữ liệu đã tồn tại' };
    case 'P2025':
      return { status: HttpStatus.NOT_FOUND, message: 'Không tìm thấy dữ liệu' };
    case 'P2003':
      return { status: HttpStatus.BAD_REQUEST, message: 'Dữ liệu liên kết không hợp lệ' };
    default:
      return null;
  }
}

export function toErrorBody(exception: unknown, path: string, now = new Date()): ErrorBody {
  let status = HttpStatus.INTERNAL_SERVER_ERROR;
  let message = 'Lỗi máy chủ, vui lòng thử lại sau';
  let details: string[] | undefined;

  if (exception instanceof HttpException) {
    status = exception.getStatus();
    const res = exception.getResponse();
    const raw = typeof res === 'string' ? res : (res as { message?: unknown }).message;
    if (Array.isArray(raw)) {
      details = raw.map(String);
      message = details[0] ?? exception.message;
    } else if (typeof raw === 'string' && raw) {
      message = raw;
    } else {
      message = exception.message;
    }
  } else if (exception instanceof Prisma.PrismaClientKnownRequestError) {
    const mapped = fromPrisma(exception);
    if (mapped) ({ status, message } = mapped);
  }

  return {
    statusCode: status,
    error: REASON[status] ?? 'Error',
    message,
    ...(details && details.length > 1 ? { details } : {}),
    path,
    timestamp: now.toISOString(),
  };
}

/**
 * Bắt mọi exception: HttpException giữ nguyên mã, lỗi Prisma quen thuộc đổi sang 404/409/400,
 * còn lại trả 500 với câu chung chung (không lộ stack/SQL ra ngoài) và ghi log đầy đủ.
 */
@Catch()
export class AllExceptionsFilter implements ExceptionFilter {
  private readonly logger = new Logger('HttpError');

  catch(exception: unknown, host: ArgumentsHost): void {
    const ctx = host.switchToHttp();
    const req = ctx.getRequest<Request>();
    const res = ctx.getResponse<Response>();
    const body = toErrorBody(exception, req.originalUrl ?? req.url);

    if (body.statusCode >= 500) {
      this.logger.error(
        `${req.method} ${body.path} → ${body.statusCode}`,
        exception instanceof Error ? exception.stack : String(exception),
      );
    }
    res.status(body.statusCode).json(body);
  }
}
