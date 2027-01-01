import {inject, Service} from '@angular/core';
import {HttpClient, HttpErrorResponse} from '@angular/common/http';
import {MonthlyStatement, StatementGenerationResult} from '../model/statement.model';

const URL = 'http://localhost:9999/RELEVES-SERVICE/statements';

@Service()
export class StatementApi {
  private http = inject(HttpClient);

  findAll(month?: string) {
    const params: Record<string, string> = month ? {month} : {};
    return this.http.get<MonthlyStatement[]>(URL, {params});
  }

  findById(id: number) {
    return this.http.get<MonthlyStatement>(`${URL}/${id}`);
  }

  generate(month: string) {
    return this.http.post<StatementGenerationResult>(`${URL}/generate`, null, {params: {month}});
  }

  downloadPdf(id: number) {
    return this.http.get(`${URL}/${id}/pdf`, {responseType: 'blob'});
  }
}

export function statementErrorText(err: HttpErrorResponse): string {
  return err.error?.detail ?? 'Le service des relevés mensuels est indisponible.';
}
