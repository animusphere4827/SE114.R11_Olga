import { Body, Controller, Delete, Get, Param, ParseIntPipe, Post, Put, Query } from '@nestjs/common';
import { ApiBearerAuth, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { Roles } from '../auth/roles.guard';
import { ApiDoc } from '../common/api-docs';
import { parseBody } from '../fooditems/food-item.dto';
import { FlagSchema, HouseSchema, RoomSchema, RoomUpdateSchema } from './roomcy.dto';
import { RoomsService } from './rooms.service';

const HOUSE = { name: 'Nhà trọ Hoa Sen', addressDetail: '12/3', street: 'Hàn Thuyên', ward: 'Linh Trung', district: 'Thủ Đức', latitude: 10.87, longitude: 106.8, contactPhone: '0900000001' };
const ROOM = { houseId: 1, roomTypeId: 2, title: 'Phòng có gác 20m2 gần ĐHQG', description: '', price: 2500000, area: 20, electricityPrice: 3500, waterPrice: 100000, maxPeople: 2, amenities: ['Máy lạnh', 'WC riêng'], imageUrls: [] };

@ApiTags('roomcy: phòng')
@ApiBearerAuth()
@Controller()
export class RoomsController {
  constructor(private readonly rooms: RoomsService) { }

  @ApiDoc('Danh sách loại phòng')
  @Get('room-types')
  roomTypes() {
    return this.rooms.roomTypes();
  }

  @ApiDoc('UC04/UC05: tìm phòng còn trống', {
    query: [
      { name: 'q' }, { name: 'minPrice', type: 'number' }, { name: 'maxPrice', type: 'number' },
      { name: 'minArea', type: 'number' }, { name: 'maxArea', type: 'number' }, { name: 'roomTypeId', type: 'number' },
      { name: 'district' }, { name: 'ward' }, { name: 'lat', type: 'number' }, { name: 'lng', type: 'number' },
      { name: 'radiusKm', type: 'number' }, { name: 'sort', desc: 'new | price | distance' },
      { name: 'pageNumber', type: 'number' }, { name: 'pageSize', type: 'number' },
    ],
  })
  @Get('rooms')
  search(@Query() q: Record<string, string>) {
    return this.rooms.search(q);
  }

  @ApiDoc('Chủ trọ: phòng của tôi', { query: [{ name: 'houseId', type: 'number' }] })
  @Roles('Owner')
  @Get('my/rooms')
  myRooms(@CurrentDbUser() user: User, @Query('houseId') houseId?: string) {
    return this.rooms.myRooms(user, houseId ? Number(houseId) || undefined : undefined);
  }

  @ApiDoc('UC06: chi tiết phòng, kèm uy tín chủ trọ và khung giờ còn trống')
  @Get('rooms/:id')
  detail(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.rooms.detail(user, id);
  }

  @ApiDoc('Đánh giá của phòng')
  @Get('rooms/:id/ratings')
  ratings(@Param('id', ParseIntPipe) id: number) {
    return this.rooms.ratings(id);
  }

  @ApiDoc('UC07: uy tín chủ trọ')
  @Get('landlords/:id')
  landlord(@Param('id', ParseIntPipe) id: number) {
    return this.rooms.reputation(id);
  }

  @ApiDoc('UC14: chủ trọ đăng phòng', { body: ROOM })
  @Roles('Owner')
  @Post('rooms')
  createRoom(@CurrentDbUser() user: User, @Body() body: unknown) {
    return this.rooms.createRoom(user, parseBody(RoomSchema, body));
  }

  @ApiDoc('UC14: chủ trọ sửa phòng (gửi imageUrls là thay toàn bộ ảnh)', { body: ROOM })
  @Roles('Owner')
  @Put('rooms/:id')
  updateRoom(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.rooms.updateRoom(user, id, parseBody(RoomUpdateSchema, body));
  }

  @ApiDoc('UC15: hạ tin (false) hoặc hiện lại (true)', { body: { value: false } })
  @Roles('Owner')
  @Post('rooms/:id/listed')
  setListed(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.rooms.setListed(user, id, parseBody(FlagSchema, body).value);
  }

  @ApiDoc('UC15: đánh dấu đã cho thuê (true) hoặc trống lại (false)', { body: { value: true } })
  @Roles('Owner')
  @Post('rooms/:id/rented')
  setRented(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.rooms.setRented(user, id, parseBody(FlagSchema, body).value);
  }

  @ApiDoc('UC15: xóa hẳn phòng chưa có lịch hẹn nào (đã có lịch hẹn → 409, dùng hạ tin)')
  @Roles('Owner')
  @Delete('rooms/:id')
  deleteRoom(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number) {
    return this.rooms.deleteRoom(user, id);
  }

  @ApiDoc('UC13: nhà trọ của tôi')
  @Roles('Owner')
  @Get('my/houses')
  myHouses(@CurrentDbUser() user: User) {
    return this.rooms.myHouses(user);
  }

  @ApiDoc('UC13: thêm nhà trọ', { body: HOUSE })
  @Roles('Owner')
  @Post('houses')
  createHouse(@CurrentDbUser() user: User, @Body() body: unknown) {
    return this.rooms.createHouse(user, parseBody(HouseSchema, body));
  }

  @ApiDoc('UC13: sửa nhà trọ', { body: HOUSE })
  @Roles('Owner')
  @Put('houses/:id')
  updateHouse(@CurrentDbUser() user: User, @Param('id', ParseIntPipe) id: number, @Body() body: unknown) {
    return this.rooms.updateHouse(user, id, parseBody(HouseSchema, body));
  }

  @ApiDoc('UC08: phòng đã lưu')
  @Get('favorites')
  favorites(@CurrentDbUser() user: User) {
    return this.rooms.favorites(user);
  }

  @ApiDoc('UC08: lưu phòng')
  @Put('favorites/:roomId')
  addFavorite(@CurrentDbUser() user: User, @Param('roomId', ParseIntPipe) roomId: number) {
    return this.rooms.setFavorite(user, roomId, true);
  }

  @ApiDoc('UC08: bỏ lưu phòng')
  @Delete('favorites/:roomId')
  removeFavorite(@CurrentDbUser() user: User, @Param('roomId', ParseIntPipe) roomId: number) {
    return this.rooms.setFavorite(user, roomId, false);
  }
}
