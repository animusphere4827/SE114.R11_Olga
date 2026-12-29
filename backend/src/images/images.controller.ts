import { Controller, Post, UploadedFile, UseInterceptors } from '@nestjs/common';
import { FileInterceptor } from '@nestjs/platform-express';
import { ApiBearerAuth, ApiBody, ApiConsumes, ApiTags } from '@nestjs/swagger';
import type { User } from '../generated/prisma/client';
import { CurrentDbUser } from '../auth/current-db-user.decorator';
import { Roles } from '../auth/roles.guard';
import { MAX_IMAGE_BYTES, StorageService } from '../storage/storage.service';
import { ApiDoc } from '../common/api-docs';

const FILE_BODY = { schema: { type: 'object', properties: { file: { type: 'string', format: 'binary' } } } };

@ApiTags('images')
@ApiBearerAuth()
@Controller('images')
export class ImagesController {
    constructor(private readonly storage: StorageService) { }

    // Ảnh phòng trọ: chủ trọ upload, gửi url vào imageUrls của POST/PUT rooms
    @ApiDoc('Chủ trọ upload ảnh phòng, trả url để gửi vào imageUrls', { res: { url: 'https://.../room-images/owner-1/abc.jpg' } })
    @Roles('Owner')
    @Post('custom/room')
    @UseInterceptors(FileInterceptor('file', { limits: { fileSize: MAX_IMAGE_BYTES } }))
    @ApiConsumes('multipart/form-data')
    @ApiBody(FILE_BODY)
    async uploadRoom(@CurrentDbUser() user: User, @UploadedFile() file?: Express.Multer.File) {
        const url = await this.storage.uploadImage('room-images', `owner-${user.user_id}`, file);
        return { url };
    }
}
