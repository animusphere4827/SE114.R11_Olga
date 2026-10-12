import { Test } from '@nestjs/testing';
import { HealthController } from '../src/health/health.controller';

describe('HealthController', () => {
  it('trả về status ok', async () => {
    const moduleRef = await Test.createTestingModule({
      controllers: [HealthController],
    }).compile();

    const res = moduleRef.get(HealthController).check();
    expect(res.status).toBe('ok');
    expect(() => new Date(res.time).toISOString()).not.toThrow();
  });
});
