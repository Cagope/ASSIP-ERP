import { provideHttpClient, withInterceptors, withXhr } from '@angular/common/http';
import { authInterceptor } from './core/auth/auth.interceptor';

export const appConfig = {
  providers: [
    provideHttpClient(withXhr(), withInterceptors([authInterceptor])),
  ],
};
