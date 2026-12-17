import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';
import { SessionService } from './services/session.service';
import { CreditComponent } from './credit/credit.component';
import { AccountsComponent } from './accounts/accounts.component';
import { ClientsComponent } from './clients/clients.component';

const advisor: CanActivateFn = () => inject(SessionService).advisor || inject(Router).parseUrl('/');
export const routes: Routes = [
  {path: '', component: CreditComponent},
  {path: 'accounts', component: AccountsComponent, canActivate: [advisor]},
  {path: 'clients', component: ClientsComponent, canActivate: [advisor]},
  {path: 'bot', loadComponent: () => import('./bot-ui/bot-ui.component').then(m => m.BotUiComponent)},
  {path: '**', redirectTo: ''}
];
