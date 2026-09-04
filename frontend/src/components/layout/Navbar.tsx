import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useNotification } from '../../context/NotificationContext';
import {
  Bell,
  LogOut,
  ShieldCheck,
  User as UserIcon,
  ChevronDown,
  Menu,
  X,
  CreditCard,
  Building2
} from 'lucide-react';
import { formatINR } from '../../services/api';

interface NavbarProps {
  onToggleSidebar?: () => void;
}

export const Navbar: React.FC<NavbarProps> = ({ onToggleSidebar }) => {
  const { user, accounts, selectedAccount, setSelectedAccount, logout, isCustomer, isEmployee, isAdmin } = useAuth();
  const { unreadCount } = useNotification();
  const navigate = useNavigate();
  const [profileDropdownOpen, setProfileDropdownOpen] = useState(false);
  const [accountDropdownOpen, setAccountDropdownOpen] = useState(false);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <header className="sticky top-0 z-40 bg-white/95 backdrop-blur-md border-b border-slate-200/80 shadow-sm">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16">
          {/* Left: Mobile Toggle & Brand */}
          <div className="flex items-center gap-3">
            <button
              onClick={onToggleSidebar}
              className="md:hidden p-2 rounded-lg text-slate-600 hover:bg-slate-100 focus:outline-none"
              aria-label="Toggle navigation"
            >
              <Menu className="w-6 h-6" />
            </button>

            <Link to="/dashboard" className="flex items-center gap-3 group">
              {/* SBI Blue Circle Logo with Keyhole symbol */}
              <div className="w-10 h-10 rounded-full bg-sbi-800 flex items-center justify-center relative shadow-md shadow-sbi-800/20 group-hover:scale-105 transition-transform">
                <div className="w-4 h-4 rounded-full bg-white flex items-center justify-center relative">
                  <div className="w-1.5 h-3 bg-sbi-800 absolute bottom-0"></div>
                </div>
              </div>
              <div className="flex flex-col">
                <span className="font-extrabold text-sbi-900 text-lg leading-tight tracking-tight">
                  State Bank of India
                </span>
                <span className="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">
                  Enterprise Internet Banking
                </span>
              </div>
            </Link>
          </div>

          {/* Center: Account Selector (for Customers with multiple accounts) */}
          {isCustomer && accounts.length > 0 && selectedAccount && (
            <div className="hidden lg:flex items-center">
              <div className="relative">
                <button
                  onClick={() => setAccountDropdownOpen(!accountDropdownOpen)}
                  className="flex items-center gap-3 px-3.5 py-1.5 rounded-xl border border-slate-200 bg-slate-50/80 hover:bg-slate-100 text-left transition-colors"
                >
                  <Building2 className="w-4 h-4 text-sbi-700" />
                  <div>
                    <div className="text-[11px] text-slate-500 font-medium leading-none">
                      {selectedAccount.accountType} A/C: ••••{selectedAccount.accountNumber.slice(-4)}
                    </div>
                    <div className="text-xs font-bold text-slate-800 leading-tight">
                      {formatINR(selectedAccount.balance)}
                    </div>
                  </div>
                  <ChevronDown className="w-3.5 h-3.5 text-slate-400 ml-1" />
                </button>

                {accountDropdownOpen && (
                  <div className="absolute top-full mt-2 w-64 bg-white rounded-xl shadow-xl border border-slate-200 py-1.5 z-50 animate-fadeIn">
                    <div className="px-3 py-1 text-[11px] font-semibold text-slate-400 uppercase tracking-wider">
                      Switch Active Account
                    </div>
                    {accounts.map((acc) => (
                      <button
                        key={acc.id}
                        onClick={() => {
                          setSelectedAccount(acc);
                          setAccountDropdownOpen(false);
                        }}
                        className={`w-full text-left px-3 py-2 flex items-center justify-between hover:bg-slate-50 text-xs ${
                          selectedAccount.id === acc.id ? 'bg-sbi-50 text-sbi-800 font-semibold' : 'text-slate-700'
                        }`}
                      >
                        <div>
                          <div>{acc.accountType} A/C</div>
                          <div className="text-[11px] text-slate-500">{acc.accountNumber}</div>
                        </div>
                        <div className="font-bold text-slate-900">{formatINR(acc.balance)}</div>
                      </button>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {/* Right: Security Badge, Notifications & Profile */}
          <div className="flex items-center gap-2 sm:gap-3">
            {/* Encryption Indicator */}
            <div className="hidden sm:flex items-center gap-1.5 px-2.5 py-1 bg-emerald-50 text-emerald-700 text-xs font-medium rounded-full border border-emerald-200/60">
              <ShieldCheck className="w-3.5 h-3.5 text-emerald-600" />
              <span>256-Bit SSL</span>
            </div>

            {/* Notification Bell */}
            <Link
              to="/notifications"
              className="relative p-2 rounded-xl text-slate-600 hover:text-sbi-800 hover:bg-slate-100 transition-colors"
              title="Notifications"
            >
              <Bell className="w-5 h-5" />
              {unreadCount > 0 && (
                <span className="absolute top-1 right-1 w-4 h-4 bg-rose-500 text-white text-[10px] font-bold rounded-full flex items-center justify-center animate-pulse">
                  {unreadCount > 9 ? '9+' : unreadCount}
                </span>
              )}
            </Link>

            {/* User Profile / Menu */}
            <div className="relative">
              <button
                onClick={() => setProfileDropdownOpen(!profileDropdownOpen)}
                className="flex items-center gap-2 p-1.5 rounded-xl hover:bg-slate-100 text-slate-700 transition-colors"
              >
                <div className="w-8 h-8 rounded-lg bg-sbi-100 text-sbi-800 font-bold flex items-center justify-center text-sm border border-sbi-200">
                  {user?.fullName ? user.fullName[0] : (user?.username?.[0] || 'U').toUpperCase()}
                </div>
                <div className="hidden md:block text-left">
                  <div className="text-xs font-bold text-slate-800 leading-tight">
                    {user?.fullName || user?.username}
                  </div>
                  <div className="text-[10px] text-slate-500 font-medium">
                    {isAdmin ? 'System Administrator' : isEmployee ? 'Branch Officer' : `CIF: ${user?.customerId || 'Verified'}`}
                  </div>
                </div>
                <ChevronDown className="w-3.5 h-3.5 text-slate-400" />
              </button>

              {profileDropdownOpen && (
                <div className="absolute right-0 top-full mt-2 w-56 bg-white rounded-xl shadow-xl border border-slate-200 py-1 z-50 animate-fadeIn">
                  <div className="px-4 py-2 border-b border-slate-100">
                    <p className="text-xs font-semibold text-slate-900">{user?.fullName || user?.username}</p>
                    <p className="text-[11px] text-slate-500 truncate">{user?.email}</p>
                    <span className="inline-block mt-1 px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-sbi-100 text-sbi-800">
                      {user?.role.replace('ROLE_', '')}
                    </span>
                  </div>

                  <Link
                    to="/profile"
                    onClick={() => setProfileDropdownOpen(false)}
                    className="flex items-center gap-2.5 px-4 py-2 text-xs text-slate-700 hover:bg-slate-50 transition-colors"
                  >
                    <UserIcon className="w-4 h-4 text-slate-500" />
                    <span>Customer Profile & KYC</span>
                  </Link>

                  {isCustomer && (
                    <Link
                      to="/cards"
                      onClick={() => setProfileDropdownOpen(false)}
                      className="flex items-center gap-2.5 px-4 py-2 text-xs text-slate-700 hover:bg-slate-50 transition-colors"
                    >
                      <CreditCard className="w-4 h-4 text-slate-500" />
                      <span>Manage Debit & Credit Cards</span>
                    </Link>
                  )}

                  <div className="border-t border-slate-100 my-1"></div>

                  <button
                    onClick={handleLogout}
                    className="w-full flex items-center gap-2.5 px-4 py-2 text-xs text-rose-600 hover:bg-rose-50 transition-colors"
                  >
                    <LogOut className="w-4 h-4 text-rose-500" />
                    <span>Secure Sign Out</span>
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </header>
  );
};
