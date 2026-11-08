"""Sinh Postman collection + environment cho R03. Chạy: python -I gen_postman.py <out_dir>"""
import json, sys, os

out = sys.argv[1]

def req(name, method, path, *, base='{{baseUrl}}', auth='user', query=None, body=None, expect=200, tests_extra='', desc=''):
    url_raw = base + '/' + path
    q = [{'key': k, 'value': v} for k, v in (query or {}).items()]
    if q:
        url_raw += '?' + '&'.join(f"{x['key']}={x['value']}" for x in q)
    r = {
        'method': method,
        'header': [{'key': 'Accept', 'value': 'application/json'}],
        'url': {'raw': url_raw, 'host': [base], 'path': path.split('/'), **({'query': q} if q else {})},
        'description': desc,
    }
    if auth == 'none':
        r['auth'] = {'type': 'noauth'}
    else:
        tok = '{{ownerToken}}' if auth == 'owner' else '{{userToken}}'
        r['auth'] = {'type': 'bearer', 'bearer': [{'key': 'token', 'value': tok, 'type': 'string'}]}
    if body is not None:
        r['header'].append({'key': 'Content-Type', 'value': 'application/json'})
        r['body'] = {'mode': 'raw', 'raw': json.dumps(body, ensure_ascii=False, indent=2), 'options': {'raw': {'language': 'json'}}}
    codes = expect if isinstance(expect, list) else [expect]
    test = [f"pm.test('HTTP {'/'.join(map(str, codes))}', () => pm.expect(pm.response.code).to.be.oneOf({codes}));"]
    if tests_extra:
        test.append(tests_extra)
    return {'name': name, 'request': r, 'event': [{'listen': 'test', 'script': {'type': 'text/javascript', 'exec': test}}]}

ORDER_BODY = {
    'restaurantId': '{{restaurantId}}', 'paymentMethod': 'Cash', 'userNote': 'Postman test',
    'address': {'name': 'KTX khu A, Thu Duc', 'latitude': 10.87, 'longitude': 106.8},
    'shippingInfoDetails': [{'foodItemId': '{{foodId}}', 'amount': 2}],
}

folders = [
    ('00 Health & public', [
        req('GET /health', 'GET', 'health', base='{{rootUrl}}', auth='none', tests_extra="pm.test('status ok', () => pm.expect(pm.response.json().status).to.eql('ok'));",
            desc='Không có prefix /api nên dùng {{rootUrl}}.'),
        req('GET categories (public)', 'GET', 'categories', auth='none'),
        req('GET recommended/bysoldamount', 'GET', 'fooditems/recommended/bysoldamount', auth='none', query={'pageNumber': '0', 'pageSize': '10'}),
        req('GET recommended/byrating', 'GET', 'fooditems/recommended/byrating', auth='none', query={'pageNumber': '0', 'pageSize': '10'}),
        req('GET recommended/bylocation', 'GET', 'fooditems/recommended/bylocation', auth='none', query={'latitude': '10.87', 'longitude': '106.8', 'pageNumber': '0', 'pageSize': '10'}),
        req('GET recommended/bylocation thiếu lat/lng → 400', 'GET', 'fooditems/recommended/bylocation', auth='none', expect=400),
    ]),
    ('01 Auth & user (UC01–02)', [
        req('GET users/info không token → 401', 'GET', 'users/info', auth='none', expect=401),
        req('GET users/info token sai → 401', 'GET', 'users/info', auth='none', expect=401,
            desc='Thêm header Authorization: Bearer abc ở tab Headers.'),
        req('POST users/register', 'POST', 'users/register', body={'name': 'Khach Postman', 'role': 'User'}, expect=[200, 201, 409],
            desc='Token phải là Firebase ID token của SĐT chưa đăng ký (xem backend/dev-token.mjs). 409 nếu đã đăng ký.'),
        req('GET users/info (User)', 'GET', 'users/info', tests_extra="pm.test('có role', () => pm.expect(pm.response.json()).to.have.property('role'));"),
        req('GET users/me', 'GET', 'users/me'),
        req('POST users/device-token', 'POST', 'users/device-token', body={'deviceToken': 'postman-test-token'}, expect=[200, 201]),
        req('DELETE users/device-token', 'DELETE', 'users/device-token', query={'deviceToken': 'postman-test-token'}, expect=[200, 204]),
        req('GET users/ownedrestaurant (User) → 403', 'GET', 'users/ownedrestaurant', expect=403),
        req('GET users/ownedrestaurant (Owner)', 'GET', 'users/ownedrestaurant', auth='owner',
            tests_extra="const j = pm.response.json(); if (j && j.restaurantId) pm.collectionVariables.set('restaurantId', j.restaurantId);"),
    ]),
    ('02 Món ăn (UC03–04, UC10)', [
        req('GET fooditems (lọc + phân trang)', 'GET', 'fooditems', query={'pageNumber': '0', 'pageSize': '10', 'isAvailableOnly': 'true'},
            tests_extra="const j = pm.response.json(); if (Array.isArray(j) && j.length) { pm.collectionVariables.set('foodId', j[0].id); pm.collectionVariables.set('restaurantId', j[0].restaurant.id); }"),
        req('GET fooditems tìm "pho"', 'GET', 'fooditems', query={'nameContains': 'pho', 'isAvailableOnly': 'true'}),
        req('GET fooditems/{id}', 'GET', 'fooditems/{{foodId}}'),
        req('GET fooditems/999999 → 404', 'GET', 'fooditems/999999', expect=404),
        req('GET fooditems/{id}/ratings', 'GET', 'fooditems/{{foodId}}/ratings'),
        req('GET fooditems/{id}/ratings/summary', 'GET', 'fooditems/{{foodId}}/ratings/summary'),
        req('POST fooditems (User) → 403', 'POST', 'fooditems', body={'foodName': 'X', 'price': 1000, 'categoryId': 1}, expect=403),
        req('POST fooditems (Owner)', 'POST', 'fooditems', auth='owner', expect=[200, 201],
            body={'foodName': 'Mon Postman', 'description': 'Tao tu Postman', 'price': 30000, 'categoryId': 1, 'cldnrUrl': None, 'available': True},
            tests_extra="const j = pm.response.json(); if (j && j.id) pm.collectionVariables.set('newFoodId', j.id);"),
        req('PUT fooditems/{id} tắt còn hàng (Owner)', 'PUT', 'fooditems/{{newFoodId}}', auth='owner', body={'available': False}),
        req('POST fooditems giá âm → 400', 'POST', 'fooditems', auth='owner', body={'foodName': 'X', 'price': -1, 'categoryId': 1}, expect=400),
        req('POST images/custom/food (Owner, multipart)', 'POST', 'images/custom/food', auth='owner', expect=[200, 201],
            desc='Tab Body → form-data, key "file" kiểu File, chọn ảnh ≤ 5 MB.'),
        req('GET restaurants/{id}/ratings (Owner)', 'GET', 'restaurants/{{restaurantId}}/ratings', auth='owner'),
    ]),
    ('03 Giỏ hàng (UC04)', [
        req('POST cart thêm món', 'POST', 'cart', query={'foodItemId': '{{foodId}}', 'amount': '2'}, expect=[200, 201]),
        req('GET cart', 'GET', 'cart', tests_extra="pm.test('mảng giỏ', () => pm.expect(pm.response.json()).to.be.an('array'));"),
        req('GET cart/{restaurantId}', 'GET', 'cart/{{restaurantId}}'),
        req('DELETE cart/item', 'DELETE', 'cart/item', query={'foodItemId': '{{foodId}}'}, expect=[200, 204]),
        req('DELETE cart/item thiếu id → 400', 'DELETE', 'cart/item', expect=400),
        req('DELETE cart/ordered', 'DELETE', 'cart/ordered', query={'restaurantId': '{{restaurantId}}'}, expect=[200, 204]),
    ]),
    ('04 Đặt đơn & thanh toán (UC05–06)', [
        req('POST shippinginfo/order (Cash)', 'POST', 'shippinginfo/order', body=ORDER_BODY, expect=[200, 201],
            tests_extra="pm.collectionVariables.set('orderId', pm.response.json().id);"),
        req('POST shippinginfo/order thiếu địa chỉ → 400', 'POST', 'shippinginfo/order', expect=400,
            body={**ORDER_BODY, 'address': {'name': ''}}),
        req('POST shippinginfo/order sai quán → 400', 'POST', 'shippinginfo/order', expect=400,
            body={**ORDER_BODY, 'restaurantId': 999999}),
        req('POST shippinginfo/order (ZaloPay)', 'POST', 'shippinginfo/order', expect=[200, 201],
            body={**ORDER_BODY, 'paymentMethod': 'ZaloPay'},
            tests_extra="pm.collectionVariables.set('zpOrderId', pm.response.json().id);"),
        req('POST payments/zalopay/create', 'POST', 'payments/zalopay/create', body={'shippingInfoId': '{{zpOrderId}}'}, expect=[200, 201],
            tests_extra="pm.test('có zpTransToken', () => pm.expect(pm.response.json().zpTransToken).to.be.a('string'));"),
        req('POST payments/zalopay/create đơn Cash → 400', 'POST', 'payments/zalopay/create', body={'shippingInfoId': '{{orderId}}'}, expect=400),
        req('POST payments/zalopay/callback MAC sai', 'POST', 'payments/zalopay/callback', auth='none', body={'data': '{"app_trans_id":"x","amount":1}', 'mac': 'sai'},
            tests_extra="pm.test('return_code -1', () => pm.expect(pm.response.json().return_code).to.eql(-1));"),
        req('POST approve đơn ZaloPay chưa trả → 409', 'POST', 'shippinginfo/{{zpOrderId}}/approve', auth='owner', expect=409),
    ]),
    ('05 Vòng đời đơn (UC07–09)', [
        req('GET shippinginfo (lịch sử)', 'GET', 'shippinginfo', query={'pageNumber': '0', 'pageSize': '10'}),
        req('GET shippinginfo/pending', 'GET', 'shippinginfo/pending'),
        req('GET shippinginfo/detail/{id}', 'GET', 'shippinginfo/detail/{{orderId}}'),
        req('GET shippinginfo/history/{id}', 'GET', 'shippinginfo/history/{{orderId}}'),
        req('GET shippinginfo/owner/pending (Owner)', 'GET', 'shippinginfo/owner/pending', auth='owner'),
        req('POST deliver khi Pending → 409 (TC20)', 'POST', 'shippinginfo/{{orderId}}/deliver', auth='owner', expect=409),
        req('POST approve bởi User → 403', 'POST', 'shippinginfo/{{orderId}}/approve', expect=403),
        req('POST approve (Owner)', 'POST', 'shippinginfo/{{orderId}}/approve', auth='owner', expect=[200, 201]),
        req('POST deliver (Owner)', 'POST', 'shippinginfo/{{orderId}}/deliver', auth='owner', expect=[200, 201]),
        req('POST rating trước khi Completed → 409', 'POST', 'shippinginfo/{{orderId}}/rating', body={'star': 5, 'comment': 'Ngon'}, expect=409),
        req('POST setdelivered (Owner)', 'POST', 'shippinginfo/{{orderId}}/setdelivered', auth='owner', expect=[200, 201]),
        req('POST setcompleted (User)', 'POST', 'shippinginfo/{{orderId}}/setcompleted', expect=[200, 201]),
        req('POST rating star=6 → 400', 'POST', 'shippinginfo/{{orderId}}/rating', body={'star': 6}, expect=400),
        req('POST rating', 'POST', 'shippinginfo/{{orderId}}/rating', body={'star': 5, 'comment': 'Ngon, giao nhanh'}, expect=[200, 201]),
        req('POST rating lần 2 → 409', 'POST', 'shippinginfo/{{orderId}}/rating', body={'star': 4}, expect=409),
    ]),
    ('06 Thông báo (UC09)', [
        req('GET users/notifications', 'GET', 'users/notifications',
            tests_extra="const j = pm.response.json(); if (Array.isArray(j) && j.length) pm.collectionVariables.set('notificationId', j[0].id);"),
        req('GET users/notifications/{id} (đánh dấu đã đọc)', 'GET', 'users/notifications/{{notificationId}}',
            tests_extra="pm.test('isRead', () => pm.expect(pm.response.json().isRead).to.eql(true));"),
    ]),
]

collection = {
    'info': {
        'name': 'CrypterFood API (SE114)',
        'description': 'R03 – Collection kiểm thử API backend NestJS. Chạy theo thứ tự folder (Runner): các request sau dùng biến do request trước lưu (foodId, restaurantId, orderId...).\n\nToken: chạy `node --env-file=.env dev-token.mjs <uid> <+84...>` trong backend/ để lấy Firebase ID token cho tài khoản User và Owner, dán vào environment.',
        'schema': 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json',
    },
    'item': [{'name': n, 'item': items} for n, items in folders],
    'variable': [{'key': k, 'value': ''} for k in ['foodId', 'restaurantId', 'newFoodId', 'orderId', 'zpOrderId', 'notificationId']],
}

def env(name, base):
    return {'name': name, 'values': [
        {'key': 'baseUrl', 'value': base, 'enabled': True},
        {'key': 'rootUrl', 'value': base[:-4], 'enabled': True},
        {'key': 'userToken', 'value': '', 'type': 'secret', 'enabled': True},
        {'key': 'ownerToken', 'value': '', 'type': 'secret', 'enabled': True},
    ], '_postman_variable_scope': 'environment'}

os.makedirs(out, exist_ok=True)
with open(os.path.join(out, 'CrypterFood.postman_collection.json'), 'w', encoding='utf-8') as f:
    json.dump(collection, f, ensure_ascii=False, indent=2)
with open(os.path.join(out, 'local.postman_environment.json'), 'w', encoding='utf-8') as f:
    json.dump(env('CrypterFood local', 'http://localhost:3000/api'), f, ensure_ascii=False, indent=2)
with open(os.path.join(out, 'staging.postman_environment.json'), 'w', encoding='utf-8') as f:
    json.dump(env('CrypterFood staging (Azure)', 'https://olga-effrexdwfeh4gbc5.southeastasia-01.azurewebsites.net/api'), f, ensure_ascii=False, indent=2)
print(sum(len(i) for _, i in folders), 'requests')
