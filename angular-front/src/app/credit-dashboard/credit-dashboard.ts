import {Component, computed, inject, signal} from '@angular/core';
import {takeUntilDestroyed, toObservable} from '@angular/core/rxjs-interop';
import {HttpErrorResponse} from '@angular/common/http';
import {FormsModule} from '@angular/forms';
import {catchError, EMPTY, exhaustMap, switchMap, timer} from 'rxjs';
import {CreditStats} from '../model/credit.model';
import {CreditApi, errorText} from '../services/credit-api';
import {Session} from '../services/session';

const REFRESH_DELAY_MS = 5000;

/** Duree lisible, avec deux unites au maximum : « 1 j 12 h », « 5 min », « 40 s ». */
export function formatDuration(seconds: number | null): string {
  if (seconds === null) return '—';
  if (seconds < 60) return `${seconds} s`;
  const minutes = Math.floor(seconds / 60);
  if (minutes < 60) return `${minutes} min`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return minutes % 60 ? `${hours} h ${minutes % 60} min` : `${hours} h`;
  return hours % 24 ? `${Math.floor(hours / 24)} j ${hours % 24} h` : `${hours / 24} j`;
}

/** Indicateurs du conseiller sur les demandes des deux canaux, filtres par periode de depot. */
@Component({
  imports: [FormsModule],
  selector: 'app-credit-dashboard',
  styleUrl: './credit-dashboard.css',
  templateUrl: './credit-dashboard.html',
})
export class CreditDashboard {
  private api = inject(CreditApi);
  private session = inject(Session);

  protected from = signal('');
  protected to = signal('');
  protected stats = signal<CreditStats | null>(null);
  protected errorMessage = signal('');
  protected averageDelay = computed(() => formatDuration(this.stats()?.averageDecisionSeconds ?? null));

  private filter = computed(() => ({user: this.session.user(), from: this.from(), to: this.to()}));

  constructor() {
    toObservable(this.filter).pipe(
      switchMap(({from, to}) => {
        this.stats.set(null);
        this.errorMessage.set('');
        if (from && to && from > to) {
          this.errorMessage.set('La date de début doit précéder la date de fin.');
          return EMPTY;
        }
        return timer(0, REFRESH_DELAY_MS).pipe(
          exhaustMap(() => this.api.stats({from, to}).pipe(
            catchError((err: HttpErrorResponse) => {
              this.errorMessage.set(errorText(err));
              return EMPTY;
            })))
        );
      }),
      takeUntilDestroyed()
    ).subscribe(stats => {
      this.stats.set(stats);
      this.errorMessage.set('');
    });
  }

  protected clear() {
    this.from.set('');
    this.to.set('');
  }
}
