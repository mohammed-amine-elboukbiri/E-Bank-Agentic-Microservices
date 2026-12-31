export type OperationType = 'DEBIT' | 'CREDIT';

export interface Operation {
  id: number;
  accountId: string;
  type: OperationType;
  amount: number;
  balanceAfter: number;
  description?: string;
  date: string;
}

export interface OperationRequest {
  type: OperationType;
  amount: number | null;
  description: string;
}
