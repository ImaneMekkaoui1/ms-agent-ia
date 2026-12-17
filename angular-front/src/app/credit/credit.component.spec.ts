import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CreditComponent } from './credit.component';
import { gateway, SessionService } from '../services/session.service';

describe('Crédits', () => {
  const url = gateway + '/api/';
  let http: HttpTestingController;
  let component: CreditComponent;
  const session = { client: true, advisor: false };

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [CreditComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: SessionService, useValue: session },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    component = TestBed.createComponent(CreditComponent).componentInstance;
  });

  afterEach(() => http.verify());

  it('exige une confirmation et affiche la référence sans envoyer de client ni de canal', () => {
    component.amount = 5000;
    component.months = 10;
    component.deposit();
    http.expectNone(url + 'credits');
    component.confirmed = true;
    component.deposit();
    const request = http.expectOne(url + 'credits');
    expect(request.request.body).toEqual({ amount: 5000, months: 10, confirmed: true });
    request.flush({ reference: 'REF' });
    expect(component.receipt).toEqual('REF');
    expect(component.confirmed).toBeFalse();
    http.expectOne(url + 'credits').flush([]);
    http.expectOne(url + 'notifications').flush([]);
  });

  it('bloque les motifs vides puis actualise les indicateurs filtrés', () => {
    session.advisor = true;
    component.from = '2026-01-01';
    component.selected = 'REF';
    component.reason = '  ';
    component.decide('REJECTED');
    const endpoint = url + 'advisor/credits/REF/decision';
    http.expectNone(endpoint);
    component.reason = 'Dossier incomplet';
    component.decide('REJECTED');
    const req = http.expectOne(endpoint);
    expect(req.request.body.status).toBe('REJECTED');
    req.flush({});
    http.expectOne(url + 'advisor/credits?from=2026-01-01').flush({ credits: [], rejected: 1 });
    expect(component.dashboard?.rejected).toBe(1);
    session.advisor = false;
  });
});
