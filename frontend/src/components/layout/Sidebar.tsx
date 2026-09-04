import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import {
  LayoutDashboard,
  Wallet,
  ArrowLeftRight,
  Users,
  History,
  FileText,
  Receipt,
  CreditCard,
  Bell,
  UserCheck,
  ShieldAlert,
  LogOut,
  X,
  Building
} from 'lucide-react';

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
}

export const Sidebar: React.FC<SidebarProps> = ({ isOpen, onClose }) => {
  const { user, isCustomer, isEmployee, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const customerNavItems = [
    { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { to: '/accounts', label: 'My Accounts', icon: Wallet },
    { to: '/transfer', label: 'Transfer Money', icon: ArrowLeftRight },
    { to: '/beneficiaries', label: 'Beneficiaries', icon: Users },
    { to: '/transactions', label: 'Transactions', icon: History },
    { to: '/statements', label: 'Bank Statements', icon: FileText },
    { to: '/bills', label: 'Bill Payments (BBPS)', icon: Receipt },
    { to: '/cards', label: 'Card Management', icon: CreditCard },
    { to: '/notifications', label: 'Notifications', icon: Bell },
    { to: '/profile', label: 'Profile & Security', icon: UserCheck },
  ];

  return (
    <>
      {/* Mobile Backdrop */}
      {isOpen && (
        <div
          onClick={onClose}
          className="fixed inset-0 z-40 bg-slate-900/60 backdrop-blur-sm md:hidden transition-opacity"
        />
      )}

      {/* Sidebar Container */}
      <aside
        className={`fixed md:sticky top-0 left-0 z-50 md:z-30 h-screen w-64 bg-slate-900 text-slate-300 flex flex-col border-r border-slate-800 transition-transform duration-300 ease-in-out ${
          isOpen ? 'translate-x-0' : '-translate-x-full md:translate-x-0'
        }`}
      >
        {/* Sidebar Header */}
        <div className="h-16 flex items-center justify-between px-6 border-b border-slate-800 bg-slate-950">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-full bg-sbi-700 flex items-center justify-center relative">
              <div className="w-3.5 h-3.5 rounded-full bg-white flex items-center justify-center relative">
                <div className="w-1 h-2 bg-sbi-700 absolute bottom-0"></div>
              </div>
            </div>
            <span className="font-bold text-white text-base tracking-wide">
              SBI INTERNET
            </span>
          </div>
          <button
            onClick={onClose}
            className="md:hidden p-1 rounded-lg text-slate-400 hover:text-white"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Navigation Items */}
        <div className="flex-1 overflow-y-auto px-3 py-4 space-y-1">
          {/* Customer Menu */}
          {isCustomer && (
            <>
              <div className="px-3 py-1.5 text-[10px] font-bold uppercase tracking-wider text-slate-500">
                Core Banking
              </div>
              {customerNavItems.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    onClick={() => onClose()}
                    className={({ isActive }) =>
                      `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-xs font-semibold transition-all ${
                        isActive
                          ? 'bg-sbi-800 text-white shadow-md shadow-sbi-900/50'
                          : 'text-slate-400 hover:text-slate-100 hover:bg-slate-800/60'
                      }`
                    }
                  >
                    <Icon className="w-4 h-4" />
                    <span>{item.label}</span>
                  </NavLink>
                );
              })}
            </>
          )}

          {/* Bank Employee Desk */}
          {(isEmployee || isAdmin) && (
            <>
              <div className="pt-4 px-3 py-1.5 text-[10px] font-bold uppercase tracking-wider text-amber-500">
                Branch Operations
              </div>
              <NavLink
                to="/employee"
                onClick={() => onClose()}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-xs font-semibold transition-all ${
                    isActive
                      ? 'bg-amber-600 text-white shadow-md shadow-amber-900/40'
                      : 'text-slate-400 hover:text-amber-200 hover:bg-slate-800/60'
                  }`
                }
              >
                <Building className="w-4 h-4" />
                <span>Staff Counter & KYC</span>
              </NavLink>
            </>
          )}

          {/* Admin Management */}
          {isAdmin && (
            <>
              <div className="pt-4 px-3 py-1.5 text-[10px] font-bold uppercase tracking-wider text-rose-500">
                Administration
              </div>
              <NavLink
                to="/admin"
                onClick={() => onClose()}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-xs font-semibold transition-all ${
                    isActive
                      ? 'bg-rose-700 text-white shadow-md shadow-rose-950/50'
                      : 'text-slate-400 hover:text-rose-200 hover:bg-slate-800/60'
                  }`
                }
              >
                <ShieldAlert className="w-4 h-4" />
                <span>Admin Portal & Audits</span>
              </NavLink>
            </>
          )}
        </div>

        {/* Sidebar Footer */}
        <div className="p-3 border-t border-slate-800 bg-slate-950/60">
          <div className="px-3 py-2 bg-slate-800/50 rounded-xl mb-2 flex items-center justify-between">
            <div>
              <p className="text-[11px] font-semibold text-slate-200 truncate max-w-[130px]">
                {user?.fullName || user?.username}
              </p>
              <p className="text-[10px] text-emerald-400 flex items-center gap-1 font-medium">
                <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse"></span>
                Secure Session Active
              </p>
            </div>
            <button
              onClick={handleLogout}
              className="p-1.5 rounded-lg text-slate-400 hover:text-rose-400 hover:bg-slate-800 transition-colors"
              title="Sign Out"
            >
              <LogOut className="w-4 h-4" />
            </button>
          </div>
          <div className="text-center text-[10px] text-slate-600">
            SBI Core Banking Platform v1.0
          </div>
        </div>
      </aside>
    </>
  );
};
