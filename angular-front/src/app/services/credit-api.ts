import {inject, Service} from '@angular/core';
import {HttpClient, HttpErrorResponse} from '@angular/common/http';
import {CreditRequest, CreditStats, NewCreditRequest, TelegramLink} from '../model/credit.model';

const URL = 'http://localhost:9999/CREDIT-SERVICE';

@Service()
export class CreditApi {
  private http = inject(HttpClient);

  /** Les demandes du client connecte, ou toutes les demandes pour un conseiller. */
  findAll() {
    return this.http.get<CreditRequest[]>(`${URL}/credit-requests`);
  }

  submit(request: NewCreditRequest) {
    return this.http.post<CreditRequest>(`${URL}/credit-requests`, request);
  }

  decide(reference: string, accepted: boolean, reason: string) {
    return this.http.post<CreditRequest>(`${URL}/credit-requests/${reference}/decision`, {accepted, reason});
  }

  /** Une borne vide n'est pas envoyee : elle ne filtre rien. */
  stats(period: {from: string, to: string}) {
    const params = Object.fromEntries(Object.entries(period).filter(([, value]) => value));
    return this.http.get<CreditStats>(`${URL}/credit-requests/stats`, {params});
  }

  telegramLink() {
    return this.http.get<TelegramLink>(`${URL}/telegram-link`);
  }

  createTelegramCode() {
    return this.http.post<TelegramLink>(`${URL}/telegram-link`, null);
  }
}

export function errorText(err: HttpErrorResponse): string {
  return err.error?.detail ?? 'Le service de crédit est indisponible.';
}
