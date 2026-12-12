import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
  });

  it('deve renderizar a navegação com os 11 módulos, os 4 grupos e o terminal', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const elemento = fixture.nativeElement as HTMLElement;
    const navegacao = elemento.querySelector('app-navegacao');
    expect(navegacao).toBeTruthy();
    expect(navegacao?.querySelectorAll('a.item').length).toBe(11);
    expect(navegacao?.textContent).toContain('Authorization Code + PKCE');
    expect(navegacao?.textContent).toContain('openid-connect/auth');
    expect(navegacao?.textContent).toContain('Fluxos OAuth 2.0 e OIDC');
    expect(navegacao?.textContent).toContain('Console da Admin API');
    expect(elemento.querySelector('.marca')?.textContent).toContain('keycloak');
    expect(elemento.querySelector('app-terminal-dock')?.textContent).toContain('Terminal');
  });
});
