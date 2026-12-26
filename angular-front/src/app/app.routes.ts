import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { SessionService } from './services/session.service';
import { HomeComponent } from './home/home.component';
import { CreditComponent } from './credit/credit.component';
import { AccountsComponent } from './accounts/accounts.component';
import { ClientsComponent } from './clients/clients.component';

const authenticated: CanActivateFn = (_route, state) => {
  const session = inject(SessionService);
  if (session.authenticated) return true;
  void session.login(location.origin + state.url);
  return false;
};

const advisor: CanActivateFn = (_route, state) => {
  const session = inject(SessionService);
  if (!session.authenticated) {
    void session.login(location.origin + state.url);
    return false;
  }
  return session.advisor || inject(Router).parseUrl('/credits');
};

export const routes: Routes = [
  { path: '', component: HomeComponent },
  { path: 'credits', component: CreditComponent, canActivate: [authenticated] },
  { path: 'accounts', component: AccountsComponent, canActivate: [authenticated, advisor] },
  { path: 'clients', component: ClientsComponent, canActivate: [authenticated, advisor] },
  {
    path: 'bot',
    loadComponent: () => import('./bot-ui/bot-ui.component').then((m) => m.BotUiComponent),
    canActivate: [authenticated],
  },
  { path: '**', redirectTo: '' },
];
