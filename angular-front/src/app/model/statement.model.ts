export interface StatementLine {
  operationId: number;
  operationDate: string;
  type: 'CREDIT' | 'DEBIT';
  amount: number;
  balanceAfter: number;
  description?: string;
}

export interface MonthlyStatement {
  id: number;
  accountId: string;
  customerId: number;
  customerName: string;
  accountType: string;
  statementMonth: string;
  openingBalance: number;
  totalCredits: number;
  totalDebits: number;
  closingBalance: number;
  operationCount: number;
  generatedAt: string;
  lines?: StatementLine[];
}

export interface StatementGenerationResult {
  month: string;
  status: string;
  statementsCount: number;
  generatedAt: string;
}
