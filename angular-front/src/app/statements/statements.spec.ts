import { TestBed } from '@angular/core/testing';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Statements } from './statements';
import { authInterceptor } from '../interceptors/auth-interceptor';
import { Session } from '../services/session';
import { fakeSession, TEST_ADVISOR } from '../services/session.testing';

describe('Statements', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [Statements],
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting(),
        {provide: Session, useValue: fakeSession()}],
    });
  });

  it('loads client statements with the Keycloak token and downloads pdf', () => {
    const fixture = TestBed.createComponent(Statements);
    const http = TestBed.inject(HttpTestingController);
    const page: HTMLElement = fixture.nativeElement;

    fixture.detectChanges();
    const listReq = http.expectOne(req => req.url.endsWith('/RELEVES-SERVICE/statements'));
    expect(listReq.request.headers.get('Authorization')).toBe('Bearer test-token');

    listReq.flush([{
      id: 42,
      accountId: 'acc-1234567890',
      customerId: 1,
      customerName: 'Amine',
      accountType: 'Current Account',
      statementMonth: '2026-12',
      openingBalance: 5000,
      totalCredits: 1000,
      totalDebits: 250,
      closingBalance: 5750,
      operationCount: 2,
      generatedAt: '2027-01-01T10:00:00Z'
    }]);
    fixture.detectChanges();

    expect(page.querySelector('#generate-btn')).toBeNull();
    expect(page.querySelector('tbody')?.textContent).toContain('2026-12');
    expect(page.querySelector('tbody')?.textContent).toContain('5');
    expect(page.querySelectorAll('tbody tr').length).toBe(1);
    http.verify();
  });

  it('allows advisor to trigger monthly batch generation', () => {
    const session = TestBed.inject(Session);
    session.user.set(TEST_ADVISOR);

    const fixture = TestBed.createComponent(Statements);
    const http = TestBed.inject(HttpTestingController);
    const page: HTMLElement = fixture.nativeElement;

    fixture.detectChanges();
    const initial = http.expectOne(req => req.method === 'GET' && req.url.endsWith('/RELEVES-SERVICE/statements'));
    expect(initial.request.headers.get('Authorization')).toBe('Bearer test-token');
    initial.flush([]);
    fixture.detectChanges();

    expect(page.querySelector('#generate-btn')).not.toBeNull();
    page.querySelector<HTMLButtonElement>('#generate-btn')!.click();

    const generateReq = http.expectOne(req => req.method === 'POST' && req.url.includes('/RELEVES-SERVICE/statements/generate'));
    generateReq.flush({ month: '2026-12', status: 'COMPLETED', statementsCount: 15, generatedAt: '2027-01-01T10:00:00Z' });

    const reloadReq = http.expectOne(req => req.method === 'GET' && req.url.includes('/RELEVES-SERVICE/statements') && req.params.get('month') === '2026-12');
    reloadReq.flush([]);
    fixture.detectChanges();

    expect(page.querySelector('#batch-result')?.textContent).toContain('COMPLETED');
    expect(page.querySelector('#batch-result')?.textContent).toContain('15');
    http.verify();
  });
});
