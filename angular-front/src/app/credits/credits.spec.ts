import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Credits } from './credits';
import { authInterceptor } from '../interceptors/auth-interceptor';
import { Session } from '../services/session';
import { fakeSession } from '../services/session.testing';

describe('Credits', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      imports: [Credits],
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting(),
        {provide: Session, useValue: fakeSession()}],
    });
  });

  afterEach(() => vi.useRealTimers());

  it('should send the request only after the confirmation', async () => {
    const fixture = TestBed.createComponent(Credits);
    const http = TestBed.inject(HttpTestingController);
    const page: HTMLElement = fixture.nativeElement;
    const render = async () => {
      await vi.advanceTimersByTimeAsync(0);
      fixture.detectChanges();
      await vi.advanceTimersByTimeAsync(0);
      fixture.detectChanges();
    };
    const fill = (id: string, value: string) => {
      const input = page.querySelector<HTMLInputElement>(id)!;
      input.value = value;
      input.dispatchEvent(new Event('input'));
    };
    const isPost = (req: { method: string }) => req.method === 'POST';
    fixture.detectChanges();
    await render();
    const list = http.expectOne((req) => req.url.endsWith('/credit-requests'));
    expect(list.request.headers.get('Authorization')).toBe('Bearer test-token');
    list.flush([]);
    http.expectOne((req) => req.url.endsWith('/telegram-link')).flush({ linked: false });
    await render();

    fill('#amount', '50000');
    fill('#duration', '24');
    await render();
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await render();
    expect(page.querySelector('#summary')?.textContent).toContain('24 mois');
    http.expectNone(isPost);

    page.querySelector<HTMLButtonElement>('#confirm')!.click();
    const post = http.expectOne(isPost);
    expect(post.request.body).toEqual({ amount: 50000, durationMonths: 24 });
    const saved = { reference: 'CR-TEST', amount: 50000, durationMonths: 24, channel: 'ANGULAR', status: 'PENDING', createdAt: '2026-12-31T10:00:00Z' };
    // L'actualisation automatique voit la demande avant la reponse du depot
    await vi.advanceTimersByTimeAsync(5000);
    http.expectOne((req) => req.method === 'GET' && req.url.endsWith('/credit-requests')).flush([saved]);
    http.expectOne((req) => req.url.endsWith('/telegram-link')).flush({ linked: false });
    post.flush(saved);
    await render();
    expect(page.querySelector('#reference')?.textContent).toBe('CR-TEST');
    expect(page.querySelectorAll('tbody tr').length).toBe(1);
    expect(page.querySelector('tbody')?.textContent).toContain('En attente');
  });
});
