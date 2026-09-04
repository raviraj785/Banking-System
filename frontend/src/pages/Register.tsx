import React, { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useNotification } from '../context/NotificationContext';
import {
  ShieldCheck,
  CheckCircle2,
  ArrowRight,
  ArrowLeft,
  User,
  CreditCard,
  Building,
  Check,
  Building2,
  Sparkles
} from 'lucide-react';

export const Register: React.FC = () => {
  const [step, setStep] = useState(1);
  const [loading, setLoading] = useState(false);

  // Form State
  const [formData, setFormData] = useState({
    username: '',
    email: '',
    phone: '',
    password: '',
    confirmPassword: '',
    firstName: '',
    lastName: '',
    panNumber: '',
    aadhaarNumber: '',
    dateOfBirth: '1995-06-15',
    gender: 'MALE',
    address: '',
    city: 'New Delhi',
    state: 'Delhi',
    postalCode: '110001',
    occupation: 'Salaried Professional',
    annualIncome: '₹12,00,000',
    initialDeposit: 5000,
    accountType: 'SAVINGS',
    branchIfsc: 'SBIN0001234',
  });

  const { register } = useAuth();
  const { showToast } = useNotification();
  const navigate = useNavigate();

  const handleChange = (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleNextStep = () => {
    if (step === 1) {
      if (!formData.username || !formData.email || !formData.phone || !formData.password) {
        showToast('error', 'Please fill in all account credentials.', 'Validation Error');
        return;
      }
      if (formData.password !== formData.confirmPassword) {
        showToast('error', 'Passwords do not match.', 'Validation Error');
        return;
      }
      if (formData.password.length < 8) {
        showToast('error', 'Password must be at least 8 characters long.', 'Validation Error');
        return;
      }
    } else if (step === 2) {
      if (!formData.firstName || !formData.lastName || !formData.panNumber || !formData.aadhaarNumber) {
        showToast('error', 'Please fill in all KYC details.', 'Validation Error');
        return;
      }
      if (formData.aadhaarNumber.length !== 12) {
        showToast('error', 'Aadhaar must be exactly 12 digits.', 'Validation Error');
        return;
      }
    }
    setStep((prev) => prev + 1);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formData.address || !formData.city) {
      showToast('error', 'Please provide your address and city.', 'Validation Error');
      return;
    }

    setLoading(true);
    try {
      await register({
        username: formData.username,
        email: formData.email,
        phone: formData.phone,
        password: formData.password,
        firstName: formData.firstName,
        lastName: formData.lastName,
        panNumber: formData.panNumber.toUpperCase(),
        aadhaarNumber: formData.aadhaarNumber,
        dateOfBirth: formData.dateOfBirth,
        gender: formData.gender,
        address: formData.address,
        city: formData.city,
        state: formData.state,
        postalCode: formData.postalCode,
        occupation: formData.occupation,
        annualIncome: formData.annualIncome,
        initialDeposit: Number(formData.initialDeposit),
        accountType: formData.accountType,
        branchIfsc: formData.branchIfsc,
      });

      showToast(
        'success',
        'Your State Bank of India account has been created instantly! Welcome aboard.',
        'Account Opened'
      );
      navigate('/dashboard');
    } catch (err: any) {
      const msg = err.response?.data?.message || 'Failed to open account. Please check your information.';
      showToast('error', msg, 'Registration Failed');
    } finally {
      setLoading(false);
    }
  };

  const fillSampleData = () => {
    const randomSuffix = Math.floor(1000 + Math.random() * 9000);
    setFormData({
      username: `ananya.sen_${randomSuffix}`,
      email: `ananya${randomSuffix}@example.com`,
      phone: `9830${Math.floor(100000 + Math.random() * 900000)}`,
      password: 'Password@123',
      confirmPassword: 'Password@123',
      firstName: 'Ananya',
      lastName: 'Sen',
      panNumber: 'BNVPS8492K',
      aadhaarNumber: '891029384912',
      dateOfBirth: '1996-03-21',
      gender: 'FEMALE',
      address: 'Tower 4, Silver Springs, Salt Lake Sector 5',
      city: 'Kolkata',
      state: 'West Bengal',
      postalCode: '700091',
      occupation: 'IT Consultant',
      annualIncome: '₹15,00,000',
      initialDeposit: 10000,
      accountType: 'SAVINGS',
      branchIfsc: 'SBIN0001234',
    });
    showToast('info', 'Sample Indian KYC profile loaded. You can proceed with the steps.', 'Sample Data');
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-900 via-sbi-950 to-sbi-900 py-10 px-4 sm:px-6 lg:px-8">
      <div className="max-w-2xl mx-auto">
        {/* Header */}
        <div className="flex items-center justify-between mb-8">
          <Link to="/login" className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-white flex items-center justify-center relative shadow-lg">
              <div className="w-5 h-5 rounded-full bg-sbi-800 flex items-center justify-center relative">
                <div className="w-1.5 h-3 bg-white absolute bottom-0"></div>
              </div>
            </div>
            <div>
              <span className="font-extrabold text-white text-base leading-tight block">STATE BANK OF INDIA</span>
              <span className="text-[10px] text-amber-400 font-semibold tracking-wider uppercase">Instant Digital Savings Account</span>
            </div>
          </Link>

          <button
            type="button"
            onClick={fillSampleData}
            className="flex items-center gap-1 px-3 py-1.5 rounded-full bg-amber-500/20 text-amber-300 border border-amber-500/30 text-xs font-semibold hover:bg-amber-500/30 transition-colors"
          >
            <Sparkles className="w-3.5 h-3.5" />
            <span>Auto-fill KYC Sample</span>
          </button>
        </div>

        {/* Card */}
        <div className="bg-white/95 backdrop-blur-xl rounded-3xl shadow-2xl border border-white/20 p-8">
          {/* Step Indicator */}
          <div className="flex items-center justify-between mb-8 pb-6 border-b border-slate-100">
            {[
              { num: 1, title: 'Credentials' },
              { num: 2, title: 'KYC & Identity' },
              { num: 3, title: 'Account Details' },
            ].map((s) => (
              <div key={s.num} className="flex items-center gap-2">
                <div
                  className={`w-8 h-8 rounded-full flex items-center justify-center text-xs font-bold transition-all ${
                    step > s.num
                      ? 'bg-emerald-500 text-white'
                      : step === s.num
                      ? 'bg-sbi-800 text-white ring-4 ring-sbi-100'
                      : 'bg-slate-100 text-slate-400'
                  }`}
                >
                  {step > s.num ? <Check className="w-4 h-4" /> : s.num}
                </div>
                <div className="hidden sm:block">
                  <p className="text-xs font-bold text-slate-800 leading-none">{s.title}</p>
                </div>
              </div>
            ))}
          </div>

          <form onSubmit={handleSubmit}>
            {/* STEP 1: CREDENTIALS */}
            {step === 1 && (
              <div className="space-y-4 animate-fadeIn">
                <h3 className="text-lg font-bold text-slate-900 mb-1">Create Internet Banking Login</h3>
                <p className="text-xs text-slate-500 mb-4">Set up your secure login ID and password.</p>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Username *</label>
                    <input
                      type="text"
                      name="username"
                      value={formData.username}
                      onChange={handleChange}
                      placeholder="e.g. ananya.sen"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Email Address *</label>
                    <input
                      type="email"
                      name="email"
                      value={formData.email}
                      onChange={handleChange}
                      placeholder="ananya@example.com"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Mobile Number (10 Digits) *</label>
                  <div className="flex gap-2">
                    <span className="px-3 py-2.5 bg-slate-100 border border-slate-300 rounded-xl text-xs font-bold text-slate-700">
                      +91
                    </span>
                    <input
                      type="tel"
                      name="phone"
                      maxLength={10}
                      value={formData.phone}
                      onChange={handleChange}
                      placeholder="9876543210"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Password *</label>
                    <input
                      type="password"
                      name="password"
                      value={formData.password}
                      onChange={handleChange}
                      placeholder="Min 8 characters"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Confirm Password *</label>
                    <input
                      type="password"
                      name="confirmPassword"
                      value={formData.confirmPassword}
                      onChange={handleChange}
                      placeholder="Re-enter password"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                </div>
              </div>
            )}

            {/* STEP 2: KYC & IDENTITY */}
            {step === 2 && (
              <div className="space-y-4 animate-fadeIn">
                <h3 className="text-lg font-bold text-slate-900 mb-1">Customer KYC Verification</h3>
                <p className="text-xs text-slate-500 mb-4">Official government identity verification as per RBI guidelines.</p>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">First Name *</label>
                    <input
                      type="text"
                      name="firstName"
                      value={formData.firstName}
                      onChange={handleChange}
                      placeholder="As per PAN card"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Last Name *</label>
                    <input
                      type="text"
                      name="lastName"
                      value={formData.lastName}
                      onChange={handleChange}
                      placeholder="Family name"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">PAN Card Number *</label>
                    <input
                      type="text"
                      name="panNumber"
                      maxLength={10}
                      value={formData.panNumber}
                      onChange={handleChange}
                      placeholder="ABCDE1234F"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs uppercase font-mono text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Aadhaar Number (12 Digits) *</label>
                    <input
                      type="text"
                      name="aadhaarNumber"
                      maxLength={12}
                      value={formData.aadhaarNumber}
                      onChange={handleChange}
                      placeholder="12-digit UIDAI number"
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs font-mono text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Date of Birth *</label>
                    <input
                      type="date"
                      name="dateOfBirth"
                      value={formData.dateOfBirth}
                      onChange={handleChange}
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Gender *</label>
                    <select
                      name="gender"
                      value={formData.gender}
                      onChange={handleChange}
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                    >
                      <option value="MALE">Male</option>
                      <option value="FEMALE">Female</option>
                      <option value="OTHER">Other</option>
                    </select>
                  </div>
                </div>
              </div>
            )}

            {/* STEP 3: ADDRESS & ACCOUNT */}
            {step === 3 && (
              <div className="space-y-4 animate-fadeIn">
                <h3 className="text-lg font-bold text-slate-900 mb-1">Branch & Account Details</h3>
                <p className="text-xs text-slate-500 mb-4">Choose your home branch and initial funding amount.</p>

                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Residential Address *</label>
                  <input
                    type="text"
                    name="address"
                    value={formData.address}
                    onChange={handleChange}
                    placeholder="House/Flat No, Street, Landmark"
                    required
                    className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 focus:border-sbi-700 outline-none"
                  />
                </div>

                <div className="grid grid-cols-3 gap-3">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">City *</label>
                    <input
                      type="text"
                      name="city"
                      value={formData.city}
                      onChange={handleChange}
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">State *</label>
                    <input
                      type="text"
                      name="state"
                      value={formData.state}
                      onChange={handleChange}
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 outline-none"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">PIN Code *</label>
                    <input
                      type="text"
                      name="postalCode"
                      value={formData.postalCode}
                      onChange={handleChange}
                      required
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 outline-none"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Account Type</label>
                    <select
                      name="accountType"
                      value={formData.accountType}
                      onChange={handleChange}
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 outline-none"
                    >
                      <option value="SAVINGS">Savings Bank Account (Standard)</option>
                      <option value="CURRENT">Current Account (Business/Self-Employed)</option>
                    </select>
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Initial Opening Deposit (₹)</label>
                    <input
                      type="number"
                      name="initialDeposit"
                      min={500}
                      value={formData.initialDeposit}
                      onChange={handleChange}
                      className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 font-bold outline-none"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Home Branch / IFSC</label>
                  <select
                    name="branchIfsc"
                    value={formData.branchIfsc}
                    onChange={handleChange}
                    className="w-full px-3.5 py-2.5 rounded-xl border border-slate-300 text-xs text-slate-900 outline-none"
                  >
                    <option value="SBIN0001234">SBI Connaught Place Main Branch (SBIN0001234) - New Delhi</option>
                    <option value="SBIN0000300">SBI Nariman Point Branch (SBIN0000300) - Mumbai</option>
                    <option value="SBIN0000814">SBI Brigade Road Branch (SBIN0000814) - Bengaluru</option>
                  </select>
                </div>
              </div>
            )}

            {/* Navigation Buttons */}
            <div className="flex items-center justify-between mt-8 pt-4 border-t border-slate-100">
              {step > 1 ? (
                <button
                  type="button"
                  onClick={() => setStep((prev) => prev - 1)}
                  className="px-4 py-2.5 rounded-xl border border-slate-300 text-xs font-bold text-slate-700 hover:bg-slate-50 flex items-center gap-2"
                >
                  <ArrowLeft className="w-4 h-4" />
                  <span>Previous</span>
                </button>
              ) : (
                <Link to="/login" className="text-xs font-bold text-slate-500 hover:text-slate-800">
                  Cancel
                </Link>
              )}

              {step < 3 ? (
                <button
                  type="button"
                  onClick={handleNextStep}
                  className="px-5 py-2.5 rounded-xl bg-sbi-800 hover:bg-sbi-900 text-white text-xs font-bold shadow-md shadow-sbi-800/30 flex items-center gap-2"
                >
                  <span>Continue</span>
                  <ArrowRight className="w-4 h-4" />
                </button>
              ) : (
                <button
                  type="submit"
                  disabled={loading}
                  className="px-6 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold shadow-md shadow-emerald-600/30 flex items-center gap-2 disabled:opacity-70"
                >
                  {loading ? (
                    <span className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin"></span>
                  ) : (
                    <>
                      <CheckCircle2 className="w-4 h-4" />
                      <span>Submit KYC & Open Account</span>
                    </>
                  )}
                </button>
              )}
            </div>
          </form>
        </div>
      </div>
    </div>
  );
};
