export type CreditStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';

export const STATUS_LABELS: Record<CreditStatus, string> = {
  PENDING: 'En attente',
  ACCEPTED: 'Acceptée',
  REJECTED: 'Refusée'
};

export const STATUS_BADGES: Record<CreditStatus, string> = {
  PENDING: 'text-bg-warning',
  ACCEPTED: 'text-bg-success',
  REJECTED: 'text-bg-danger'
};

export interface CreditRequest {
  reference: string;
  customerId: number;
  customerName: string;
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: CreditStatus;
  createdAt: string;
  decisionReason?: string;
  decidedBy?: string;
  decidedAt?: string;
}

export interface NewCreditRequest {
  amount: number | null;
  durationMonths: number | null;
}

export interface CreditStats {
  pending: number;
  accepted: number;
  rejected: number;
  averageDecisionSeconds: number | null;
}

export interface TelegramLink {
  linked: boolean;
  code?: string;
  codeExpiresAt?: string;
}
