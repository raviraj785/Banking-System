import axios from 'axios';
import type {
  User,
  Account,
  AccountSummary,
  AdminDashboardStats,
  AuditLogItem,
  Beneficiary,
  BillPayment,
  Card,
  NotificationItem,
  StatementResponse,
  Transaction
} from '../types';

type Tokens = { accessToken: string; refreshToken: string };
const config = { baseURL: import.meta.env.VITE_API_BASE_URL || '/api', timeout: 20000 };
const publicApi = axios.create(config);
const api = axios.create(config);
let session: Tokens | null = null;
let refresh: Promise<Tokens> | null = null;

export function errorMessage(error: unknown): string {
  if (!axios.isAxiosError(error)) return error instanceof Error ? error.message : 'The operation failed.';
  if (error.response?.status === 401) return 'Sign-in details or session expired. Please sign in.';
  if (error.response?.status === 429) return 'Too many attempts. Try again in a minute.';
  const data = error.response?.data;
  return data?.validationErrors ? Object.values(data.validationErrors).join(' ') :
    data?.message || 'The request could not be completed. Try again.';
}

export function clearSession() {
  session = null;
  refresh = null;
  window.dispatchEvent(new Event('alder:session-ended'));
}

export async function startSession(path: 'login' | 'register', data: object) {
  session = (await publicApi.post<Tokens>('/auth/' + path, data)).data;
}

api.interceptors.request.use(config => {
  if (session) config.headers.set('Authorization', 'Bearer ' + session.accessToken);
  return config;
});

api.interceptors.response.use(response => response, async error => {
  const request = error.config;
  if (error.response?.status !== 401 || !session || !request || request.retried) throw error;
  request.retried = true;
  if (request.headers.get('Authorization') !== 'Bearer ' + session.accessToken) return api(request);
  const current = session;
  if (!refresh) {
    refresh = publicApi.post<Tokens>('/auth/refresh', { refreshToken: current.refreshToken })
      .then(({ data }) => {
        if (session !== current) throw new Error('Session ended');
        session = data;
        return data;
      }).catch(error => {
        if (session === current) clearSession();
        throw error;
      });
  }
  const pending = refresh;
  try {
    await pending;
    return api(request);
  } finally {
    if (refresh === pending) refresh = null;
  }
});

export { formatINR } from './currency';

// API Services
export const bankingApi = {
  // Accounts
  getMyAccounts: () => api.get<Account[]>('/accounts/my-accounts'),
  getAccountSummary: () => api.get<AccountSummary>('/accounts/summary'),
  getAccountByNumber: (num: string) => api.get<Account>(`/accounts/${num}`),

  // Transfers
  transfer: (data: {
    sourceAccountNumber: string;
    destinationAccountNumber: string;
    amount: number;
    transferType: string;
    beneficiaryName?: string;
    ifscCode?: string;
    remarks?: string;
  }, key: string) => api.post('/transactions/transfer', data, { headers: { 'Idempotency-Key': key } }),

  // Transactions
  getRecentTransactions: (limit = 10) =>
    api.get<Transaction[]>(`/transactions/recent?limit=${limit}`),
  getAccountTransactions: (accountId: number, page = 0, size = 15) =>
    api.get<{ content: Transaction[]; totalPages: number; totalElements: number }>(
      `/transactions/account/${accountId}?page=${page}&size=${size}`
    ),

  // Beneficiaries
  getBeneficiaries: () => api.get<Beneficiary[]>('/beneficiaries'),
  addBeneficiary: (data: {
    beneficiaryName: string;
    accountNumber: string;
    confirmAccountNumber: string;
    ifscCode: string;
    bankName: string;
    nickname?: string;
    transferLimit?: number;
  }) => api.post<Beneficiary>('/beneficiaries', data),
  toggleBeneficiary: (id: number) => api.patch<Beneficiary>(`/beneficiaries/${id}/toggle`),
  deleteBeneficiary: (id: number) => api.delete(`/beneficiaries/${id}`),

  // Bills
  payBill: (data: {
    sourceAccountNumber: string;
    category: string;
    billerName: string;
    consumerNumber: string;
    amount: number;
    remarks?: string;
  }, key: string) => api.post<BillPayment>('/bills/pay', data, { headers: { 'Idempotency-Key': key } }),
  getMyBillPayments: () => api.get<BillPayment[]>('/bills/my-history'),
  getBillCategories: () => api.get<string[]>('/bills/categories'),

  // Cards
  getMyCards: () => api.get<Card[]>('/cards/my-cards'),
  toggleCardStatus: (id: number, status?: string) =>
    api.patch<Card>(`/cards/${id}/status`, { status }),
  updateCardLimits: (
    id: number,
    limits: {
      dailyAtmLimit?: number;
      dailyPosLimit?: number;
      domesticEnabled?: boolean;
      internationalEnabled?: boolean;
      contactlessEnabled?: boolean;
    }
  ) => api.patch<Card>(`/cards/${id}/limits`, limits),

  // Statements
  generateStatement: (data: { accountNumber: string; startDate?: string; endDate?: string }) =>
    api.post<StatementResponse>('/statements/generate', data),
  downloadPdfStatement: (data: { accountNumber: string; startDate?: string; endDate?: string }) =>
    api.post('/statements/download/pdf', data, { responseType: 'blob' }),
  downloadCsvStatement: (data: { accountNumber: string; startDate?: string; endDate?: string }) =>
    api.post('/statements/download/csv', data, { responseType: 'blob' }),

  // Notifications
  getNotifications: () => api.get<NotificationItem[]>('/notifications'),
  getUnreadCount: () => api.get<{ unreadCount: number }>('/notifications/unread-count'),
  markNotificationRead: (id: number) => api.patch(`/notifications/${id}/read`),
  markAllNotificationsRead: () => api.post('/notifications/read-all'),

  logout: () => api.post('/auth/logout'),
  // Profile
  getProfile: () => api.get<User & { kycStatus?: string }>('/auth/me'),
  changePassword: (data: { currentPassword: string; newPassword: string }) =>
    api.post('/auth/change-password', data),

  // Admin
  getAdminStats: () => api.get<AdminDashboardStats>('/admin/stats'),
  getAdminCustomers: (query?: string) =>
    api.get<any[]>(`/admin/customers${query ? `?query=${encodeURIComponent(query)}` : ''}`),
  freezeAccount: (id: number, reason: string) =>
    api.patch<Account>(`/admin/accounts/${id}/freeze`, { reason }),
  unfreezeAccount: (id: number) => api.patch<Account>(`/admin/accounts/${id}/unfreeze`),
  searchAdminTransactions: (params: { type?: string; status?: string; query?: string; page?: number; size?: number }) =>
    api.get<{ content: Transaction[]; totalPages: number; totalElements: number }>(
      `/admin/transactions?page=${params.page || 0}&size=${params.size || 20}${params.type ? `&type=${params.type}` : ''}${params.status ? `&status=${params.status}` : ''}${params.query ? `&query=${encodeURIComponent(params.query)}` : ''}`
    ),
  getAdminAuditLogs: (page = 0, size = 25) =>
    api.get<{ content: AuditLogItem[]; totalPages: number; totalElements: number }>(
      `/admin/audit-logs?page=${page}&size=${size}`
    ),

  // Employee
  getPendingKyc: () => api.get<{ id: number; customerId: string; firstName: string; lastName: string }[]>('/employees/kyc/pending'),
  verifyKyc: (id: number, data: { status: string; remarks?: string }) =>
    api.post(`/employees/kyc/${id}/verify`, data),
  processCash: (data: { accountNumber: string; amount: number; type: string; remarks?: string }) =>
    api.post('/employees/cash/teller-process', data),
};

export default api;
