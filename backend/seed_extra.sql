-- 1 User + 2 Owner phu (nha hang 2, 3)
INSERT INTO public.users OVERRIDING SYSTEM VALUE
VALUES (
        2,
        '0900000002',
        'DEMO_HASH_NOT_FOR_LOGIN',
        'Khach hang mau',
        'User',
        NULL,
        now(),
        NULL
    ),
    (
        3,
        '0900000003',
        'DEMO_HASH_NOT_FOR_LOGIN',
        'Chu quan Bun Bo',
        'Owner',
        NULL,
        now(),
        NULL
    ),
    (
        4,
        '0900000004',
        'DEMO_HASH_NOT_FOR_LOGIN',
        'Chu quan Tra Sua',
        'Owner',
        NULL,
        now(),
        NULL
    );
-- Them danh muc
INSERT INTO public.food_categories OVERRIDING SYSTEM VALUE
VALUES (3, 'Bun / Pho'),
    (4, 'An vat'),
    (5, 'Trang mieng');
-- Them 2 nha hang gan UIT
INSERT INTO public.restaurants OVERRIDING SYSTEM VALUE
VALUES (
        2,
        3,
        'Bun Bo Co Ba',
        NULL,
        'Duong Han Thuyen, Thu Duc',
        10.8760000,
        106.7990000,
        now()
    ),
    (
        3,
        4,
        'Tra Sua Nho',
        NULL,
        'Lang Dai hoc, Di An',
        10.8800000,
        106.8060000,
        now()
    );
-- 28 mon them (tong 30): (id, restaurant, category, ten, mo ta, gia, da_ban, con_hang, anh, ngay_tao)
INSERT INTO public.food_items OVERRIDING SYSTEM VALUE
VALUES (
        3,
        1,
        1,
        'Com suon nuong',
        'Suon nuong mat ong',
        45000,
        120,
        true,
        NULL,
        now()
    ),
    (
        4,
        1,
        1,
        'Com ga xoi mo',
        'Ga gion, com chien',
        42000,
        95,
        true,
        NULL,
        now()
    ),
    (
        5,
        1,
        1,
        'Com bo luc lac',
        'Bo xao luc lac',
        55000,
        60,
        true,
        NULL,
        now()
    ),
    (
        6,
        1,
        1,
        'Com chien duong chau',
        'Com chien trung',
        40000,
        80,
        true,
        NULL,
        now()
    ),
    (
        7,
        1,
        4,
        'Cha gio',
        '5 cuon',
        25000,
        70,
        true,
        NULL,
        now()
    ),
    (
        8,
        1,
        2,
        'Nuoc ngot',
        'Lon 330ml',
        12000,
        150,
        true,
        NULL,
        now()
    ),
    (
        9,
        1,
        2,
        'Tra da',
        'Ly lon',
        5000,
        200,
        true,
        NULL,
        now()
    ),
    (
        10,
        1,
        5,
        'Che thai',
        'Ly vua',
        20000,
        40,
        true,
        NULL,
        now()
    ),
    (
        11,
        2,
        3,
        'Bun bo Hue dac biet',
        'Gio, cha, bo',
        55000,
        180,
        true,
        NULL,
        now()
    ),
    (
        12,
        2,
        3,
        'Bun bo thuong',
        'Bo tai',
        45000,
        130,
        true,
        NULL,
        now()
    ),
    (
        13,
        2,
        3,
        'Pho bo tai',
        'Nuoc dung ham xuong',
        50000,
        110,
        true,
        NULL,
        now()
    ),
    (14, 2, 3, 'Pho ga', 'Ga ta', 45000, 75, true, NULL, now()),
    (
        15,
        2,
        3,
        'Bun rieu cua',
        'Cua dong',
        40000,
        65,
        true,
        NULL,
        now()
    ),
    (
        16,
        2,
        3,
        'Hu tieu Nam Vang',
        'Tom, thit, gan',
        50000,
        50,
        true,
        NULL,
        now()
    ),
    (
        17,
        2,
        4,
        'Banh bot loc',
        '10 cai',
        30000,
        45,
        true,
        NULL,
        now()
    ),
    (
        18,
        2,
        4,
        'Nem nuong',
        'Kem rau song',
        35000,
        35,
        true,
        NULL,
        now()
    ),
    (
        19,
        2,
        2,
        'Tra tac',
        'Ly lon',
        15000,
        90,
        true,
        NULL,
        now()
    ),
    (
        20,
        2,
        2,
        'Nuoc sam',
        'Ly lon',
        15000,
        30,
        false,
        NULL,
        now()
    ),
    (
        21,
        3,
        2,
        'Tra sua tran chau',
        'Size M',
        30000,
        250,
        true,
        NULL,
        now()
    ),
    (
        22,
        3,
        2,
        'Tra sua matcha',
        'Size M',
        35000,
        140,
        true,
        NULL,
        now()
    ),
    (
        23,
        3,
        2,
        'Tra dao cam sa',
        'Size L',
        35000,
        160,
        true,
        NULL,
        now()
    ),
    (
        24,
        3,
        2,
        'Ca phe sua da',
        'Ly vua',
        25000,
        190,
        true,
        NULL,
        now()
    ),
    (
        25,
        3,
        2,
        'Sinh to bo',
        'Ly lon',
        35000,
        55,
        true,
        NULL,
        now()
    ),
    (
        26,
        3,
        2,
        'Nuoc ep cam',
        'Cam tuoi',
        30000,
        60,
        true,
        NULL,
        now()
    ),
    (
        27,
        3,
        4,
        'Khoai tay chien',
        'Phan vua',
        25000,
        85,
        true,
        NULL,
        now()
    ),
    (
        28,
        3,
        4,
        'Banh trang tron',
        'Phan vua',
        20000,
        120,
        true,
        NULL,
        now()
    ),
    (
        29,
        3,
        5,
        'Banh flan',
        '2 cai',
        15000,
        70,
        true,
        NULL,
        now()
    ),
    (
        30,
        3,
        5,
        'Rau cau dua',
        'Ly vua',
        15000,
        25,
        true,
        NULL,
        now()
    );
-- Cap nhat bo dem id de lan them sau khong bi trung
SELECT setval('public.users_user_id_seq', 4, true);
SELECT setval(
        'public.food_categories_category_id_seq',
        5,
        true
    );
SELECT setval('public.restaurants_restaurant_id_seq', 3, true);
SELECT setval('public.food_items_food_item_id_seq', 30, true);