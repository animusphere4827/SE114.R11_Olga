import { Controller, Get } from '@nestjs/common';
import { ApiTags } from '@nestjs/swagger';
import { Public } from '../auth/public.decorator';
import { CategoriesService } from './categories.service';
import { ApiDoc } from '../common/api-docs';

@ApiTags('categories')
@Controller('categories')
export class CategoriesController {
    constructor(private readonly categories: CategoriesService) { }

    // Danh mục là dữ liệu chung, app cần cả lúc chưa đăng nhập (lọc món) nên để Public
    @ApiDoc('Danh sách loại món', { res: [{ categoryId: 1, name: 'Com' }] })
    @Public()
    @Get()
    list() {
        return this.categories.list();
    }
}