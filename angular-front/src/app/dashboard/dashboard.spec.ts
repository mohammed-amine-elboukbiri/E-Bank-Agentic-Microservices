import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { Dashboard } from './dashboard';

describe('Dashboard', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      imports: [Dashboard],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
  });

  afterEach(() => vi.useRealTimers());

  it('should refresh the totals automatically and survive an error', async () => {
    const fixture = TestBed.createComponent(Dashboard);
    const http = TestBed.inject(HttpTestingController);
    const isStats = (req: { url: string }) => req.url.endsWith('/ANALYTICS-SERVICE/stats');
    const text = (id: string) => fixture.nativeElement.querySelector(id)?.textContent;
    fixture.detectChanges();
    await vi.advanceTimersByTimeAsync(0);

    http.expectOne(isStats).flush([
      { accountId: 'A', operationCount: 2, totalDebit: 10, totalCredit: 20 },
      { accountId: 'B', operationCount: 1, totalDebit: 5, totalCredit: 0 },
    ]);
    fixture.detectChanges();
    expect(text('#operation-count')).toBe('3');
    expect(text('#total-debit')).toBe('15.00');

    await vi.advanceTimersByTimeAsync(2000);
    http.expectOne(isStats).flush(null, { status: 503, statusText: 'Service Unavailable' });
    fixture.detectChanges();
    expect(text('.alert')).toContain('indisponibles');
    expect(text('#operation-count')).toBe('3');

    await vi.advanceTimersByTimeAsync(2000);
    http.expectOne(isStats).flush([{ accountId: 'A', operationCount: 4, totalDebit: 10, totalCredit: 20 }]);
    fixture.detectChanges();
    expect(text('#operation-count')).toBe('4');
    expect(text('.alert')).toBeUndefined();
  });
});
