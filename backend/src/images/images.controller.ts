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

    // Ảnh món: Owner upload, lấy url gửi vào cldnrUrl của POST/PUT fooditems
    @ApiDoc('Owner upload ảnh món, trả url để gửi vào cldnrUrl', { res: { url: 'https://.../food-images/owner-1/abc.jpg' } })
    @Roles('Owner')
    @Post('custom/food')
    @UseInterceptors(FileInterceptor('file', { limits: { fileSize: MAX_IMAGE_BYTES } }))
    @ApiConsumes('multipart/form-data')
    @ApiBody(FILE_BODY)
    async uploadFood(@CurrentDbUser() user: User, @UploadedFile() file?: Express.Multer.File) {
        const url = await this.storage.uploadImage('food-images', `owner-${user.user_id}`, file);
        return { url };
    }
}