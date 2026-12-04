import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { errorMessage } from '../services/api';

export function Register() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    if (form.get('password') !== form.get('confirmPassword')) {
      setError('Passwords must match.');
      return;
    }
    form.delete('confirmPassword');
    setBusy(true);
    setError('');
    try {
      await register(Object.fromEntries(form));
      navigate('/dashboard', { replace: true });
    } catch (failure) {
      setError(errorMessage(failure));
    } finally {
      setBusy(false);
    }
  }

  return <main className="grid min-h-[calc(100vh-57px)] place-items-center bg-slate-900 p-5">
    <form className="bank-panel w-full max-w-lg space-y-5 p-8" onSubmit={submit}>
      <p className="font-semibold text-sbi-700">Alder Banking</p>
      <h1 className="text-3xl font-bold text-slate-900">Open an account</h1>
      <p className="text-sm text-slate-600">Use fictional contact details. New accounts have a zero balance and start with KYC pending.</p>
      <div className="grid gap-4 sm:grid-cols-2">
        <label>First name<input name="firstName" required maxLength={50} /></label>
        <label>Last name<input name="lastName" required maxLength={50} /></label>
        <label>Username<input name="username" autoComplete="username" required minLength={3} maxLength={30} pattern="[a-zA-Z0-9_.\-]+" title="Use letters, numbers, dot, underscore, or dash" /></label>
        <label>Fictional email<input name="email" type="email" required maxLength={100} /></label>
        <label>Fictional mobile number<input name="phone" type="tel" required pattern="[6-9][0-9]{9}" title="Ten digits beginning with 6, 7, 8, or 9" /></label>
        <label>Account type<select name="accountType"><option value="SAVINGS">Savings</option><option value="CURRENT">Current</option></select></label>
        <label>Password<input name="password" type="password" autoComplete="new-password" required minLength={12} maxLength={72} /></label>
        <label>Confirm password<input name="confirmPassword" type="password" autoComplete="new-password" required /></label>
      </div>
      {error && <p role="alert" className="text-sm text-rose-800">{error}</p>}
      <button className="bank-button w-full" disabled={busy}>{busy ? 'Opening account…' : 'Open account'}</button>
      <p className="text-sm"><Link className="font-semibold underline" to="/login">Back to sign in</Link></p>
    </form>
  </main>;
}
