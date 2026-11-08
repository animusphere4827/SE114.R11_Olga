// R07 – Định dạng lỗi thống nhất
import { BadRequestException, ConflictException, ForbiddenException, NotFoundException } from '@nestjs/common';
import { Prisma } from '../src/generated/prisma/client';
import { AllExceptionsFilter, toErrorBody } from '../src/common/http-exception.filter';

const NOW = new Date('2026-11-09T00:00:00Z');

describe('toErrorBody', () => {
  it('HttpException giữ nguyên mã và câu thông báo', () => {
    expect(toErrorBody(new ConflictException('Đơn đã bị hủy'), '/api/x', NOW)).toEqual({
      statusCode: 409, error: 'Conflict', message: 'Đơn đã bị hủy', path: '/api/x', timestamp: NOW.toISOString(),
    });
    expect(toErrorBody(new ForbiddenException('Không có quyền'), '/p', NOW).statusCode).toBe(403);
    expect(toErrorBody(new NotFoundException(), '/p', NOW)).toMatchObject({ statusCode: 404, error: 'Not Found' });
  });

  it('lỗi validate nhiều trường → message = lỗi đầu, details = tất cả', () => {
    const body = toErrorBody(new BadRequestException(['price: Giá phải > 0', 'foodName: trống']), '/p', NOW);
    expect(body.message).toBe('price: Giá phải > 0');
    expect(body.details).toEqual(['price: Giá phải > 0', 'foodName: trống']);
  });

  it('lỗi lạ → 500, không lộ chi tiết nội bộ', () => {
    const body = toErrorBody(new Error('SELECT * FROM users failed: password=...'), '/p', NOW);
    expect(body).toMatchObject({ statusCode: 500, message: 'Lỗi máy chủ, vui lòng thử lại sau' });
    expect(JSON.stringify(body)).not.toContain('SELECT');
  });

  it.each([
    ['P2002', 409],
    ['P2025', 404],
    ['P2003', 400],
    ['P9999', 500],
  ])('Prisma %s → %d', (code, status) => {
    const e = new Prisma.PrismaClientKnownRequestError('x', { code, clientVersion: 'test' });
    expect(toErrorBody(e, '/p', NOW).statusCode).toBe(status);
  });
});

describe('AllExceptionsFilter', () => {
  it('ghi status + JSON vào response', () => {
    const json = jest.fn();
    const status = jest.fn().mockReturnValue({ json });
    const host = {
      switchToHttp: () => ({
        getRequest: () => ({ method: 'GET', originalUrl: '/api/cart/item' }),
        getResponse: () => ({ status }),
      }),
    };
    new AllExceptionsFilter().catch(new BadRequestException('Thiếu foodItemId'), host as never);
    expect(status).toHaveBeenCalledWith(400);
    expect(json.mock.calls[0][0]).toMatchObject({ statusCode: 400, message: 'Thiếu foodItemId', path: '/api/cart/item' });
  });
});
