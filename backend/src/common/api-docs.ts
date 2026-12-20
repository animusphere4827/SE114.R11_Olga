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

const RESTAURANT = { id: 1, name: 'Kryptchi Seoul', cldnrUrl: null, address: { name: 'Thu Duc', longitude: 106.8, latitude: 10.87 } };
const FOOD = {
    id: 3, foodName: 'Bibimbap bò', description: 'Cơm trộn rau củ và bò xào', soldAmount: 12, available: true, price: 45000,
    foodCategory: { id: 1, name: 'Com' }, restaurant: RESTAURANT, cldnrUrl: 'https://.../food-images/owner-1/abc.jpg',
};
const USER = { name: 'Khach hang mau', phoneNumber: '0900000002', role: 'User', pfpUrl: null };

export const EX = {
    food: FOOD,
    foodBody: { foodName: 'Bibimbap bò', description: 'Cơm trộn rau củ và bò xào', price: 45000, categoryId: 1, cldnrUrl: null, available: true },
    cart: { restaurant: RESTAURANT, orderDetails: [{ foodItem: FOOD, amount: 2 }], totalAmount: 90000 },
    user: USER,
    orderBody: {
        restaurantId: 1, paymentMethod: 'Cash | ZaloPay', userNote: 'It cay',
        address: { name: 'KTX khu A', latitude: 10.87, longitude: 106.8 },
        shippingInfoDetails: [{ foodItemId: 3, amount: 2 }],
    },
    order: {
        id: 3, orderTime: '2026-11-07T15:08:30', arrivedTime: null, totalPrice: 90000, userNote: '',
        restaurant: RESTAURANT, status: 'Pending', paymentMethod: 'ZaloPay', paymentStatus: 'Pending',
        address: { name: 'KTX khu A', longitude: 106.8, latitude: 10.87 },
        shippingInfoDetails: [{ foodItem: FOOD, amount: 2 }], user: USER,
    },
    notification: { id: 1, title: 'Cập nhật đơn hàng', content: 'Quán đã nhận đơn #3', dateTime: '2026-11-07T15:08:34', isRead: false },
};