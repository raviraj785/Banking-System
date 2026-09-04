import axios from 'axios';
import {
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

const api = axios.create({
  baseURL: '/api',
  headers: {
    'Content-Type': 'application/json',
  },
});

// Attach JWT access token
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('sbi_access_token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Auto-refresh token on 401
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    if (error.response?.status === 401 && !originalRequest._retry) {
      originalRequest._retry = true;
      const refreshToken = localStorage.getItem('sbi_refresh_token');
      if (refreshToken) {
        try {
          const res = await axios.post('/api/auth/refresh', { refreshToken });
          const newAccessToken = res.data.accessToken;
          localStorage.setItem('sbi_access_token', newAccessToken);
          originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
          return api(originalRequest);
        } catch (refreshErr) {
          localStorage.removeItem('sbi_access_token');
          localStorage.removeItem('sbi_refresh_token');
          localStorage.removeItem('sbi_user');
          if (window.location.pathname !== '/login') {
            window.location.href = '/login';
          }
        }
      } else {
        if (window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
      }
    }
    return Promise.reject(error);
  }
);

// Currency Formatter for Indian Rupee
export const formatINR = (amount: number | undefined | null): string => {
  if (amount === undefined || amount === null) return '₹0.00';
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 2,
  }).format(amount);
};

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
  }) => api.post('/transactions/transfer', data),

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
  }) => api.post<BillPayment>('/bills/pay', data),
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

  // Profile
  getProfile: () => api.get('/auth/me'),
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
  getPendingKyc: () => api.get<any[]>('/employees/kyc/pending'),
  verifyKyc: (id: number, data: { status: string; remarks?: string }) =>
    api.post(`/employees/kyc/${id}/verify`, data),
  processCash: (data: { accountNumber: string; amount: number; type: string; remarks?: string }) =>
    api.post('/employees/cash/teller-process', data),
};

export default api;
