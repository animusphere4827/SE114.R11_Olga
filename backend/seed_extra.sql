-- Dữ liệu mẫu: thực đơn Hàn Quốc. Chạy sau FoodApp.sql (cần user 1).
-- CẢNH BÁO: danh mục 1-5, quán 1-3 và món 1-30 đã có sẽ bị ghi đè. Không chạy trên database có dữ liệu thật
-- ở các id này. Số lượng đã bán của món có sẵn được giữ nguyên.
SET client_encoding = 'UTF8';
BEGIN;

-- 1 User + 2 Owner phụ (quán 2, 3)
INSERT INTO public.users (user_id, phone_number, password_hash, full_name, role) OVERRIDING SYSTEM VALUE
VALUES
    (2, '0900000002', 'DEMO_HASH_NOT_FOR_LOGIN', 'Khách hàng mẫu', 'User'),
    (3, '0900000003', 'DEMO_HASH_NOT_FOR_LOGIN', 'Chủ quán Busan', 'Owner'),
    (4, '0900000004', 'DEMO_HASH_NOT_FOR_LOGIN', 'Chủ quán Myeongdong', 'Owner')
ON CONFLICT DO NOTHING;

INSERT INTO public.food_categories (category_id, name) OVERRIDING SYSTEM VALUE
VALUES
    (1, 'Món chính'),
    (2, 'Đồ uống'),
    (3, 'Mì & canh'),
    (4, 'Ăn vặt'),
    (5, 'Tráng miệng')
ON CONFLICT (category_id) DO UPDATE SET name = EXCLUDED.name;

INSERT INTO public.restaurants (restaurant_id, owner_user_id, name, address, latitude, longitude) OVERRIDING SYSTEM VALUE
VALUES
    (1, 1, 'Kryptchi Seoul', 'Khu phố 6, Linh Trung, Thủ Đức', 10.8700000, 106.8030000),
    (2, 3, 'Bếp Busan', 'Đường Hàn Thuyên, Thủ Đức', 10.8760000, 106.7990000),
    (3, 4, 'Myeongdong Street Food', 'Làng Đại học, Dĩ An', 10.8800000, 106.8060000)
ON CONFLICT (restaurant_id) DO UPDATE
SET name = EXCLUDED.name, address = EXCLUDED.address, latitude = EXCLUDED.latitude, longitude = EXCLUDED.longitude;

-- Ảnh lấy từ Wikimedia Commons; tác giả và giấy phép ở docs/IMAGE_CREDITS.md.
INSERT INTO public.food_items
    (food_item_id, restaurant_id, category_id, name, description, price, sold_amount, available, image_url, created_at)
    OVERRIDING SYSTEM VALUE
VALUES
    (1, 1, 1, 'Bibimbap bò', 'Cơm trộn rau củ, bò xào, trứng và tương ớt gochujang', 65000, 0, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/f/f5/Korean.food-Bibimbap-02.jpg/500px-Korean.food-Bibimbap-02.jpg', now()),
    (2, 1, 2, 'Trà lúa mạch', 'Boricha ướp lạnh, ly lớn', 15000, 0, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/0/09/Boricha_%28barley_tea%29.jpg/500px-Boricha_%28barley_tea%29.jpg', now()),
    (3, 1, 1, 'Bulgogi bò', 'Bò ướp xì dầu và lê, xào hành tây, kèm cơm', 79000, 120, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/7/76/Bulgogi_3.jpg/500px-Bulgogi_3.jpg', now()),
    (4, 1, 1, 'Dak galbi', 'Gà xào cay với bắp cải, khoai lang và bánh gạo', 75000, 95, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/2/29/Chuncheon_sizzling_chicken_%28Dakgalbi%29.jpg/500px-Chuncheon_sizzling_chicken_%28Dakgalbi%29.jpg', now()),
    (5, 1, 1, 'Samgyeopsal', 'Ba chỉ heo nướng, kèm rau cuốn và tương ssamjang', 99000, 60, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d9/Samgyeopsal-gui_1.jpg/500px-Samgyeopsal-gui_1.jpg', now()),
    (6, 1, 1, 'Cơm chiên kimchi', 'Kimchi bokkeumbap, trứng ốp la và rong biển', 55000, 80, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/0/0d/Korean_cuisine-Kimchi_bokkeumbap-01.jpg/500px-Korean_cuisine-Kimchi_bokkeumbap-01.jpg', now()),
    (7, 1, 4, 'Mandu chiên', 'Há cảo Hàn nhân thịt và hẹ, 6 cái', 45000, 70, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/5/55/Korean_Chinese_gun-mandu.jpg/500px-Korean_Chinese_gun-mandu.jpg', now()),
    (8, 1, 2, 'Nước ngọt', 'Lon 330ml', 15000, 150, true,
     'https://upload.wikimedia.org/wikipedia/commons/c/cf/Tumbler_of_cola_with_ice.jpg', now()),
    (9, 1, 2, 'Nước gạo Sikhye', 'Nước gạo lên men ngọt dịu, lon 238ml', 25000, 200, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/6/6d/Korean.dessert-Sikhye-01.jpg/500px-Korean.dessert-Sikhye-01.jpg', now()),
    (10, 1, 5, 'Bingsu đậu đỏ', 'Đá bào sữa, đậu đỏ và bánh gạo', 59000, 40, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/7/75/Patbingsu.jpg/500px-Patbingsu.jpg', now()),
    (11, 2, 3, 'Canh kimchi', 'Kimchi jjigae với thịt heo và đậu hũ, kèm cơm', 65000, 180, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/4/4c/Korean_stew-Kimchi_jjigae-01.jpg/500px-Korean_stew-Kimchi_jjigae-01.jpg', now()),
    (12, 2, 3, 'Canh đậu hũ non', 'Sundubu jjigae hải sản cay, kèm cơm', 69000, 130, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/3/33/Korean_stew-Sundubu_jjigae-05.jpg/500px-Korean_stew-Sundubu_jjigae-05.jpg', now()),
    (13, 2, 3, 'Mì tương đen', 'Jajangmyeon sốt tương đen, thịt heo và hành tây', 59000, 110, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/4/49/Jajangmyeon_by_KFoodaddict.jpg/500px-Jajangmyeon_by_KFoodaddict.jpg', now()),
    (14, 2, 3, 'Canh gà hầm sâm', 'Samgyetang: gà non, nhân sâm, gạo nếp và táo đỏ', 119000, 75, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/e/e8/Samgye-tang_2.jpg/500px-Samgye-tang_2.jpg', now()),
    (15, 2, 3, 'Mì lạnh', 'Naengmyeon nước dùng bò lạnh, dưa leo và trứng', 65000, 65, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/b/be/Mul-naengmyeon_1.jpg/500px-Mul-naengmyeon_1.jpg', now()),
    (16, 2, 3, 'Mì hải sản cay', 'Jjamppong với mực, tôm và nghêu', 69000, 50, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/d/d3/Samseon_jjamppong.jpg/500px-Samseon_jjamppong.jpg', now()),
    (17, 2, 4, 'Dồi Hàn Quốc', 'Sundae nhân miến, kèm muối tiêu', 49000, 45, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/c/c1/Korean_food-Sundae-01.jpg/500px-Korean_food-Sundae-01.jpg', now()),
    (18, 2, 4, 'Bánh xèo hải sản', 'Haemul pajeon với hành lá, mực và tôm', 69000, 35, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/3/39/Haemul-pajeon_3.jpg/500px-Haemul-pajeon_3.jpg', now()),
    (19, 2, 2, 'Trà thanh yên', 'Yuja-cha mật ong, nóng hoặc đá', 29000, 90, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/1/11/Korean_yuja_tea.jpg/500px-Korean_yuja_tea.jpg', now()),
    (20, 2, 2, 'Trà gừng quế', 'Sujeonggwa ướp lạnh', 25000, 30, false,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/7/74/Sujeonggwa.jpg/500px-Sujeonggwa.jpg', now()),
    (21, 3, 4, 'Tokbokki', 'Bánh gạo cay, chả cá và trứng', 45000, 250, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/5/56/Korean.snacks-Tteokbokki-08.jpg/500px-Korean.snacks-Tteokbokki-08.jpg', now()),
    (22, 3, 4, 'Tokbokki phô mai', 'Bánh gạo cay phủ phô mai mozzarella', 59000, 140, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/8/81/Korean.snacks-Cheese_tteokbokki.jpg/500px-Korean.snacks-Cheese_tteokbokki.jpg', now()),
    (23, 3, 4, 'Gà rán sốt cay ngọt', 'Yangnyeom chicken, 6 miếng', 89000, 160, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/b/b3/Yangnyeom-chikin_bhcChicken_1.jpg/500px-Yangnyeom-chikin_bhcChicken_1.jpg', now()),
    (24, 3, 4, 'Kimbap truyền thống', 'Cơm cuộn rong biển, trứng, xúc xích và củ cải vàng', 39000, 190, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/8/88/Gimbap_8.jpg/500px-Gimbap_8.jpg', now()),
    (25, 3, 4, 'Kimbap cá ngừ', 'Cơm cuộn cá ngừ sốt mayonnaise', 45000, 55, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/3/32/Chamchigimbap_at_Hana_Restaurant%2C_Milan%2C_2023.jpg/500px-Chamchigimbap_at_Hana_Restaurant%2C_Milan%2C_2023.jpg', now()),
    (26, 3, 2, 'Cà phê Dalgona', 'Cà phê bọt với sữa tươi, ly vừa', 35000, 60, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/5/53/Dalgona_coffee.jpg/500px-Dalgona_coffee.jpg', now()),
    (27, 3, 4, 'Corn dog khoai tây', 'Xúc xích và phô mai bọc khoai tây chiên giòn', 35000, 85, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ac/Korean_potato_corn_dog.jpg/500px-Korean_potato_corn_dog.jpg', now()),
    (28, 3, 4, 'Chả cá xiên', 'Eomuk trong nước dùng nóng, 3 xiên', 30000, 120, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/f/f8/Eomuk-kkochi.jpg/500px-Eomuk-kkochi.jpg', now()),
    (29, 3, 5, 'Bánh cá nhân đậu đỏ', 'Bungeoppang, 2 cái', 29000, 70, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/a/ad/Boong_o_bbang.jpg/500px-Boong_o_bbang.jpg', now()),
    (30, 3, 5, 'Bánh rán Hotteok', 'Nhân đường nâu, quế và hạt', 25000, 25, true,
     'https://thumb.wikimedia.org/wikipedia/commons/thumb/9/97/Hotteok.jpg/500px-Hotteok.jpg', now())
ON CONFLICT (food_item_id) DO UPDATE
SET restaurant_id = EXCLUDED.restaurant_id, category_id = EXCLUDED.category_id, name = EXCLUDED.name,
    description = EXCLUDED.description, price = EXCLUDED.price, available = EXCLUDED.available, image_url = EXCLUDED.image_url;

-- Cập nhật bộ đếm id để lần thêm sau không bị trùng
SELECT setval('public.users_user_id_seq', (SELECT max(user_id) FROM public.users));
SELECT setval('public.food_categories_category_id_seq', (SELECT max(category_id) FROM public.food_categories));
SELECT setval('public.restaurants_restaurant_id_seq', (SELECT max(restaurant_id) FROM public.restaurants));
SELECT setval('public.food_items_food_item_id_seq', (SELECT max(food_item_id) FROM public.food_items));

COMMIT;
