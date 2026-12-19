import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { finalize, Observable } from 'rxjs';
import { gateway, SessionService } from '../services/session.service';

type Decision = 'ACCEPTED' | 'REJECTED';
interface Credit {
  reference: string;
  clientName: string;
  amount: number;
  months: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: 'PENDING' | Decision;
  submittedAt: string;
  decidedAt?: string;
  reason?: string;
}
interface Dashboard {
  credits: Credit[];
  pending: number;
  accepted: number;
  rejected: number;
  averageSeconds: number | null;
}
interface Notice {
  eventId: string;
  reference: string;
  status: Decision;
  reason: string;
  occurredAt: string;
}
const api = gateway + '/api';

@Component({
  selector: 'app-credit',
  imports: [CommonModule, FormsModule],
  templateUrl: './credit.component.html',
  styleUrl: './credit.component.css',
})
export class CreditComponent implements OnInit {
  readonly session = inject(SessionService);
  private readonly http = inject(HttpClient);
  readonly labels = { PENDING: 'En attente', ACCEPTED: 'Acceptée', REJECTED: 'Refusée' };
  credits: Credit[] = [];
  dashboard?: Dashboard;
  notices: Notice[] = [];
  unavailable = false;
  amount?: number;
  months?: number;
  confirmed = false;
  from = '';
  to = '';
  selected?: string;
  reason = '';
  busy = false;
  loading = false;
  error = '';
  receipt = '';
  code?: { code: string; expiresAt: string };
  linkMessage = '';
  confirmUnlink = false;

  ngOnInit() {
    this.refresh();
  }

  refresh() {
    if (this.loading) return;
    this.error = '';
    this.loading = true;
    if (this.session.advisor) {
      let params = new HttpParams();
      if (this.from) params = params.set('from', this.from);
      if (this.to) params = params.set('to', this.to);
      this.http
        .get<Dashboard>(api + '/advisor/credits', { params })
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({
          next: (data) => {
            this.dashboard = data;
            this.credits = data.credits;
            this.selected = undefined;
          },
          error: (err) => this.fail(err),
        });
    } else if (this.session.client) {
      this.http
        .get<Credit[]>(api + '/credits')
        .pipe(finalize(() => (this.loading = false)))
        .subscribe({ next: (data) => (this.credits = data), error: (err) => this.fail(err) });
      this.http.get<Notice[]>(api + '/notifications').subscribe({
        next: (data) => {
          this.notices = data;
          this.unavailable = false;
        },
        error: () => (this.unavailable = true),
      });
    } else {
      this.loading = false;
      this.error = 'Aucun rôle E-Bank attribué.';
    }
  }

  deposit() {
    if (this.busy || this.loading || !this.confirmed || !this.amount || !this.months) return;
    this.busy = true;
    this.receipt = this.error = '';
    this.http
      .post<Credit>(api + '/credits', { amount: this.amount, months: this.months, confirmed: true })
      .pipe(finalize(() => (this.busy = false)))
      .subscribe({
        next: (credit) => {
          this.receipt = credit.reference;
          this.amount = this.months = undefined;
          this.confirmed = false;
          this.refresh();
        },
        error: (err) => this.fail(err),
      });
  }

  decide(status: Decision) {
    if (this.busy || this.loading || !this.selected || !this.reason.trim()) return;
    this.busy = true;
    this.http
      .post(api + '/advisor/credits/' + this.selected + '/decision', { status, reason: this.reason.trim() })
      .pipe(finalize(() => (this.busy = false)))
      .subscribe({
        next: () => {
          this.reason = '';
          this.refresh();
        },
        error: (err) => this.fail(err),
      });
  }

  link(remove = false) {
    if (this.busy) return;
    this.busy = true;
    this.linkMessage = '';
    this.confirmUnlink = false;
    this.code = undefined;
    const request: Observable<{ code: string; expiresAt: string } | null> = remove
      ? this.http.delete<null>(api + '/telegram/link')
      : this.http.post<{ code: string; expiresAt: string }>(api + '/telegram/code', {});
    request.pipe(finalize(() => (this.busy = false))).subscribe({
      next: (data) => {
        if (data) this.code = data;
        else this.linkMessage = 'Association et code révoqués.';
      },
      error: (err) =>
        (this.linkMessage = err.status === 409 ? 'Compte déjà associé.' : 'Association indisponible.'),
    });
  }

  duration(seconds: number | null) {
    if (seconds === null) return '—';
    if (seconds < 60) return Math.floor(seconds) + ' s';
    if (seconds < 3600) return Math.floor(seconds / 60) + ' min ' + Math.floor(seconds % 60) + ' s';
    return Math.floor(seconds / 3600) + ' h ' + Math.floor((seconds % 3600) / 60) + ' min';
  }

  private fail(err: HttpErrorResponse) {
    this.error =
      err.status === 409
        ? 'Décision déjà prise. Actualisez la liste.'
        : err.status === 400
          ? 'Vérifiez les valeurs saisies.'
          : 'Service indisponible. Veuillez actualiser.';
  }
}
