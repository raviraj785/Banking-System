import React, { createContext, useContext, useState, useEffect } from 'react';
import axios from 'axios';
import { Account, User } from '../types';
import { bankingApi } from '../services/api';

interface AuthContextType {
  user: User | null;
  accounts: Account[];
  selectedAccount: Account | null;
  setSelectedAccount: (account: Account | null) => void;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (username: string, password: string) => Promise<void>;
  register: (data: any) => Promise<void>;
  logout: () => void;
  refreshAccounts: () => Promise<void>;
  isCustomer: boolean;
  isEmployee: boolean;
  isAdmin: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [selectedAccount, setSelectedAccount] = useState<Account | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const fetchUserData = async () => {
    try {
      const profileRes = await bankingApi.getProfile();
      const profile = profileRes.data;

      const currentUser: User = {
        id: profile.id,
        username: profile.username,
        email: profile.email,
        phone: profile.phone,
        role: profile.role,
        customerId: profile.customerId,
        fullName: profile.fullName,
      };
      setUser(currentUser);

      if (currentUser.role === 'ROLE_CUSTOMER') {
        const accRes = await bankingApi.getMyAccounts();
        setAccounts(accRes.data);
        if (accRes.data.length > 0) {
          setSelectedAccount(accRes.data[0]);
        }
      }
    } catch (err) {
      console.error('Failed to load user profile on boot', err);
      logout();
    } finally {
      setIsLoading(false);
    }
  };

  useEffect(() => {
    const token = localStorage.getItem('sbi_access_token');
    if (token) {
      fetchUserData();
    } else {
      setIsLoading(false);
    }
  }, []);

  const login = async (username: string, password: string) => {
    setIsLoading(true);
    try {
      const res = await axios.post('/api/auth/login', { username, password });
      const data = res.data;

      localStorage.setItem('sbi_access_token', data.accessToken);
      localStorage.setItem('sbi_refresh_token', data.refreshToken);

      const currentUser: User = {
        id: 0,
        username: data.username,
        email: data.email,
        phone: '',
        role: data.role,
        customerId: data.customerId,
        fullName: data.fullName,
      };
      setUser(currentUser);

      if (data.accounts && data.accounts.length > 0) {
        setAccounts(data.accounts);
        setSelectedAccount(data.accounts[0]);
      } else if (data.role === 'ROLE_CUSTOMER') {
        const accRes = await bankingApi.getMyAccounts();
        setAccounts(accRes.data);
        if (accRes.data.length > 0) {
          setSelectedAccount(accRes.data[0]);
        }
      }
    } finally {
      setIsLoading(false);
    }
  };

  const register = async (registerData: any) => {
    setIsLoading(true);
    try {
      const res = await axios.post('/api/auth/register', registerData);
      const data = res.data;

      localStorage.setItem('sbi_access_token', data.accessToken);
      localStorage.setItem('sbi_refresh_token', data.refreshToken);

      const currentUser: User = {
        id: 0,
        username: data.username,
        email: data.email,
        phone: registerData.phone,
        role: data.role,
        customerId: data.customerId,
        fullName: data.fullName,
      };
      setUser(currentUser);

      if (data.accounts && data.accounts.length > 0) {
        setAccounts(data.accounts);
        setSelectedAccount(data.accounts[0]);
      }
    } finally {
      setIsLoading(false);
    }
  };

  const logout = () => {
    localStorage.removeItem('sbi_access_token');
    localStorage.removeItem('sbi_refresh_token');
    setUser(null);
    setAccounts([]);
    setSelectedAccount(null);
  };

  const refreshAccounts = async () => {
    if (user?.role === 'ROLE_CUSTOMER') {
      try {
        const res = await bankingApi.getMyAccounts();
        setAccounts(res.data);
        if (res.data.length > 0) {
          // Keep current selected account updated
          const currentId = selectedAccount?.id;
          const updated = res.data.find(a => a.id === currentId) || res.data[0];
          setSelectedAccount(updated);
        }
      } catch (e) {
        console.error('Error refreshing accounts', e);
      }
    }
  };

  const isCustomer = user?.role === 'ROLE_CUSTOMER';
  const isEmployee = user?.role === 'ROLE_BANK_EMPLOYEE';
  const isAdmin = user?.role === 'ROLE_ADMIN';

  return (
    <AuthContext.Provider
      value={{
        user,
        accounts,
        selectedAccount,
        setSelectedAccount,
        isAuthenticated: !!user,
        isLoading,
        login,
        register,
        logout,
        refreshAccounts,
        isCustomer,
        isEmployee,
        isAdmin,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
