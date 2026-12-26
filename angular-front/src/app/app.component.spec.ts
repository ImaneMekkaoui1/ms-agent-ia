import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AppComponent } from './app.component';
import { SessionService } from './services/session.service';

describe('Navigation E-Bank', () => {
  it('affiche le bouton Se connecter pour un visiteur anonyme', () => {
    const login = jasmine.createSpy('login');
    const session = { authenticated: false, advisor: false, username: '', login };
    TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [provideRouter([]), { provide: SessionService, useValue: session }],
    });
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const text = fixture.nativeElement.querySelector('header').textContent;
    expect(text).toContain('Se connecter');
    expect(text).not.toContain('Crédits');
    fixture.nativeElement.querySelector('.login-cta').click();
    expect(login).toHaveBeenCalled();
  });

  it('réserve les listes générales au conseiller', () => {
    const session = { authenticated: true, advisor: false, username: 'salma' };
    TestBed.configureTestingModule({
      imports: [AppComponent],
      providers: [provideRouter([]), { provide: SessionService, useValue: session }],
    });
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
