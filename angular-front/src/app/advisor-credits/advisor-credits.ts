import {Component, computed, inject, signal} from '@angular/core';
import {takeUntilDestroyed, toObservable} from '@angular/core/rxjs-interop';
import {HttpErrorResponse} from '@angular/common/http';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {catchError, EMPTY, exhaustMap, switchMap, timer} from 'rxjs';
import {CreditRequest, CreditStatus, STATUS_BADGES, STATUS_LABELS} from '../model/credit.model';
import {CreditApi, errorText} from '../services/credit-api';
import {Session} from '../services/session';

const REFRESH_DELAY_MS = 5000;

/** Espace conseiller : consulter les demandes des deux canaux et les traiter. */
@Component({
  imports: [DatePipe, DecimalPipe, FormsModule],
  selector: 'app-advisor-credits',
  styleUrl: './advisor-credits.css',
  templateUrl: './advisor-credits.html',
})
export class AdvisorCredits {
  private api = inject(CreditApi);

  protected requests = signal<CreditRequest[] | null>(null);
  protected status = signal<CreditStatus | ''>('PENDING');
  protected visible = computed(() =>
    this.requests()?.filter(request => !this.status() || request.status === this.status()));
  protected selected = signal<CreditRequest | null>(null);
  protected reason = '';
  protected saving = signal(false);
  protected loadError = signal('');
  protected decisionError = signal('');
  protected readonly labels = STATUS_LABELS;
  protected readonly badges = STATUS_BADGES;

  constructor() {
    toObservable(inject(Session).user).pipe(
      switchMap(() => {
        this.requests.set(null);
        this.selected.set(null);
        return timer(0, REFRESH_DELAY_MS).pipe(
          exhaustMap(() => this.api.findAll().pipe(
            catchError((err: HttpErrorResponse) => {
              this.loadError.set(errorText(err));
              return EMPTY;
            })))
        );
      }),
      takeUntilDestroyed()
    ).subscribe(requests => {
      this.requests.set(requests);
      this.loadError.set('');
    });
  }

  protected open(request: CreditRequest) {
    this.selected.set(request);
    this.reason = '';
    this.decisionError.set('');
  }

  protected decide(accepted: boolean) {
    this.saving.set(true);
    this.decisionError.set('');
    this.api.decide(this.selected()!.reference, accepted, this.reason).subscribe({
      next: decided => {
        this.requests.update(requests =>
          requests?.map(request => request.reference === decided.reference ? decided : request) ?? null);
        this.selected.set(null);
        this.saving.set(false);
      },
      error: err => {
        this.decisionError.set(errorText(err));
        this.saving.set(false);
      }
    });
  }
}
