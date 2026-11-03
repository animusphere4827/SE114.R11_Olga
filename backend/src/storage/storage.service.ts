import { BadRequestException, Injectable, InternalServerErrorException } from '@nestjs/common';
import { ConfigService } from '@nestjs/config';
import { createClient, SupabaseClient } from '@supabase/supabase-js';
import { randomUUID } from 'node:crypto';
import { Env } from '../config/env';

export const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
const EXT: Record<string, string> = { 'image/jpeg': 'jpg', 'image/png': 'png', 'image/webp': 'webp' };

@Injectable()
export class StorageService {
    private readonly supabase: SupabaseClient;

    constructor(config: ConfigService<Env, true>) {
        // Secret key chỉ nằm ở backend, có quyền ghi vào bucket
        this.supabase = createClient(
            config.get('SUPABASE_URL', { infer: true }),
            config.get('SUPABASE_SERVICE_ROLE_KEY', { infer: true }),
            { auth: { persistSession: false } },
        );
    }

    /** Upload ảnh vào bucket, trả về public URL. */
    async uploadImage(bucket: string, folder: string, file?: Express.Multer.File): Promise<string> {
        if (!file) throw new BadRequestException('Thiếu file ảnh (trường "file")');
        const ext = EXT[file.mimetype];
        if (!ext) throw new BadRequestException('Chỉ nhận ảnh JPEG, PNG hoặc WEBP');
        if (file.size > MAX_IMAGE_BYTES) throw new BadRequestException('Ảnh phải ≤ 5 MB');

        const path = `${folder}/${randomUUID()}.${ext}`;
        const { error } = await this.supabase.storage
            .from(bucket)
            .upload(path, file.buffer, { contentType: file.mimetype, upsert: false });
        if (error) throw new InternalServerErrorException(`Upload ảnh thất bại: ${error.message}`);

        return this.supabase.storage.from(bucket).getPublicUrl(path).data.publicUrl;
    }
}