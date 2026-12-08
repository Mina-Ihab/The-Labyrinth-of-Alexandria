import { HttpErrorResponse, HttpRequest } from '@angular/common/http';
import { firstValueFrom, throwError } from 'rxjs';

import { ApiError, errorInterceptor } from './error-interceptor';

describe('errorInterceptor', () => {
  const request = new HttpRequest('GET', '/api/games');

  it('exposes the API error message and status', async () => {
    const response = new HttpErrorResponse({
      status: 400,
      error: { status: 400, error: 'BAD_REQUEST', message: 'Invalid move' },
    });
    const result = firstValueFrom(
      errorInterceptor(request, () => throwError(() => response)),
    );

    await expect(result).rejects.toMatchObject({
      name: 'ApiError',
      status: 400,
      message: 'Invalid move',
    });
  });

  it('reports a server connection failure with status 0', async () => {
    const response = new HttpErrorResponse({ status: 0 });
    const result = firstValueFrom(
      errorInterceptor(request, () => throwError(() => response)),
    );

    await expect(result).rejects.toMatchObject({
      name: 'ApiError',
      status: 0,
      message: 'Cannot reach the server',
    });
  });
});
