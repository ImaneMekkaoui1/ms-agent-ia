import {SessionService, authorize} from './services/session.service';
import { inject, provideAppInitializer, ApplicationConfig, provideZoneChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import {provideHttpClient, withInterceptors} from '@angular/common/http';
import { provideMarkdown } from 'ngx-markdown';
import {loadingInterceptorInterceptor} from './interceptors/loading-interceptor.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideAppInitializer(() => inject(SessionService).init()),
    provideRouter(routes),
    provideHttpClient(withInterceptors([authorize, loadingInterceptorInterceptor])),
    provideMarkdown()
  ]
};
