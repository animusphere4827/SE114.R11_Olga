-- RoomCy: nhà trọ, phòng, khung giờ xem, lịch hẹn, yêu thích, đánh giá phòng (chỉ thêm bảng, không đụng dữ liệu cũ)
-- CreateTable
CREATE TABLE "room_types" (
    "room_type_id" BIGSERIAL NOT NULL,
    "name" VARCHAR(50) NOT NULL,

    CONSTRAINT "room_types_pkey" PRIMARY KEY ("room_type_id")
);

-- CreateTable
CREATE TABLE "houses" (
    "house_id" BIGSERIAL NOT NULL,
    "owner_id" BIGINT NOT NULL,
    "name" VARCHAR(100) NOT NULL,
    "address_detail" VARCHAR(200) NOT NULL,
    "street" VARCHAR(100) NOT NULL,
    "ward" VARCHAR(100) NOT NULL,
    "district" VARCHAR(100) NOT NULL,
    "latitude" DOUBLE PRECISION NOT NULL,
    "longitude" DOUBLE PRECISION NOT NULL,
    "contact_phone" VARCHAR(20) NOT NULL,
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "houses_pkey" PRIMARY KEY ("house_id")
);

-- CreateTable
CREATE TABLE "rooms" (
    "room_id" BIGSERIAL NOT NULL,
    "house_id" BIGINT NOT NULL,
    "room_type_id" BIGINT NOT NULL,
    "title" VARCHAR(150) NOT NULL,
    "description" TEXT NOT NULL DEFAULT '',
    "price" INTEGER NOT NULL,
    "area" DOUBLE PRECISION NOT NULL,
    "electricity_price" INTEGER NOT NULL DEFAULT 0,
    "water_price" INTEGER NOT NULL DEFAULT 0,
    "max_people" INTEGER NOT NULL DEFAULT 1,
    "amenities" TEXT NOT NULL DEFAULT '',
    "is_listed" BOOLEAN NOT NULL DEFAULT true,
    "is_rented" BOOLEAN NOT NULL DEFAULT false,
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    "updated_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "rooms_pkey" PRIMARY KEY ("room_id")
);

-- CreateTable
CREATE TABLE "room_images" (
    "image_id" BIGSERIAL NOT NULL,
    "room_id" BIGINT NOT NULL,
    "url" TEXT NOT NULL,
    "position" INTEGER NOT NULL DEFAULT 0,

    CONSTRAINT "room_images_pkey" PRIMARY KEY ("image_id")
);

-- CreateTable
CREATE TABLE "viewing_slots" (
    "slot_id" BIGSERIAL NOT NULL,
    "room_id" BIGINT NOT NULL,
    "start_time" TIMESTAMPTZ(6) NOT NULL,
    "end_time" TIMESTAMPTZ(6) NOT NULL,

    CONSTRAINT "viewing_slots_pkey" PRIMARY KEY ("slot_id")
);

-- CreateTable
CREATE TABLE "appointments" (
    "appointment_id" BIGSERIAL NOT NULL,
    "user_id" BIGINT NOT NULL,
    "room_id" BIGINT NOT NULL,
    "slot_id" BIGINT NOT NULL,
    "note" TEXT NOT NULL DEFAULT '',
    "party_size" INTEGER NOT NULL DEFAULT 1,
    "status" VARCHAR(20) NOT NULL,
    "cancel_reason" TEXT,
    "meet_code" CHAR(4) NOT NULL,
    "reminded" BOOLEAN NOT NULL DEFAULT false,
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "appointments_pkey" PRIMARY KEY ("appointment_id")
);

-- CreateTable
CREATE TABLE "appointment_status_history" (
    "history_id" BIGSERIAL NOT NULL,
    "appointment_id" BIGINT NOT NULL,
    "old_status" VARCHAR(20),
    "new_status" VARCHAR(20) NOT NULL,
    "changed_by" BIGINT,
    "reason" TEXT,
    "changed_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "appointment_status_history_pkey" PRIMARY KEY ("history_id")
);

-- CreateTable
CREATE TABLE "favorites" (
    "user_id" BIGINT NOT NULL,
    "room_id" BIGINT NOT NULL,
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "favorites_pkey" PRIMARY KEY ("user_id","room_id")
);

-- CreateTable
CREATE TABLE "room_ratings" (
    "rating_id" BIGSERIAL NOT NULL,
    "appointment_id" BIGINT NOT NULL,
    "room_id" BIGINT NOT NULL,
    "user_id" BIGINT NOT NULL,
    "stars" SMALLINT NOT NULL,
    "comment" TEXT NOT NULL DEFAULT '',
    "created_at" TIMESTAMPTZ(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT "room_ratings_pkey" PRIMARY KEY ("rating_id")
);

-- CreateIndex
CREATE UNIQUE INDEX "room_types_name_key" ON "room_types"("name");

-- CreateIndex
CREATE INDEX "houses_owner_id_idx" ON "houses"("owner_id");

-- CreateIndex
CREATE INDEX "houses_district_idx" ON "houses"("district");

-- CreateIndex
CREATE INDEX "rooms_house_id_idx" ON "rooms"("house_id");

-- CreateIndex
CREATE INDEX "rooms_is_listed_is_rented_price_idx" ON "rooms"("is_listed", "is_rented", "price");

-- CreateIndex
CREATE INDEX "room_images_room_id_position_idx" ON "room_images"("room_id", "position");

-- CreateIndex
CREATE UNIQUE INDEX "viewing_slots_room_id_start_time_key" ON "viewing_slots"("room_id", "start_time");

-- CreateIndex
CREATE INDEX "appointments_user_id_status_idx" ON "appointments"("user_id", "status");

-- CreateIndex
CREATE INDEX "appointments_room_id_status_idx" ON "appointments"("room_id", "status");

-- CreateIndex
CREATE INDEX "appointment_status_history_appointment_id_changed_at_idx" ON "appointment_status_history"("appointment_id", "changed_at");

-- CreateIndex
CREATE UNIQUE INDEX "room_ratings_appointment_id_key" ON "room_ratings"("appointment_id");

-- CreateIndex
CREATE INDEX "room_ratings_room_id_idx" ON "room_ratings"("room_id");

-- AddForeignKey
ALTER TABLE "houses" ADD CONSTRAINT "houses_owner_id_fkey" FOREIGN KEY ("owner_id") REFERENCES "users"("user_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "rooms" ADD CONSTRAINT "rooms_house_id_fkey" FOREIGN KEY ("house_id") REFERENCES "houses"("house_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "rooms" ADD CONSTRAINT "rooms_room_type_id_fkey" FOREIGN KEY ("room_type_id") REFERENCES "room_types"("room_type_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "room_images" ADD CONSTRAINT "room_images_room_id_fkey" FOREIGN KEY ("room_id") REFERENCES "rooms"("room_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "viewing_slots" ADD CONSTRAINT "viewing_slots_room_id_fkey" FOREIGN KEY ("room_id") REFERENCES "rooms"("room_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "appointments" ADD CONSTRAINT "appointments_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("user_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "appointments" ADD CONSTRAINT "appointments_room_id_fkey" FOREIGN KEY ("room_id") REFERENCES "rooms"("room_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "appointments" ADD CONSTRAINT "appointments_slot_id_fkey" FOREIGN KEY ("slot_id") REFERENCES "viewing_slots"("slot_id") ON DELETE RESTRICT ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "appointment_status_history" ADD CONSTRAINT "appointment_status_history_appointment_id_fkey" FOREIGN KEY ("appointment_id") REFERENCES "appointments"("appointment_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "appointment_status_history" ADD CONSTRAINT "appointment_status_history_changed_by_fkey" FOREIGN KEY ("changed_by") REFERENCES "users"("user_id") ON DELETE SET NULL ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "favorites" ADD CONSTRAINT "favorites_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("user_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "favorites" ADD CONSTRAINT "favorites_room_id_fkey" FOREIGN KEY ("room_id") REFERENCES "rooms"("room_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "room_ratings" ADD CONSTRAINT "room_ratings_appointment_id_fkey" FOREIGN KEY ("appointment_id") REFERENCES "appointments"("appointment_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "room_ratings" ADD CONSTRAINT "room_ratings_room_id_fkey" FOREIGN KEY ("room_id") REFERENCES "rooms"("room_id") ON DELETE CASCADE ON UPDATE CASCADE;

-- AddForeignKey
ALTER TABLE "room_ratings" ADD CONSTRAINT "room_ratings_user_id_fkey" FOREIGN KEY ("user_id") REFERENCES "users"("user_id") ON DELETE CASCADE ON UPDATE CASCADE;


-- Ràng buộc nghiệp vụ Prisma không tự sinh
ALTER TABLE "appointments" ADD CONSTRAINT "appointments_status_check"
  CHECK ("status" IN ('Pending','Confirmed','Completed','NoShow','Cancelled','Rejected','Expired'));
ALTER TABLE "appointments" ADD CONSTRAINT "appointments_party_size_check" CHECK ("party_size" BETWEEN 1 AND 10);
ALTER TABLE "appointments" ADD CONSTRAINT "appointments_meet_code_check" CHECK ("meet_code" ~ '^[0-9]{4}$');
ALTER TABLE "room_ratings" ADD CONSTRAINT "room_ratings_stars_check" CHECK ("stars" BETWEEN 1 AND 5);
ALTER TABLE "rooms" ADD CONSTRAINT "rooms_price_check" CHECK ("price" > 0 AND "area" > 0 AND "max_people" >= 1);
ALTER TABLE "viewing_slots" ADD CONSTRAINT "viewing_slots_time_check" CHECK ("end_time" > "start_time");

-- Mỗi khung giờ chỉ có một lịch hẹn đang hoạt động; khách không có hai lịch đang hoạt động cho cùng một phòng
CREATE UNIQUE INDEX "appointments_active_slot" ON "appointments" ("slot_id") WHERE "status" IN ('Pending','Confirmed');
CREATE UNIQUE INDEX "appointments_active_user_room" ON "appointments" ("user_id","room_id") WHERE "status" IN ('Pending','Confirmed');

INSERT INTO "room_types" ("name") VALUES ('Phòng đơn'), ('Phòng có gác'), ('Căn hộ mini'), ('Ở ghép')
ON CONFLICT DO NOTHING;
