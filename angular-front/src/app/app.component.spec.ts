import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AppComponent } from './app.component';
import { SessionService } from './services/session.service';

describe('Navigation E-Bank', () => {
  it('réserve les listes générales au conseiller', () => {
    const session = {advisor: false, username: 'salma'};
    TestBed.configureTestingModule({imports: [AppComponent], providers: [
      provideRouter([]), {provide: SessionService, useValue: session}
    ]});
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const nav = fixture.nativeElement.querySelector('nav');
    expect(nav.textContent).toContain('Crédits');
    expect(nav.textContent).not.toContain('Clients');
    session.advisor = true;
    fixture.detectChanges();
    expect(nav.textContent).toContain('Clients');
  });
});
