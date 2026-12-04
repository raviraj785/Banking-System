import { Component, useLayoutEffect, useState, type ReactNode } from 'react';
import { BrowserRouter, Link, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { NotificationProvider } from './context/NotificationContext';
import { Navbar } from './components/layout/Navbar';
import { Sidebar } from './components/layout/Sidebar';
import { Dashboard } from './pages/Dashboard';
import { Login } from './pages/Login';
import { Register } from './pages/Register';
import { BankingPage } from './pages/BankingPage';
import type { Role } from './types';

class ErrorBoundary extends Component<{ children: ReactNode }, { failed: boolean }> {
  state = { failed: false };
  static getDerivedStateFromError() { return { failed: true }; }
  render() {
    return this.state.failed
      ? <main className="mx-auto max-w-md p-8" role="alert">Something went wrong. <a className="underline" href="/">Return home</a></main>
      : this.props.children;
  }
}

function Protected() {
  const { isAuthenticated } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  return <div className="flex min-h-screen bg-slate-50">
    <Sidebar isOpen={menuOpen} onClose={() => setMenuOpen(false)} />
    <div className="min-w-0 flex-1">
      <Navbar onToggleSidebar={() => setMenuOpen(!menuOpen)} />
      <main className="mx-auto max-w-7xl p-4 sm:p-6"><Outlet /></main>
    </div>
  </div>;
}

function Allow({ roles, children }: { roles: Role[]; children: ReactNode }) {
  const { user } = useAuth();
  return user && roles.includes(user.role) ? children : <h1>Access denied</h1>;
}

function Home() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace />;
  if (user.role === 'ROLE_ADMIN') return <Navigate to="/admin" replace />;
  if (user.role === 'ROLE_BANK_EMPLOYEE') return <Navigate to="/employee" replace />;
  return <Dashboard />;
}

const customerPages = ['accounts', 'transfer', 'beneficiaries', 'transactions', 'statements', 'bills', 'cards'] as const;

function ScrollToTop() {
  const { pathname } = useLocation();
  useLayoutEffect(() => { window.scrollTo(0, 0); }, [pathname]);
  return null;
}

export default function App() {
  return <ErrorBoundary><BrowserRouter><AuthProvider><NotificationProvider>
    <ScrollToTop />
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route element={<Protected />}>
        <Route path="/dashboard" element={<Home />} />
        {customerPages.map(page => <Route key={page} path={page} element={
          <Allow roles={['ROLE_CUSTOMER']}><BankingPage key={page} page={page} /></Allow>
        } />)}
        <Route path="/notifications" element={<BankingPage key="notifications" page="notifications" />} />
        <Route path="/profile" element={<BankingPage key="profile" page="profile" />} />
        <Route path="/employee" element={<Allow roles={['ROLE_BANK_EMPLOYEE', 'ROLE_ADMIN']}><BankingPage page="employee" /></Allow>} />
        <Route path="/admin" element={<Allow roles={['ROLE_ADMIN']}><BankingPage page="admin" /></Allow>} />
      </Route>
      <Route path="*" element={<main className="mx-auto max-w-md p-8"><h1>Page not found</h1><Link className="underline" to="/">Return home</Link></main>} />
    </Routes>
    <footer className="border-t border-slate-200 bg-slate-100 p-4 text-center text-sm text-slate-700">
      Educational banking simulator. No real bank affiliation or real-money transactions.
    </footer>
  </NotificationProvider></AuthProvider></BrowserRouter></ErrorBoundary>;
}
