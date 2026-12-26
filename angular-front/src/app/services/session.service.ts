import { inject, Injectable } from '@angular/core';
import { HttpInterceptorFn } from '@angular/common/http';
import { catchError, from, switchMap, throwError } from 'rxjs';
import Keycloak from 'keycloak-js';

const local = location.origin === 'http://localhost:4200';
export const gateway = local ? 'http://localhost:9999' : location.origin + '/backend';
export const keycloakUrl = local ? 'http://localhost:8080' : location.origin + '/auth';

@Injectable({ providedIn: 'root' })
export class SessionService {
  private readonly oidc = new Keycloak({
    url: keycloakUrl,
    realm: 'ebank',
    clientId: 'ebank-web',
  });
  private initialized = false;

  async init() {
    try {
      await this.oidc.init({ pkceMethod: 'S256', checkLoginIframe: false });
      this.initialized = true;
    } catch (error) {
      console.warn('Initialisation Keycloak différée', error);
      this.initialized = false;
    }
  }

  get authenticated() {
    return !!this.oidc.authenticated;
  }
  get advisor() {
    return this.authenticated && this.oidc.hasRealmRole('CONSEILLER');
  }
  get client() {
    return this.authenticated && this.oidc.hasRealmRole('CLIENT');
  }
  get username() {
    return this.oidc.tokenParsed?.['preferred_username'] || '';
  }

  async token() {
    await this.oidc.updateToken(30);
    if (!this.oidc.token) throw new Error('Session expirée');
    return this.oidc.token;
  }

  async login(redirectUri = location.origin + '/credits') {
    if (!this.initialized) {
      await this.init();
    }
    return this.oidc.login({ redirectUri });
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
      void session.login(location.origin + location.pathname);
      return throwError(() => error);
    }),
    switchMap((token) => next(request.clone({ setHeaders: { Authorization: 'Bearer ' + token } }))),
  );
};
