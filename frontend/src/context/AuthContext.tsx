import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import type { Account, User } from '../types';
import { bankingApi, clearSession, errorMessage, startSession } from '../services/api';

interface AuthContextType {
  user: User | null;
  accounts: Account[];
  selectedAccount: Account | null;
  setSelectedAccount: (account: Account | null) => void;
  isAuthenticated: boolean;
  login: (username: string, password: string) => Promise<void>;
  register: (data: Record<string, FormDataEntryValue>) => Promise<void>;
  logout: () => Promise<void>;
  refreshAccounts: () => Promise<void>;
  isCustomer: boolean;
  isEmployee: boolean;
  isAdmin: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [selectedAccount, setSelectedAccount] = useState<Account | null>(null);

  function resetUser() {
    setUser(null);
    setAccounts([]);
    setSelectedAccount(null);
  }

  useEffect(() => {
    ['sbi_access_token', 'sbi_refresh_token', 'sbi_user'].forEach(key => window.localStorage.removeItem(key));
    window.addEventListener('alder:session-ended', resetUser);
    return () => window.removeEventListener('alder:session-ended', resetUser);
  }, []);

  async function completeSignIn(path: 'login' | 'register', data: object) {
    await startSession(path, data);
    try {
      const profile = (await bankingApi.getProfile()).data;
      const nextAccounts = profile.role === 'ROLE_CUSTOMER' ? (await bankingApi.getMyAccounts()).data : [];
      setUser(profile);
      setAccounts(nextAccounts);
      setSelectedAccount(nextAccounts[0] ?? null);
    } catch (error) {
      clearSession();
      throw error;
    }
  }

  async function logout() {
    try {
      await bankingApi.logout();
    } catch (error) {
      window.alert(errorMessage(error));
    } finally {
      clearSession();
    }
  }

  async function refreshAccounts() {
    if (user?.role !== 'ROLE_CUSTOMER') return;
    const nextAccounts = (await bankingApi.getMyAccounts()).data;
    setAccounts(nextAccounts);
    setSelectedAccount(current => nextAccounts.find(account => account.id === current?.id) ?? nextAccounts[0] ?? null);
  }

  return <AuthContext.Provider value={{
    user, accounts, selectedAccount, setSelectedAccount,
    isAuthenticated: Boolean(user),
    login: (username, password) => completeSignIn('login', { username, password }),
    register: data => completeSignIn('register', data),
    logout, refreshAccounts,
    isCustomer: user?.role === 'ROLE_CUSTOMER',
    isEmployee: user?.role === 'ROLE_BANK_EMPLOYEE',
    isAdmin: user?.role === 'ROLE_ADMIN',
  }}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('AuthProvider is required');
  return context;
}
