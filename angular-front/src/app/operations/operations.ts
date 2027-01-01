import {Component, inject, signal} from '@angular/core';
import {HttpClient, HttpErrorResponse} from '@angular/common/http';
import {DatePipe, DecimalPipe} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {ActivatedRoute, RouterLink} from '@angular/router';
import {Operation, OperationRequest} from '../model/operation.model';

@Component({
  imports: [DatePipe, DecimalPipe, FormsModule, RouterLink],
  selector: 'app-operations',
  styleUrl: './operations.css',
  templateUrl: './operations.html',
})
export class Operations {
  private http = inject(HttpClient);
  protected accountId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';
  private url = `http://localhost:9999/EBANK-SERVICE/accounts/${this.accountId}/operations`;

  protected operations = signal<Operation[] | null>(null);
  protected errorMessage = signal('');
  protected saving = signal(false);
  protected request: OperationRequest = {type: 'CREDIT', amount: null, description: ''};

  constructor() {
    this.http.get<Operation[]>(this.url).subscribe({
      next: operations => this.operations.set(operations),
      error: err => this.showError(err)
    });
  }

  protected save() {
    this.saving.set(true);
    this.errorMessage.set('');
    this.http.post<Operation>(this.url, this.request).subscribe({
      next: operation => {
        this.operations.update(operations => [operation, ...(operations ?? [])]);
        this.request = {...this.request, amount: null, description: ''};
        this.saving.set(false);
      },
      error: err => {
        this.showError(err);
        this.saving.set(false);
      }
    });
  }

  private showError(err: HttpErrorResponse) {
    this.errorMessage.set(err.error?.detail ?? 'Le service des comptes est indisponible.');
  }
}
