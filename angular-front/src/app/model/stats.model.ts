export type Period = 'DAY' | 'MONTH';

export interface AccountStats {
  accountId: string;
  operationCount: number;
  totalDebit: number;
  totalCredit: number;
}
