import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { HomeComponent } from './home.component';
import { SessionService } from '../services/session.service';

describe('Page publique E-Bank', () => {
  it('présente les services et déclenche la connexion Keycloak', () => {
    const login = jasmine.createSpy('login');
    const session = { authenticated: false, login };
    TestBed.configureTestingModule({
      imports: [HomeComponent],
      providers: [provideRouter([]), { provide: SessionService, useValue: session }],
    });
    const fixture = TestBed.createComponent(HomeComponent);
    fixture.detectChanges();
    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Gestion des crédits');
    expect(text).toContain('Assistant IA');
    expect(text).toContain('Notifications');
    expect(text).toContain('Telegram');
    const btn: HTMLButtonElement = fixture.nativeElement.querySelector('button.btn-primary');
    btn.click();
    expect(login).toHaveBeenCalled();
  });
});
