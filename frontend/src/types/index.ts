export type Role = 'ROLE_CUSTOMER' | 'ROLE_BANK_EMPLOYEE' | 'ROLE_ADMIN';

export interface User {
  id: number;
  username: string;
  email: string;
  phone: string;
  role: Role;
  customerId?: string; // CIF
  fullName?: string;
}

export interface Account {
  id: number;
  accountNumber: string;
  accountType: 'SAVINGS' | 'CURRENT' | 'SALARY' | 'FIXED_DEPOSIT';
  balance: number;
  currency: string;
  ifscCode: string;
  branchName: string;
  status: 'ACTIVE' | 'FROZEN' | 'DORMANT' | 'CLOSED';
  dailyTransferLimit: number;
  customerName?: string;
  customerId?: string;
  createdAt?: string;
}

export interface AccountSummary {
  totalBalance: number;
  totalSavings: number;
  totalCurrent: number;
  monthlyInflow: number;
  monthlyOutflow: number;
  totalAccounts: number;
  accounts: Account[];
}

export interface Transaction {
  id: number;
  transactionId: string;
  referenceNumber: string; // UTR
  amount: number;
  type: 'IMPS' | 'NEFT' | 'RTGS' | 'INTERNAL' | 'BILL_PAY' | 'DEPOSIT' | 'WITHDRAWAL';
  category: string;
  status: 'SUCCESS' | 'PENDING' | 'FAILED';
  description: string;
  sourceAccountNumber?: string;
  destinationAccountNumber?: string;
  beneficiaryName?: string;
  sourceBalanceAfter?: number;
  destinationBalanceAfter?: number;
  isCredit: boolean;
  createdAt: string;
}

export interface Beneficiary {
  id: number;
  beneficiaryName: string;
  accountNumber: string;
  ifscCode: string;
  bankName: string;
  nickname?: string;
  transferLimit: number;
  active: boolean;
  createdAt: string;
}

export interface Card {
  id: number;
  accountNumber: string;
  cardNumberMasked: string;
  cardHolderName: string;
  cardType: 'DEBIT' | 'CREDIT';
  cardNetwork: 'RUPAY' | 'VISA' | 'MASTERCARD';
  expiryDate: string;
  status: 'ACTIVE' | 'BLOCKED' | 'FROZEN';
  dailyAtmLimit: number;
  dailyPosLimit: number;
  domesticEnabled: boolean;
  internationalEnabled: boolean;
  contactlessEnabled: boolean;
  createdAt: string;
}

export interface BillPayment {
  id: number;
  category: 'ELECTRICITY' | 'WATER' | 'MOBILE_RECHARGE' | 'INTERNET' | 'CREDIT_CARD' | 'GAS';
  billerName: string;
  consumerNumber: string;
  amount: number;
  status: string;
  referenceId: string;
  transactionId?: string;
  sourceAccountNumber?: string;
  paymentDate: string;
}

export interface StatementItem {
  date: string;
  transactionId: string;
  referenceNumber: string;
  description: string;
  debit?: number;
  credit?: number;
  balance: number;
}

export interface StatementResponse {
  bankName: string;
  branchName: string;
  ifscCode: string;
  accountNumber: string;
  accountType: string;
  customerName: string;
  customerCif: string;
  panNumber: string;
  customerAddress: string;
  startDate: string;
  endDate: string;
  openingBalance: number;
  closingBalance: number;
  totalDebits: number;
  totalCredits: number;
  transactions: StatementItem[];
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  type: 'TRANSFER' | 'SECURITY' | 'BILL_PAY' | 'ACCOUNT' | 'SYSTEM';
  isRead: boolean;
  createdAt: string;
}

export interface AdminDashboardStats {
  totalDeposits: number;
  totalCustomers: number;
  totalAccounts: number;
  activeAccounts: number;
  frozenAccounts: number;
  dailyTransactionsCount: number;
  dailyTransactionVolume: number;
  systemStatus: string;
  recentFlaggedTransactions: Transaction[];
}

export interface AuditLogItem {
  id: number;
  username: string;
  action: string;
  details: string;
  ipAddress: string;
  status: string;
  timestamp: string;
}
