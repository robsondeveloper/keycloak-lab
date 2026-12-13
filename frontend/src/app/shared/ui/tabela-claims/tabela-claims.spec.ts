import { TestBed } from '@angular/core/testing';
import { TabelaClaims } from './tabela-claims';

describe('TabelaClaims', () => {
  it('mostra valor, data legível e significado de cada claim, destacando os pedidos', async () => {
    const fixture = TestBed.createComponent(TabelaClaims);
    fixture.componentRef.setInput('claims', {
      aud: ['lab-api'],
      exp: 1797000000,
      claim_proprio: 'x',
    });
    fixture.componentRef.setInput('destaque', ['aud']);
    await fixture.whenStable();
    const linhas = (fixture.nativeElement as HTMLElement).querySelectorAll('tbody tr');
    expect(linhas.length).toBe(3);
    expect(linhas[0].textContent).toContain('["lab-api"]');
    expect(linhas[0].textContent).toContain('Audience');
    expect(linhas[0].classList).toContain('destaque');
    expect(linhas[1].querySelector('.data')?.textContent).toMatch(/\d{2}\/\d{2}\/\d{4}/);
    expect(linhas[2].querySelector('.explicacao')?.textContent?.trim()).toBe('');
  });
});
