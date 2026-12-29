import { applyDecorators } from '@nestjs/common';
import { ApiBody, ApiOkResponse, ApiOperation, ApiQuery } from '@nestjs/swagger';

type Q = { name: string; type?: 'number' | 'boolean'; desc?: string };

/** Mô tả Swagger cho 1 route: tóm tắt, query, body mẫu, response mẫu */
export function ApiDoc(summary: string, opts: { query?: Q[]; body?: object; res?: unknown } = {}) {
    const list: MethodDecorator[] = [ApiOperation({ summary })];
    for (const q of opts.query ?? []) {
        const type = q.type === 'number' ? Number : q.type === 'boolean' ? Boolean : String;
        list.push(ApiQuery({ name: q.name, required: false, type, description: q.desc }));
    }
    if (opts.body) list.push(ApiBody({ schema: { type: 'object', example: opts.body } }));
    if (opts.res !== undefined) list.push(ApiOkResponse({ schema: { example: opts.res } }));
    return applyDecorators(...list);
}

const PAGE: Q[] = [{ name: 'pageNumber', type: 'number', desc: 'bắt đầu từ 0' }, { name: 'pageSize', type: 'number', desc: 'mặc định 10' }];
export const Q = { PAGE };

const USER = { name: 'Khach hang mau', phoneNumber: '0900000002', role: 'User', pfpUrl: null };

export const EX = {
    user: USER,
    notification: {
        id: 1, title: 'Lịch hẹn đã được xác nhận', content: 'Chủ trọ đã xác nhận lịch xem phòng lúc 10:00 30/12. (Lịch hẹn #59)',
        dateTime: '2026-12-28T15:08:34', isRead: false,
    },
};