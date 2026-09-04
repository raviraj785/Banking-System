import React, { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useNotification } from '../context/NotificationContext';
import { bankingApi, formatINR } from '../services/api';
import { Account, AccountSummary, Transaction } from '../types';
import {
  Wallet,
  ArrowUpRight,
  ArrowDownLeft,
  ArrowLeftRight,
  Receipt,
  Users,
  CreditCard,
  FileText,
  Copy,
  Check,
  Eye,
  EyeOff,
  ShieldCheck,
  TrendingUp,
  RefreshCw,
  PlusCircle,
  Building2
} from 'lucide-react';
import {
  AreaChart,
  Area,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
  Cell
} from 'recharts';
import { Badge } from '../components/common/Badge';

export const Dashboard: React.FC = () => {
  const { user, accounts, selectedAccount, setSelectedAccount, refreshAccounts } = useAuth();
  const { showToast } = useNotification();
  const navigate = useNavigate();

  const [summary, setSummary] = useState<AccountSummary | null>(null);
  const [recentTxns, setRecentTxns] = useState<Transaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [copiedAcc, setCopiedAcc] = useState(false);
  const [showBalance, setShowBalance] = useState(true);

  const loadDashboardData = async () => {
    setLoading(true);
    try {
      const [sumRes, txnsRes] = await Promise.all([
        bankingApi.getAccountSummary(),
        bankingApi.getRecentTransactions(8),
      ]);
      setSummary(sumRes.data);
      setRecentTxns(txnsRes.data);
    } catch (err) {
      console.error('Failed to load dashboard data', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboardData();
  }, []);

  const handleCopyAccount = (accNo: string) => {
    navigator.clipboard.writeText(accNo);
    setCopiedAcc(true);
    showToast('info', `Account number ${accNo} copied to clipboard.`);
    setTimeout(() => setCopiedAcc(false), 2000);
  };

  // Mock chart data for dynamic cash flow visualization
  const cashFlowData = [
    { month: 'Apr', inflow: 140000, outflow: 42000 },
    { month: 'May', inflow: 145000, outflow: 58000 },
    { month: 'Jun', inflow: 145000, outflow: 39000 },
    { month: 'Jul', inflow: 150000, outflow: 48000 },
    { month: 'Aug', inflow: 150000, outflow: summary?.monthlyOutflow ? summary.monthlyOutflow : 41000 },
    { month: 'Sep', inflow: summary?.monthlyInflow ? summary.monthlyInflow : 150000, outflow: 24829 },
  ];

  const categoryData = [
    { category: 'Utilities', amount: 3629, color: '#0284c7' },
    { category: 'Transfers', amount: 20000, color: '#d97706' },
    { category: 'Investments', amount: 15000, color: '#059669' },
    { category: 'Groceries', amount: 8400, color: '#8b5cf6' },
    { category: 'Dining', amount: 4200, color: '#ec4899' },
  ];

  const activeAcc = selectedAccount || (accounts.length > 0 ? accounts[0] : null);

  return (
    <div className="space-y-6 pb-12 animate-fadeIn">
      {/* Welcome Banner */}
      <div className="bg-gradient-to-r from-sbi-900 via-sbi-800 to-sbi-700 rounded-3xl p-6 sm:p-8 text-white shadow-xl relative overflow-hidden">
        {/* Subtle background art */}
        <div className="absolute -right-10 -bottom-10 w-64 h-64 rounded-full bg-white/5 pointer-events-none"></div>
        <div className="absolute right-32 -top-12 w-48 h-48 rounded-full bg-amber-400/10 pointer-events-none"></div>

        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div>
            <div className="flex items-center gap-2 mb-2">
              <span className="px-2.5 py-0.5 rounded-full bg-amber-400/20 text-amber-300 text-xs font-bold uppercase tracking-wider border border-amber-400/30">
                Internet Banking Portal
              </span>
              <span className="text-xs text-slate-300 font-medium">
                CIF: {user?.customerId || 'CIF48291048'}
              </span>
            </div>
            <h1 className="text-2xl sm:text-3xl font-black tracking-tight">
              Welcome back, {user?.fullName || user?.username}!
            </h1>
            <p className="text-xs sm:text-sm text-slate-300 mt-1 max-w-xl">
              State Bank of India Corporate Core Banking • 24x7 IMPS, NEFT, RTGS & BBPS Services Active.
            </p>
          </div>

          {/* Quick Balance Preview Card */}
          <div className="bg-white/10 backdrop-blur-md rounded-2xl p-4 sm:p-5 border border-white/15 min-w-[260px]">
            <div className="flex items-center justify-between text-xs text-slate-300 mb-1">
              <span>Total Liquid Assets</span>
              <button
                onClick={() => setShowBalance(!showBalance)}
                className="text-slate-300 hover:text-white"
                title={showBalance ? 'Hide Balance' : 'Show Balance'}
              >
                {showBalance ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
              </button>
            </div>
            <div className="text-2xl sm:text-3xl font-black text-white tracking-tight">
              {showBalance ? formatINR(summary?.totalBalance || activeAcc?.balance) : '₹ ••••••••'}
            </div>
            <div className="text-[11px] text-emerald-300 font-medium mt-1 flex items-center gap-1">
              <span className="w-1.5 h-1.5 rounded-full bg-emerald-400"></span>
              Across {accounts.length} Active Accounts
            </div>
          </div>
        </div>
      </div>

      {/* Primary Account Cards Carousel / Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Account Details Card (Left 2 cols) */}
        <div className="lg:col-span-2 bg-white rounded-3xl p-6 border border-slate-200/80 shadow-card">
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center gap-2.5">
              <div className="p-2 rounded-xl bg-sbi-50 text-sbi-800 border border-sbi-100">
                <Wallet className="w-5 h-5" />
              </div>
              <div>
                <h2 className="text-base font-bold text-slate-900">Active Account Overview</h2>
                <p className="text-xs text-slate-500">
                  {activeAcc ? `${activeAcc.accountType} Account • ${activeAcc.branchName}` : 'Loading...'}
                </p>
              </div>
            </div>

            <button
              onClick={() => {
                refreshAccounts();
                loadDashboardData();
                showToast('info', 'Refreshing account balances and transactions...');
              }}
              className="p-2 rounded-xl text-slate-400 hover:text-slate-700 hover:bg-slate-100 transition-colors"
              title="Refresh Balances"
            >
              <RefreshCw className="w-4 h-4" />
            </button>
          </div>

          {activeAcc && (
            <div className="bg-gradient-to-br from-slate-900 via-sbi-950 to-sbi-900 text-white rounded-2xl p-6 shadow-xl relative overflow-hidden">
              <div className="absolute right-0 top-0 w-64 h-64 bg-sbi-700/20 rounded-full blur-3xl pointer-events-none"></div>

              <div className="flex items-center justify-between mb-6">
                <div>
                  <span className="text-[10px] uppercase font-bold tracking-widest text-amber-400">
                    State Bank of India
                  </span>
                  <p className="text-sm font-semibold text-slate-200">{activeAcc.accountType} Deposit</p>
                </div>
                <Badge status={activeAcc.status} />
              </div>

              {/* Balance */}
              <div className="mb-6">
                <p className="text-xs text-slate-400 font-medium mb-1">Available Cleared Balance</p>
                <div className="text-3xl sm:text-4xl font-black text-white tracking-tight">
                  {showBalance ? formatINR(activeAcc.balance) : '₹ •••••••••'}
                </div>
              </div>

              {/* Account Number & IFSC Grid */}
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-4 pt-4 border-t border-white/10 text-xs">
                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-semibold block">Account Number</span>
                  <div className="flex items-center gap-1.5 font-mono font-bold text-white mt-0.5">
                    <span>{activeAcc.accountNumber}</span>
                    <button
                      onClick={() => handleCopyAccount(activeAcc.accountNumber)}
                      className="text-slate-400 hover:text-amber-300"
                      title="Copy Account Number"
                    >
                      {copiedAcc ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
                    </button>
                  </div>
                </div>

                <div>
                  <span className="text-[10px] text-slate-400 uppercase font-semibold block">IFSC Code</span>
                  <span className="font-mono font-bold text-white mt-0.5 block">{activeAcc.ifscCode}</span>
                </div>

                <div className="col-span-2 sm:col-span-1">
                  <span className="text-[10px] text-slate-400 uppercase font-semibold block">Daily Transfer Limit</span>
                  <span className="font-semibold text-slate-200 mt-0.5 block">{formatINR(activeAcc.dailyTransferLimit)}</span>
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Quick Actions Panel (Right 1 col) */}
        <div className="bg-white rounded-3xl p-6 border border-slate-200/80 shadow-card flex flex-col justify-between">
          <div>
            <h2 className="text-base font-bold text-slate-900 mb-1">Quick Actions</h2>
            <p className="text-xs text-slate-500 mb-4">Instant payment & banking services</p>

            <div className="grid grid-cols-2 gap-2.5">
              <Link
                to="/transfer"
                className="p-3.5 rounded-2xl bg-sbi-50 hover:bg-sbi-100 text-sbi-900 border border-sbi-200/60 flex flex-col items-center text-center gap-2 transition-all hover:scale-[1.02]"
              >
                <div className="p-2 rounded-xl bg-sbi-800 text-white">
                  <ArrowLeftRight className="w-4 h-4" />
                </div>
                <span className="text-xs font-bold leading-tight">Transfer Money</span>
              </Link>

              <Link
                to="/beneficiaries"
                className="p-3.5 rounded-2xl bg-amber-50 hover:bg-amber-100 text-amber-900 border border-amber-200/60 flex flex-col items-center text-center gap-2 transition-all hover:scale-[1.02]"
              >
                <div className="p-2 rounded-xl bg-amber-600 text-white">
                  <Users className="w-4 h-4" />
                </div>
                <span className="text-xs font-bold leading-tight">Add Payee</span>
              </Link>

              <Link
                to="/bills"
                className="p-3.5 rounded-2xl bg-emerald-50 hover:bg-emerald-100 text-emerald-900 border border-emerald-200/60 flex flex-col items-center text-center gap-2 transition-all hover:scale-[1.02]"
              >
                <div className="p-2 rounded-xl bg-emerald-600 text-white">
                  <Receipt className="w-4 h-4" />
                </div>
                <span className="text-xs font-bold leading-tight">Pay Bills (BBPS)</span>
              </Link>

              <Link
                to="/statements"
                className="p-3.5 rounded-2xl bg-purple-50 hover:bg-purple-100 text-purple-900 border border-purple-200/60 flex flex-col items-center text-center gap-2 transition-all hover:scale-[1.02]"
              >
                <div className="p-2 rounded-xl bg-purple-600 text-white">
                  <FileText className="w-4 h-4" />
                </div>
                <span className="text-xs font-bold leading-tight">Statement</span>
              </Link>
            </div>
          </div>

          <div className="mt-4 pt-4 border-t border-slate-100">
            <Link
              to="/cards"
              className="flex items-center justify-between p-3 rounded-xl bg-slate-50 hover:bg-slate-100 border border-slate-200 text-xs font-semibold text-slate-700 transition-colors"
            >
              <div className="flex items-center gap-2">
                <CreditCard className="w-4 h-4 text-sbi-700" />
                <span>Debit Card & ATM Controls</span>
              </div>
              <ArrowUpRight className="w-4 h-4 text-slate-400" />
            </Link>
          </div>
        </div>
      </div>

      {/* Financial Charts Section */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Cash Inflow vs Outflow Trend (Area Chart) */}
        <div className="lg:col-span-2 bg-white rounded-3xl p-6 border border-slate-200/80 shadow-card">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h2 className="text-base font-bold text-slate-900">Cash Flow Activity</h2>
              <p className="text-xs text-slate-500">6-Month Monthly Inflow vs Outflow trends</p>
            </div>
            <div className="flex items-center gap-4 text-xs font-semibold">
              <div className="flex items-center gap-1.5 text-emerald-600">
                <span className="w-2.5 h-2.5 rounded-full bg-emerald-500"></span>
                <span>Credits (Inflow)</span>
              </div>
              <div className="flex items-center gap-1.5 text-rose-600">
                <span className="w-2.5 h-2.5 rounded-full bg-rose-500"></span>
                <span>Debits (Outflow)</span>
              </div>
            </div>
          </div>

          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={cashFlowData}>
                <defs>
                  <linearGradient id="colorInflow" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#10b981" stopOpacity={0.4} />
                    <stop offset="95%" stopColor="#10b981" stopOpacity={0.0} />
                  </linearGradient>
                  <linearGradient id="colorOutflow" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor="#f43f5e" stopOpacity={0.3} />
                    <stop offset="95%" stopColor="#f43f5e" stopOpacity={0.0} />
                  </linearGradient>
                </defs>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                <XAxis dataKey="month" tickLine={false} axisLine={false} tick={{ fontSize: 11, fill: '#64748b' }} />
                <YAxis tickLine={false} axisLine={false} tick={{ fontSize: 11, fill: '#64748b' }} tickFormatter={(v) => `₹${v / 1000}k`} />
                <Tooltip
                  formatter={(value: any) => [formatINR(Number(value)), '']}
                  contentStyle={{ backgroundColor: '#0f172a', borderRadius: '12px', color: '#fff', fontSize: '12px', border: 'none' }}
                />
                <Area type="monotone" dataKey="inflow" stroke="#10b981" strokeWidth={2.5} fillOpacity={1} fill="url(#colorInflow)" name="Inflow" />
                <Area type="monotone" dataKey="outflow" stroke="#f43f5e" strokeWidth={2} fillOpacity={1} fill="url(#colorOutflow)" name="Outflow" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        {/* Spending by Category (Bar Chart) */}
        <div className="bg-white rounded-3xl p-6 border border-slate-200/80 shadow-card flex flex-col justify-between">
          <div>
            <h2 className="text-base font-bold text-slate-900 mb-1">Expenditure Breakdown</h2>
            <p className="text-xs text-slate-500 mb-4">Category distribution for current cycle</p>

            <div className="h-56 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={categoryData} layout="vertical" margin={{ left: 10, right: 10 }}>
                  <XAxis type="number" hide />
                  <YAxis dataKey="category" type="category" tickLine={false} axisLine={false} tick={{ fontSize: 11, fill: '#475569', fontWeight: 600 }} />
                  <Tooltip
                    formatter={(v: any) => [formatINR(Number(v)), 'Spent']}
                    contentStyle={{ backgroundColor: '#0f172a', borderRadius: '12px', color: '#fff', fontSize: '12px', border: 'none' }}
                  />
                  <Bar dataKey="amount" radius={[0, 8, 8, 0]}>
                    {categoryData.map((entry, index) => (
                      <Cell key={`cell-${index}`} fill={entry.color} />
                    ))}
                  </Bar>
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>

          <div className="pt-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
            <span>Highest Expense</span>
            <span className="font-bold text-slate-800">Transfers (₹20,000)</span>
          </div>
        </div>
      </div>

      {/* Recent Transactions Feed */}
      <div className="bg-white rounded-3xl p-6 border border-slate-200/80 shadow-card">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="text-base font-bold text-slate-900">Recent Transactions</h2>
            <p className="text-xs text-slate-500">Latest debits and credits on your accounts</p>
          </div>
          <Link
            to="/transactions"
            className="text-xs font-bold text-sbi-700 hover:text-sbi-900 flex items-center gap-1"
          >
            <span>View All Transactions</span>
            <ArrowUpRight className="w-3.5 h-3.5" />
          </Link>
        </div>

        {recentTxns.length === 0 ? (
          <div className="text-center py-12 text-slate-400 text-xs">
            No transactions found for this account.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-slate-100 text-slate-400 font-semibold uppercase tracking-wider text-[10px]">
                  <th className="pb-3 pl-2">Type</th>
                  <th className="pb-3">Description & Beneficiary</th>
                  <th className="pb-3">Reference (UTR)</th>
                  <th className="pb-3">Date & Time</th>
                  <th className="pb-3 text-right">Amount</th>
                  <th className="pb-3 pr-2 text-right">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {recentTxns.map((t) => (
                  <tr key={t.id} className="hover:bg-slate-50/80 transition-colors">
                    <td className="py-3.5 pl-2">
                      <div
                        className={`w-8 h-8 rounded-xl flex items-center justify-center ${
                          t.isCredit ? 'bg-emerald-50 text-emerald-600' : 'bg-rose-50 text-rose-600'
                        }`}
                      >
                        {t.isCredit ? <ArrowDownLeft className="w-4 h-4" /> : <ArrowUpRight className="w-4 h-4" />}
                      </div>
                    </td>
                    <td className="py-3.5">
                      <div className="font-bold text-slate-900">{t.description}</div>
                      {t.beneficiaryName && (
                        <div className="text-[11px] text-slate-500">Beneficiary: {t.beneficiaryName}</div>
                      )}
                    </td>
                    <td className="py-3.5 font-mono text-slate-600">
                      {t.referenceNumber || t.transactionId}
                    </td>
                    <td className="py-3.5 text-slate-500">
                      {new Date(t.createdAt).toLocaleDateString('en-IN', {
                        day: '2-digit',
                        month: 'short',
                        hour: '2-digit',
                        minute: '2-digit',
                      })}
                    </td>
                    <td className={`py-3.5 text-right font-bold text-sm ${t.isCredit ? 'text-emerald-600' : 'text-rose-600'}`}>
                      {t.isCredit ? '+' : '-'}{formatINR(t.amount)}
                    </td>
                    <td className="py-3.5 pr-2 text-right">
                      <Badge status={t.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
