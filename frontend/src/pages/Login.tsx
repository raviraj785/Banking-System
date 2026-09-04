import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useNotification } from '../context/NotificationContext';
import {
  Lock,
  User,
  ShieldCheck,
  Eye,
  EyeOff,
  Building2,
  KeyRound,
  ArrowRight,
  Sparkles,
  HelpCircle
} from 'lucide-react';
import { Modal } from '../components/common/Modal';

export const Login: React.FC = () => {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [captchaInput, setCaptchaInput] = useState('');
  const [captchaCode, setCaptchaCode] = useState('7492');
  const [loading, setLoading] = useState(false);
  const [forgotModalOpen, setForgotModalOpen] = useState(false);

  const { login } = useAuth();
  const { showToast } = useNotification();
  const navigate = useNavigate();

  const handleRefreshCaptcha = () => {
    const random = Math.floor(1000 + Math.random() * 9000).toString();
    setCaptchaCode(random);
  };

  const handleDemoFill = (u: string, p: string, roleName: string) => {
    setUsername(u);
    setPassword(p);
    setCaptchaInput(captchaCode);
    showToast('info', `Loaded demo credentials for ${roleName}. Click "Secure Login" to proceed.`, 'Demo Auto-fill');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!username.trim() || !password) {
      showToast('error', 'Please enter your username and password.', 'Validation Error');
      return;
    }
    if (captchaInput.trim() !== captchaCode) {
      showToast('error', 'Invalid security code. Please match the displayed 4-digit code.', 'CAPTCHA Error');
      handleRefreshCaptcha();
      return;
    }

    setLoading(true);
    try {
      await login(username, password);
      showToast('success', 'Authentication successful. Welcome back to State Bank of India.', 'Login Success');
      navigate('/dashboard');
    } catch (err: any) {
      const errorMsg = err.response?.data?.message || 'Invalid username or password. Please verify your credentials.';
      showToast('error', errorMsg, 'Access Denied');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-900 via-sbi-950 to-sbi-900 flex flex-col justify-between py-8 px-4 sm:px-6 lg:px-8">
      {/* Top Bank Header */}
      <div className="max-w-md w-full mx-auto flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-white flex items-center justify-center relative shadow-lg">
            <div className="w-5 h-5 rounded-full bg-sbi-800 flex items-center justify-center relative">
              <div className="w-1.5 h-3 bg-white absolute bottom-0"></div>
            </div>
          </div>
          <div>
            <h1 className="text-lg font-black text-white tracking-tight">STATE BANK OF INDIA</h1>
            <p className="text-[10px] text-amber-400 font-semibold tracking-wider uppercase">
              The Banker to Every Indian
            </p>
          </div>
        </div>

        <div className="flex items-center gap-1.5 text-xs text-emerald-400 bg-emerald-950/60 px-3 py-1 rounded-full border border-emerald-800/60">
          <ShieldCheck className="w-4 h-4 text-emerald-400" />
          <span className="font-semibold">256-Bit SSL</span>
        </div>
      </div>

      {/* Main Login Card */}
      <div className="max-w-md w-full mx-auto bg-white/95 backdrop-blur-xl rounded-3xl shadow-2xl border border-white/20 p-8 my-6">
        <div className="mb-6">
          <h2 className="text-2xl font-extrabold text-slate-900 tracking-tight">Internet Banking Login</h2>
          <p className="text-xs text-slate-500 mt-1">
            Access your personal, corporate, or branch portal securely.
          </p>
        </div>

        {/* Demo Credentials Quick Switcher */}
        <div className="mb-6 p-3 bg-sbi-50/80 rounded-2xl border border-sbi-100">
          <div className="flex items-center gap-1.5 text-xs font-bold text-sbi-900 mb-2">
            <Sparkles className="w-3.5 h-3.5 text-amber-600" />
            <span>Select Demo Account for Instant Login:</span>
          </div>
          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={() => handleDemoFill('rahul.sharma', 'Password@123', 'Customer (Rahul - ₹1.8L)')}
              className="px-2.5 py-1.5 bg-white hover:bg-sbi-100/60 border border-sbi-200 rounded-xl text-left text-[11px] font-semibold text-slate-800 transition-colors shadow-sm"
            >
              <span className="block text-sbi-700 font-bold">Rahul Sharma</span>
              <span className="text-[10px] text-slate-500">Customer (Primary)</span>
            </button>
            <button
              type="button"
              onClick={() => handleDemoFill('priya.patel', 'Password@123', 'Customer (Priya - ₹97K)')}
              className="px-2.5 py-1.5 bg-white hover:bg-sbi-100/60 border border-sbi-200 rounded-xl text-left text-[11px] font-semibold text-slate-800 transition-colors shadow-sm"
            >
              <span className="block text-sbi-700 font-bold">Priya Patel</span>
              <span className="text-[10px] text-slate-500">Customer (Payee)</span>
            </button>
            <button
              type="button"
              onClick={() => handleDemoFill('employee1', 'Employee@123', 'Branch Officer')}
              className="px-2.5 py-1.5 bg-white hover:bg-amber-50 border border-amber-200 rounded-xl text-left text-[11px] font-semibold text-slate-800 transition-colors shadow-sm"
            >
              <span className="block text-amber-700 font-bold">Bank Staff</span>
              <span className="text-[10px] text-slate-500">KYC & Cashier Desk</span>
            </button>
            <button
              type="button"
              onClick={() => handleDemoFill('admin', 'Admin@123', 'System Administrator')}
              className="px-2.5 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 rounded-xl text-left text-[11px] font-semibold text-slate-800 transition-colors shadow-sm"
            >
              <span className="block text-rose-700 font-bold">Bank Admin</span>
              <span className="text-[10px] text-slate-500">Full System Control</span>
            </button>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          {/* Username */}
          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
              Username or Customer ID (CIF)
            </label>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                <User className="w-4 h-4" />
              </div>
              <input
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="e.g. rahul.sharma"
                required
                className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-300 focus:border-sbi-700 focus:ring-2 focus:ring-sbi-100 text-sm text-slate-900 transition-all outline-none"
              />
            </div>
          </div>

          {/* Password */}
          <div>
            <div className="flex items-center justify-between mb-1.5">
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider">
                Login Password
              </label>
              <button
                type="button"
                onClick={() => setForgotModalOpen(true)}
                className="text-xs text-sbi-700 hover:text-sbi-900 font-medium"
              >
                Forgot Password?
              </button>
            </div>
            <div className="relative">
              <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                <Lock className="w-4 h-4" />
              </div>
              <input
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••••••"
                required
                className="w-full pl-10 pr-10 py-2.5 rounded-xl border border-slate-300 focus:border-sbi-700 focus:ring-2 focus:ring-sbi-100 text-sm text-slate-900 transition-all outline-none"
              />
              <button
                type="button"
                onClick={() => setShowPassword(!showPassword)}
                className="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-600"
              >
                {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
              </button>
            </div>
          </div>

          {/* Security CAPTCHA */}
          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
              Security Verification Code
            </label>
            <div className="flex gap-3">
              <div className="relative flex-1">
                <input
                  type="text"
                  maxLength={4}
                  value={captchaInput}
                  onChange={(e) => setCaptchaInput(e.target.value)}
                  placeholder="Enter code"
                  required
                  className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 focus:border-sbi-700 focus:ring-2 focus:ring-sbi-100 text-sm font-mono tracking-widest text-slate-900 outline-none"
                />
              </div>
              <div
                onClick={handleRefreshCaptcha}
                className="w-24 bg-slate-100 border border-slate-300 rounded-xl flex items-center justify-center cursor-pointer select-none font-mono text-base font-extrabold tracking-wider text-slate-700 line-through decoration-slate-400 hover:bg-slate-200 transition-colors"
                title="Click to refresh CAPTCHA"
              >
                {captchaCode}
              </div>
            </div>
          </div>

          {/* Submit Button */}
          <button
            type="submit"
            disabled={loading}
            className="w-full py-3 px-4 rounded-xl bg-sbi-800 hover:bg-sbi-900 text-white font-bold text-sm shadow-lg shadow-sbi-800/30 hover:shadow-xl transition-all duration-200 flex items-center justify-center gap-2 mt-2 disabled:opacity-70"
          >
            {loading ? (
              <span className="inline-block w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin"></span>
            ) : (
              <>
                <KeyRound className="w-4 h-4" />
                <span>Secure Internet Banking Login</span>
                <ArrowRight className="w-4 h-4" />
              </>
            )}
          </button>
        </form>

        {/* Register Link */}
        <div className="mt-6 pt-4 border-t border-slate-100 text-center">
          <p className="text-xs text-slate-600">
            Don't have an online banking account?{' '}
            <Link to="/register" className="font-bold text-sbi-700 hover:text-sbi-900 underline ml-1">
              Open New Account (Instant KYC)
            </Link>
          </p>
        </div>
      </div>

      {/* Security Advisory Footer */}
      <div className="max-w-md w-full mx-auto text-center text-[11px] text-slate-400 space-y-1">
        <p className="flex items-center justify-center gap-1">
          <ShieldCheck className="w-3.5 h-3.5 text-emerald-400" />
          State Bank of India never asks for your PIN, OTP, or CVV over phone or email.
        </p>
        <p>© 2026 State Bank of India. All Rights Reserved.</p>
      </div>

      {/* Forgot Password Modal */}
      <Modal
        isOpen={forgotModalOpen}
        onClose={() => setForgotModalOpen(false)}
        title="Reset Internet Banking Password"
      >
        <div className="space-y-4">
          <div className="p-3 bg-amber-50 rounded-xl border border-amber-200 text-xs text-amber-900">
            For security reasons, password resets require your registered Mobile Number and Account CIF.
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Customer CIF ID</label>
            <input
              type="text"
              placeholder="e.g. CIF48291048"
              className="w-full px-3.5 py-2 rounded-lg border border-slate-300 text-xs"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Registered Mobile Number</label>
            <input
              type="tel"
              placeholder="10-digit mobile number"
              className="w-full px-3.5 py-2 rounded-lg border border-slate-300 text-xs"
            />
          </div>
          <button
            onClick={() => {
              showToast('info', 'OTP sent to your registered mobile number for demo reset.', 'Password Reset Initiated');
              setForgotModalOpen(false);
            }}
            className="w-full py-2.5 bg-sbi-800 text-white text-xs font-bold rounded-xl"
          >
            Send Verification OTP
          </button>
        </div>
      </Modal>
    </div>
  );
};
