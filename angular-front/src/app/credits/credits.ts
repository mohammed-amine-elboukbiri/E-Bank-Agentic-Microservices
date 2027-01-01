import {Component, inject, signal} from '@angular/core';
import {takeUntilDestroyed, toObservable} from '@angular/core/rxjs-interop';
import {HttpErrorResponse} from '@angular/common/http';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {catchError, EMPTY, exhaustMap, forkJoin, switchMap, timer} from 'rxjs';
import {CreditRequest, NewCreditRequest, STATUS_BADGES, STATUS_LABELS, TelegramLink} from '../model/credit.model';
import {CreditApi, errorText} from '../services/credit-api';
import {Session} from '../services/session';

const REFRESH_DELAY_MS = 5000;

/** Espace client : depot en deux etapes (saisie puis confirmation) et suivi des demandes. */
@Component({
  imports: [DatePipe, DecimalPipe, FormsModule],
  selector: 'app-credits',
  styleUrl: './credits.css',
  templateUrl: './credits.html',
})
export class Credits {
  private api = inject(CreditApi);

  protected requests = signal<CreditRequest[] | null>(null);
  protected telegram = signal<TelegramLink | null>(null);
  protected loadError = signal('');
  protected submitError = signal('');
  protected confirming = signal(false);
  protected saving = signal(false);
  protected savedReference = signal('');
  protected form: NewCreditRequest = {amount: null, durationMonths: null};
  protected readonly labels = STATUS_LABELS;
  protected readonly badges = STATUS_BADGES;

  constructor() {
    toObservable(inject(Session).user).pipe(
      switchMap(() => {
        // Un autre client : ne rien garder du precedent a l'ecran
        this.requests.set(null);
        this.telegram.set(null);
        this.savedReference.set('');
        this.cancel();
        return timer(0, REFRESH_DELAY_MS).pipe(
          exhaustMap(() => forkJoin([this.api.findAll(), this.api.telegramLink()]).pipe(
            catchError((err: HttpErrorResponse) => {
              this.loadError.set(errorText(err));
              return EMPTY;
            })))
        );
      }),
      takeUntilDestroyed()
    ).subscribe(([requests, telegram]) => {
      this.requests.set(requests);
      this.telegram.set(telegram);
      this.loadError.set('');
    });
  }

  protected review() {
    this.savedReference.set('');
    this.confirming.set(true);
  }

  protected cancel() {
    this.confirming.set(false);
    this.submitError.set('');
  }

  protected submit() {
    this.saving.set(true);
    this.submitError.set('');
    this.api.submit(this.form).subscribe({
      next: request => {
        // L'actualisation automatique a pu deja l'ajouter
        this.requests.update(requests =>
          [request, ...(requests ?? []).filter(other => other.reference !== request.reference)]);
        this.savedReference.set(request.reference);
        this.form = {amount: null, durationMonths: null};
        this.confirming.set(false);
        this.saving.set(false);
      },
      error: err => {
        this.submitError.set(errorText(err));
        this.saving.set(false);
      }
    });
  }

  protected createCode() {
    this.api.createTelegramCode().subscribe({
      next: link => this.telegram.set(link),
      error: err => this.loadError.set(errorText(err))
    });
  }
}
