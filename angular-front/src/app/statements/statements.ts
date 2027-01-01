import {Component, inject, signal} from '@angular/core';
import {takeUntilDestroyed, toObservable} from '@angular/core/rxjs-interop';
import {HttpErrorResponse} from '@angular/common/http';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {catchError, EMPTY, switchMap} from 'rxjs';
import {MonthlyStatement, StatementGenerationResult} from '../model/statement.model';
import {StatementApi, statementErrorText} from '../services/statement-api';
import {Session} from '../services/session';

/** Page Mes releves (client) / Releves mensuels (conseiller). */
@Component({
  imports: [DatePipe, DecimalPipe, FormsModule],
  selector: 'app-statements',
  styleUrl: './statements.css',
  templateUrl: './statements.html',
})
export class Statements {
  private api = inject(StatementApi);
  protected readonly session = inject(Session);

  protected statements = signal<MonthlyStatement[] | null>(null);
  protected selectedStatement = signal<MonthlyStatement | null>(null);
  protected loading = signal(false);
  protected generating = signal(false);
  protected downloadingId = signal<number | null>(null);
  protected error = signal('');
  protected generationResult = signal<StatementGenerationResult | null>(null);

  protected filterMonth = '';
  protected generateMonth = previousMonth();

  constructor() {
    toObservable(this.session.user).pipe(
      switchMap(() => {
        // Ne rien conserver du precedent utilisateur a l'ecran
        this.statements.set(null);
        this.selectedStatement.set(null);
        this.generationResult.set(null);
        this.error.set('');
        this.loading.set(true);
        return this.api.findAll(this.filterMonth || undefined).pipe(
          catchError((err: HttpErrorResponse) => {
            this.error.set(statementErrorText(err));
            this.loading.set(false);
            return EMPTY;
          })
        );
      }),
      takeUntilDestroyed()
    ).subscribe(rows => {
      this.statements.set(rows);
      this.loading.set(false);
    });
  }

  protected reload() {
    this.loading.set(true);
    this.error.set('');
    this.selectedStatement.set(null);
    this.api.findAll(this.filterMonth || undefined).subscribe({
      next: rows => {
        this.statements.set(rows);
        this.loading.set(false);
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(statementErrorText(err));
        this.loading.set(false);
      }
    });
  }

  protected resetFilter() {
    this.filterMonth = '';
    this.reload();
  }

  protected generateStatements() {
    if (!this.generateMonth) return;
    this.generating.set(true);
    this.error.set('');
    this.generationResult.set(null);
    this.api.generate(this.generateMonth).subscribe({
      next: result => {
        this.generationResult.set(result);
        this.generating.set(false);
        this.filterMonth = result.month;
        this.reload();
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(statementErrorText(err));
        this.generating.set(false);
      }
    });
  }

  protected toggleDetails(statement: MonthlyStatement) {
    if (this.selectedStatement()?.id === statement.id) {
      this.selectedStatement.set(null);
      return;
    }
    this.error.set('');
    this.api.findById(statement.id).subscribe({
      next: detail => this.selectedStatement.set(detail),
      error: (err: HttpErrorResponse) => this.error.set(statementErrorText(err))
    });
  }

  protected downloadPdf(statement: MonthlyStatement) {
    this.downloadingId.set(statement.id);
    this.error.set('');
    this.api.downloadPdf(statement.id).subscribe({
      next: blob => {
        const shortId = statement.accountId.slice(0, 8);
        const filename = `releve-${statement.statementMonth}-${shortId}.pdf`;
        const objectUrl = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = objectUrl;
        link.download = filename;
        link.click();
        URL.revokeObjectURL(objectUrl);
        this.downloadingId.set(null);
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(statementErrorText(err));
        this.downloadingId.set(null);
      }
    });
  }
}

function previousMonth(): string {
  const now = new Date();
  const prev = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - 1, 1));
  return `${prev.getUTCFullYear()}-${String(prev.getUTCMonth() + 1).padStart(2, '0')}`;
}
