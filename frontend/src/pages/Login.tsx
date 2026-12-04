import { useState, type FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { errorMessage } from '../services/api';

export function Login() {
  const { login, isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    setBusy(true);
    setError('');
    try {
      await login(String(form.get('username')).trim(), String(form.get('password')));
      navigate('/dashboard', { replace: true });
    } catch (failure) {
      setError(errorMessage(failure));
    } finally {
      setBusy(false);
    }
  }

  if (isAuthenticated) return <Navigate to="/dashboard" replace />;
  return <main className="grid min-h-[calc(100vh-57px)] place-items-center bg-slate-900 p-5">
    <form className="bank-panel w-full max-w-md space-y-5 p-8" onSubmit={submit}>
      <p className="font-semibold text-sbi-700">Alder Banking</p>
      <h1 className="text-3xl font-bold text-slate-900">Sign in</h1>
      <label>Username or email<input name="username" autoComplete="username" required maxLength={100} /></label>
      <label>Password<input name="password" type="password" autoComplete="current-password" required maxLength={72} /></label>
      {error && <p role="alert" className="text-sm text-rose-800">{error}</p>}
      <button className="bank-button w-full" disabled={busy}>{busy ? 'Signing in…' : 'Sign in'}</button>
      <p className="text-sm">New to Alder? <Link className="font-semibold underline" to="/register">Open a simulator account</Link></p>
    </form>
  </main>;
}
