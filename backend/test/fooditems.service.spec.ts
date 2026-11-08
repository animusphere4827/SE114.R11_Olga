// R10 – Unit test FoodItemsService + validate DTO món
import { CreateFoodSchema, UpdateFoodSchema, parseBody } from '../src/fooditems/food-item.dto';
import { FoodItemsService } from '../src/fooditems/fooditems.service';
import { foodRow, makeUser, statusOf } from './helpers';


/** Lấy các giá trị tham số đã bind vào câu SQL Prisma (tagged template). */
function sqlValues(call: unknown[]): unknown[] {
  const [strings, ...vals] = call as [TemplateStringsArray, ...unknown[]];
  void strings;
  return vals.flatMap((v) => {
    const s = v as { values?: unknown[] };
    return s && Array.isArray(s.values) ? s.values : [v];
  });
}

function setup() {
  const prisma = {
    $queryRaw: jest.fn().mockResolvedValue([foodRow()]),
    restaurants: { findUnique: jest.fn().mockResolvedValue({ restaurant_id: 1n }) },
    food_categories: { findUnique: jest.fn().mockResolvedValue({ category_id: 1n }) },
    food_items: {
      create: jest.fn().mockResolvedValue({ food_item_id: 3n }),
      findUnique: jest.fn().mockResolvedValue({ food_item_id: 3n, restaurant_id: 1n }),
      update: jest.fn(),
    },
  };
  return { svc: new FoodItemsService(prisma as never), prisma };
}

describe('FoodItemsService.list', () => {
  it('trả về đúng format FoodItemResponse (số thay vì bigint/Decimal)', async () => {
    const { svc } = setup();
    const [f] = await svc.list({});
    expect(f).toMatchObject({ id: 3, price: 45000, soldAmount: 12, foodCategory: { id: 1 }, restaurant: { id: 1 } });
  });

  it('phân trang: pageNumber=2, pageSize=10 → LIMIT 10 OFFSET 20', async () => {
    const { svc, prisma } = setup();
    await svc.list({ pageNumber: '2', pageSize: '10' });
    const vals = sqlValues(prisma.$queryRaw.mock.calls[0]);
    expect(vals.slice(-2)).toEqual([10, 20]);
  });

  it('pageSize bị kẹp trong [1, 100], pageNumber âm → 0', async () => {
    const { svc, prisma } = setup();
    await svc.list({ pageNumber: '-5', pageSize: '1000' });
    expect(sqlValues(prisma.$queryRaw.mock.calls[0]).slice(-2)).toEqual([100, 0]);
  });

  it('tìm theo tên dùng ILIKE %...% (TC10)', async () => {
    const { svc, prisma } = setup();
    await svc.list({ nameContains: ' pho ' });
    expect(sqlValues(prisma.$queryRaw.mock.calls[0])).toContain('%pho%');
  });

  it('hết dữ liệu → mảng rỗng', async () => {
    const { svc, prisma } = setup();
    prisma.$queryRaw.mockResolvedValue([]);
    await expect(svc.list({ pageNumber: '99' })).resolves.toEqual([]);
  });

  it('getById không có → 404', async () => {
    const { svc, prisma } = setup();
    prisma.$queryRaw.mockResolvedValue([]);
    expect(await statusOf(svc.getById(999))).toBe(404);
  });
});

describe('FoodItemsService create/update (Owner)', () => {
  const owner = makeUser({ user_id: 2n, role: 'Owner' });
  const dto = { foodName: 'Pho bo', price: 50000, categoryId: 1 };

  it('owner chưa có quán → 403', async () => {
    const { svc, prisma } = setup();
    prisma.restaurants.findUnique.mockResolvedValue(null);
    expect(await statusOf(svc.create(owner, dto))).toBe(403);
  });

  it('categoryId không tồn tại → 400', async () => {
    const { svc, prisma } = setup();
    prisma.food_categories.findUnique.mockResolvedValue(null);
    expect(await statusOf(svc.create(owner, dto))).toBe(400);
  });

  it('tạo món gắn vào quán của owner, mặc định còn hàng', async () => {
    const { svc, prisma } = setup();
    await svc.create(owner, dto);
    expect(prisma.food_items.create).toHaveBeenCalledWith({
      data: expect.objectContaining({ restaurant_id: 1n, category_id: 1n, name: 'Pho bo', available: true }),
    });
  });

  it('sửa món của quán khác → 403 (không sửa)', async () => {
    const { svc, prisma } = setup();
    prisma.food_items.findUnique.mockResolvedValue({ food_item_id: 3n, restaurant_id: 99n });
    expect(await statusOf(svc.update(owner, 3, { available: false }))).toBe(403);
    expect(prisma.food_items.update).not.toHaveBeenCalled();
  });

  it('sửa món không tồn tại → 404', async () => {
    const { svc, prisma } = setup();
    prisma.food_items.findUnique.mockResolvedValue(null);
    expect(await statusOf(svc.update(owner, 3, { available: false }))).toBe(404);
  });

  it('tắt còn hàng chỉ cập nhật trường available (TC23)', async () => {
    const { svc, prisma } = setup();
    await svc.update(owner, 3, { available: false });
    const data = prisma.food_items.update.mock.calls[0][0].data;
    expect(data.available).toBe(false);
    expect(data.name).toBeUndefined();
    expect(data.price).toBeUndefined();
  });
});

describe('Validate DTO món', () => {
  it('hợp lệ: ép kiểu price/categoryId từ chuỗi', () => {
    expect(parseBody(CreateFoodSchema, { foodName: ' Bun ', price: '30000', categoryId: '2' })).toMatchObject({
      foodName: 'Bun', price: 30000, categoryId: 2,
    });
  });

  it.each([
    [{ price: 1000, categoryId: 1 }],
    [{ foodName: 'X', price: -1, categoryId: 1 }],
    [{ foodName: 'X', price: 0, categoryId: 1 }],
    [{ foodName: 'X', price: 1000, categoryId: 1, cldnrUrl: 'khong-phai-url' }],
  ])('không hợp lệ → 400: %j', async (body) => {
    expect(await statusOf(() => parseBody(CreateFoodSchema, body))).toBe(400);
  });

  it('PUT body rỗng → 400', async () => {
    expect(await statusOf(() => parseBody(UpdateFoodSchema, {}))).toBe(400);
  });
});
