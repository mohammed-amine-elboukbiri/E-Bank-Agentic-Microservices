import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { Session } from './services/session';
import { fakeSession, TEST_ADVISOR } from './services/session.testing';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), {provide: Session, useValue: fakeSession(TEST_ADVISOR)}],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    const app = fixture.componentInstance;
    expect(app).toBeTruthy();
  });

  it('should link the advisor to the dashboard and show who is connected', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const compiled = fixture.nativeElement as HTMLElement;
    expect(compiled.querySelector('a[href="/dashboard"]')).toBeTruthy();
    expect(compiled.querySelector('#current-user')?.textContent).toContain('Conseiller');
  });
});
