import { inject, Injectable } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { catchError, from, switchMap, throwError } from 'rxjs';
import Keycloak from 'keycloak-js';

export const gateway = 'http://localhost:9999';

@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly oidc = new Keycloak({
    url: 'http://localhost:8080',
    realm: 'ebank',
    clientId: 'ebank-web',
  });

  async init() {
    await this.oidc.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
  }

  get advisor() {
    return this.oidc.hasRealmRole('CONSEILLER');
  }
  get client() {
    return this.oidc.hasRealmRole('CLIENT');
  }
  get username() {
    return this.oidc.tokenParsed?.['preferred_username'] || '';
  }

  async token() {
    await this.oidc.updateToken(30);
    if (!this.oidc.token) throw new Error('Session expirée');
    return this.oidc.token;
  }

  login() {
    return this.oidc.login();
  }
  logout() {
    return this.oidc.logout({ redirectUri: location.origin + '/' });
  }
}

export const authorize: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(gateway + '/')) return next(request);
  const session = inject(SessionService);
  return from(session.token()).pipe(
    catchError((error) => {
      void session.login();
      return throwError(() => error);
    }),
    switchMap((token) => next(request.clone({ setHeaders: { Authorization: 'Bearer ' + token } }))),
  );
};
