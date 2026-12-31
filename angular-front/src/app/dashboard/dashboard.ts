import {Component, computed, inject, signal} from '@angular/core';
import {takeUntilDestroyed, toObservable} from '@angular/core/rxjs-interop';
import {HttpClient} from '@angular/common/http';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {catchError, exhaustMap, of, switchMap, timer} from 'rxjs';
import {AccountStats, Period} from '../model/stats.model';

const REFRESH_DELAY_MS = 2000;

/** Date locale au format yyyy-MM-dd (toISOString donnerait la date UTC). */
function today(): string {
  const now = new Date();
  const pad = (value: number) => String(value).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

@Component({
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink],
  selector: 'app-dashboard',
  styleUrl: './dashboard.css',
  templateUrl: './dashboard.html',
})
export class Dashboard {
  private http = inject(HttpClient);

  protected period = signal<Period>('MONTH');
  protected date = signal(today());
  protected stats = signal<AccountStats[] | null>(null);
  protected errorMessage = signal('');
  protected updatedAt = signal<Date | null>(null);

  protected operationCount = computed(() => this.sum(s => s.operationCount));
  protected totalDebit = computed(() => this.sum(s => s.totalDebit));
  protected totalCredit = computed(() => this.sum(s => s.totalCredit));

  private filter = computed(() => ({period: this.period(), date: this.date()}));

  constructor() {
    toObservable(this.filter).pipe(
      switchMap(filter => {
        // Un autre filtre : ne pas laisser a l'ecran les chiffres du precedent
        this.stats.set(null);
        this.errorMessage.set('');
        if (!filter.date) return of();
        return timer(0, REFRESH_DELAY_MS).pipe(
          exhaustMap(() => this.http.get<AccountStats[]>(
            'http://localhost:9999/ANALYTICS-SERVICE/stats', {params: filter}
          ).pipe(catchError(() => of(null))))
        );
      }),
      takeUntilDestroyed()
    ).subscribe(stats => {
      if (stats) {
        this.stats.set(stats);
        this.updatedAt.set(new Date());
        this.errorMessage.set('');
      } else {
        this.errorMessage.set('Statistiques indisponibles pour le moment. Nouvelle tentative en cours…');
      }
    });
  }

  private sum(value: (stats: AccountStats) => number): number {
    return (this.stats() ?? []).reduce((total, stats) => total + value(stats), 0);
  }
}
