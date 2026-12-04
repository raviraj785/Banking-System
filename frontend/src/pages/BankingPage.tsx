import { useEffect, useEffectEvent, useRef, useState, type FormEvent, type ReactNode } from 'react';
import { useAuth } from '../context/AuthContext';
import { bankingApi as api, clearSession, errorMessage, formatINR } from '../services/api';
import { Badge } from '../components/common/Badge';

type Page = 'accounts' | 'transfer' | 'beneficiaries' | 'transactions' | 'statements' | 'bills'
  | 'cards' | 'notifications' | 'profile' | 'employee' | 'admin';
type Fields = Record<string, string>;

function Table({ headers, rows }: { headers: string[]; rows: ReactNode[][] }) {
  if (!rows.length) return <p className="p-3 text-slate-600">No records to display.</p>;
  return <div className="overflow-x-auto"><table className="bank-table">
    <thead><tr>{headers.map(header => <th key={header} scope="col">{header}</th>)}</tr></thead>
    <tbody>{rows.map((row, index) => <tr key={index}>{row.map((cell, i) => <td key={i}>{cell}</td>)}</tr>)}</tbody>
  </table></div>;
}

function Actions({ children }: { children: ReactNode }) {
  return <div className="flex flex-wrap gap-2">{children}</div>;
}

function Button({ children, onClick }: { children: ReactNode; onClick: () => void }) {
  return <button type="button" className="bank-button" onClick={onClick}>{children}</button>;
}

function Resource<T>({ load, revision, children }: {
  load: () => Promise<{ data: T }>;
  revision: string | number;
  children: (data: T) => ReactNode;
}) {
  const [result, setResult] = useState<{ revision?: string | number; attempt?: number; data?: T; error?: string }>({});
  const [attempt, setAttempt] = useState(0);
  const fetch = useEffectEvent(load);
  useEffect(() => {
    let current = true;
    fetch().then(({ data }) => { if (current) setResult({ revision, attempt, data }); })
      .catch(error => { if (current) setResult({ revision, attempt, error: errorMessage(error) }); });
    return () => { current = false; };
  }, [revision, attempt]);
  if (result.revision !== revision || result.attempt !== attempt) return <p role="status">Loading…</p>;
  if (result.error) return <p role="alert">{result.error} <Button onClick={() => setAttempt(attempt + 1)}>Retry</Button></p>;
  if (result.data === undefined) return <p role="status">Loading…</p>;
  return children(result.data);
}

function TaskForm({ children, submit, label, confirm }: {
  children: ReactNode;
  submit: (fields: Fields, idempotencyKey: string, action: string) => Promise<unknown>;
  label: string;
  confirm?: string;
}) {
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<{ error?: string; done?: boolean }>({});
  const revision = useRef<{ fields: string; key: string }>(null);
  async function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (confirm && !window.confirm(confirm)) return;
    const form = new FormData(event.currentTarget);
    const fields = Object.fromEntries(Array.from(form, ([name, value]) => [name, String(value)]));
    const action = (event.nativeEvent as SubmitEvent).submitter?.getAttribute('value') || '';
    const payload = JSON.stringify(fields);
    if (revision.current?.fields !== payload) revision.current = { fields: payload, key: crypto.randomUUID() };
    setBusy(true);
    setResult({});
    try {
      await submit(fields, revision.current.key, action);
      revision.current = null;
      setResult({ done: true });
    } catch (error) {
      setResult({ error: errorMessage(error) });
    } finally {
      setBusy(false);
    }
  }
  return <form onSubmit={onSubmit} className="bank-panel space-y-4">
    <fieldset disabled={busy} className="space-y-4">
      {children}
      {label && <button className="bank-button">{busy ? 'Working…' : label}</button>}
    </fieldset>
    {result.done && <p role="status" className="text-emerald-800">Completed.</p>}
    {result.error && <p role="alert" className="text-rose-800">{result.error}</p>}
  </form>;
}

function Field({ label, name, type = 'text', required = true, max = 100 }: {
  label: string; name: string; type?: string; required?: boolean; max?: number;
}) {
  return <label>{label}<input required={required} type={type} name={name} maxLength={max}
    autoComplete={name === 'newPassword' ? 'new-password' : name === 'currentPassword' ? 'current-password' : undefined}
    min={type === 'number' ? '0.01' : undefined} step={type === 'number' ? '0.01' : undefined}
    minLength={name === 'newPassword' ? 12 : undefined} /></label>;
}

const titles: Record<Page, string> = {
  accounts: 'Accounts', transfer: 'Internal transfer', beneficiaries: 'Beneficiaries', transactions: 'Transactions',
  statements: 'Statements', bills: 'Simulated bill payments', cards: 'Simulated cards', notifications: 'Notifications',
  profile: 'Profile and security', employee: 'KYC review', admin: 'Administration',
};

export function BankingPage({ page }: { page: Page }) {
  const { accounts, selectedAccount, refreshAccounts } = useAuth();
  const [revision, setRevision] = useState(0);
  const [accountId, setAccountId] = useState(selectedAccount?.id || accounts[0]?.id || 0);
  const [currentPage, setCurrentPage] = useState(0);
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  const account = accounts.find(item => item.id === accountId);
  const change = () => setRevision(value => value + 1);

  async function update(action: () => Promise<unknown>, message: string) {
    if (!window.confirm(message)) return;
    setError('');
    try {
      await action();
      change();
    } catch (failure) {
      setError(errorMessage(failure));
    }
  }

  const selector = <label>Account<select name="sourceAccountNumber" required defaultValue={selectedAccount?.accountNumber || ''}>
    <option value="" disabled>Choose an account</option>
    {accounts.map(item => <option key={item.id} value={item.accountNumber}>{item.accountType} · {item.accountNumber}</option>)}
  </select></label>;

  let content: ReactNode;
  switch (page) {
    case 'accounts':
      content = <Table headers={['Account', 'Type', 'Status', 'Balance', 'Daily transfer limit']} rows={accounts.map(item =>
        [item.accountNumber, item.accountType, <Badge key="status" status={item.status} />, formatINR(item.balance), formatINR(item.dailyTransferLimit)])} />;
      break;
    case 'transfer':
      content = <TaskForm label="Transfer simulated funds" confirm="Submit this internal transfer?" submit={async (fields, key) => {
        await api.transfer({ sourceAccountNumber: fields.sourceAccountNumber, destinationAccountNumber: fields.destinationAccountNumber,
          amount: Number(fields.amount), remarks: fields.remarks, transferType: 'INTERNAL' }, key);
        await refreshAccounts();
      }}>
        {selector}
        <Field label="Destination account number" name="destinationAccountNumber" max={20} />
        <Field label="Amount (INR)" name="amount" type="number" />
        <Field label="Reference note" name="remarks" required={false} />
      </TaskForm>;
      break;
    case 'beneficiaries':
      content = <>
        <TaskForm label="Add beneficiary" submit={async fields => {
          await api.addBeneficiary({ beneficiaryName: fields.beneficiaryName, accountNumber: fields.accountNumber,
            confirmAccountNumber: fields.confirmAccountNumber, bankName: 'Alder Banking', ifscCode: 'ALDR0000001' });
          change();
        }}>
          <Field label="Name" name="beneficiaryName" />
          <Field label="Account number" name="accountNumber" max={20} />
          <Field label="Confirm account number" name="confirmAccountNumber" max={20} />
        </TaskForm>
        <Resource load={api.getBeneficiaries} revision={revision}>{items => <Table headers={['Name', 'Account', 'Status', 'Actions']}
          rows={items.map(item => [item.beneficiaryName, item.accountNumber, item.active ? 'Active' : 'Inactive',
            <Actions key="actions">
              <Button onClick={() => void update(() => api.toggleBeneficiary(item.id), 'Change beneficiary status?')}>{item.active ? 'Deactivate' : 'Activate'}</Button>
              <Button onClick={() => void update(() => api.deleteBeneficiary(item.id), 'Remove this beneficiary?')}>Remove</Button>
            </Actions>])} />}</Resource>
      </>;
      break;
    case 'transactions':
      content = <div className="bank-panel space-y-4">
        <label>Account<select value={accountId} onChange={event => { setAccountId(Number(event.target.value)); setCurrentPage(0); }}>
          {!accounts.length && <option value={0}>No accounts</option>}
          {accounts.map(item => <option key={item.id} value={item.id}>{item.accountNumber}</option>)}
        </select></label>
        <label>Status on this page<select value={status} onChange={event => setStatus(event.target.value)}>
          <option value="">All statuses</option><option>SUCCESS</option><option>PENDING</option><option>FAILED</option>
        </select></label>
        {account && <Resource load={() => api.getAccountTransactions(account.id, currentPage)} revision={account.id + ':' + currentPage}>{result => <>
          <Table headers={['Date', 'Description', 'Reference', 'Amount', 'Status']}
            rows={result.content.filter(item => !status || item.status === status).map(item => [
              new Date(item.createdAt).toLocaleString('en-IN'), item.description, item.referenceNumber,
              (item.credit ? '+' : '−') + formatINR(item.amount), <Badge key="status" status={item.status} />,
            ])} />
          <Actions>
            {currentPage > 0 && <Button onClick={() => setCurrentPage(currentPage - 1)}>Previous</Button>}
            {currentPage + 1 < result.totalPages && <Button onClick={() => setCurrentPage(currentPage + 1)}>Next</Button>}
          </Actions>
        </>}</Resource>}
      </div>;
      break;
    case 'statements':
      content = <TaskForm label="" submit={async (fields, _, action) => {
        const body = { accountNumber: fields.sourceAccountNumber, startDate: fields.startDate || undefined, endDate: fields.endDate || undefined };
        if (body.startDate && body.endDate && body.startDate > body.endDate) throw new Error('The end date must follow the start date.');
        const response = await (action === 'csv' ? api.downloadCsvStatement(body) : api.downloadPdfStatement(body));
        const url = URL.createObjectURL(response.data);
        const link = document.createElement('a');
        link.href = url;
        link.download = 'alder-statement.' + (action === 'csv' ? 'csv' : 'pdf');
        link.click();
        window.setTimeout(() => URL.revokeObjectURL(url), 1000);
      }}>
        {selector}
        <Field label="Start date" name="startDate" type="date" required={false} />
        <Field label="End date" name="endDate" type="date" required={false} />
        <Actions><button className="bank-button" value="pdf">Download PDF</button><button className="bank-button" value="csv">Download CSV</button></Actions>
      </TaskForm>;
      break;
    case 'bills':
      content = <>
        <TaskForm label="Pay simulated bill" confirm="Debit this simulated bill from your account?" submit={async (fields, key) => {
          await api.payBill({ sourceAccountNumber: fields.sourceAccountNumber, category: fields.category, billerName: fields.billerName,
            consumerNumber: fields.consumerNumber, amount: Number(fields.amount) }, key);
          change();
          await refreshAccounts();
        }}>
          {selector}
          <Resource load={api.getBillCategories} revision={0}>{items => <label>Category<select name="category" required>
            <option value="">Choose category</option>
            {items.map(item => <option key={item}>{item}</option>)}
          </select></label>}</Resource>
          <Field label="Fictional biller" name="billerName" />
          <Field label="Fictional customer reference" name="consumerNumber" max={50} />
          <Field label="Amount (INR)" name="amount" type="number" />
        </TaskForm>
        <Resource load={api.getMyBillPayments} revision={revision}>{items => <Table headers={['Biller', 'Category', 'Amount', 'Reference']}
          rows={items.map(item => [item.billerName, item.category, formatINR(item.amount), item.referenceId])} />}</Resource>
      </>;
      break;
    case 'cards':
      content = <Resource load={api.getMyCards} revision={revision}>{items => <Table headers={['Card', 'Account', 'Status', 'ATM limit', 'Actions']}
        rows={items.map(item => [item.cardNumberMasked, item.accountNumber, item.status, formatINR(item.dailyAtmLimit),
          <Actions key="actions">
            {item.status !== 'BLOCKED' && <Button onClick={() => void update(() => api.toggleCardStatus(item.id, item.status === 'ACTIVE' ? 'FROZEN' : 'ACTIVE'),
              'Change this simulated card’s status?')}>{item.status === 'ACTIVE' ? 'Freeze' : 'Unfreeze'}</Button>}
            <Button onClick={() => {
              const value = window.prompt('New daily ATM limit in INR', String(item.dailyAtmLimit));
              if (value === null) return;
              if (!/^\d{1,8}(\.\d{1,2})?$/.test(value)) { setError('Enter a valid INR amount.'); return; }
              void update(() => api.updateCardLimits(item.id, { dailyAtmLimit: Number(value) }), 'Update this card limit?');
            }}>Change limit</Button>
          </Actions>])} />}</Resource>;
      break;
    case 'notifications':
      content = <>
        <Button onClick={() => void update(api.markAllNotificationsRead, 'Mark all notifications read?')}>Mark all read</Button>
        <Resource load={api.getNotifications} revision={revision}>{items => <Table headers={['Notification', 'Message', 'Status']}
          rows={items.map(item => [item.title, item.message, item.read ? 'Read' :
            <Button key="read" onClick={() => void update(() => api.markNotificationRead(item.id), 'Mark this notification read?')}>Mark read</Button>])} />}</Resource>
      </>;
      break;
    case 'profile':
      content = <>
        <Resource load={api.getProfile} revision={revision}>{profile => <dl className="bank-panel grid grid-cols-2 gap-3">
          <dt>Name</dt><dd>{profile.fullName || profile.username}</dd><dt>Email</dt><dd>{profile.email}</dd>
          <dt>Role</dt><dd>{profile.role.replace('ROLE_', '')}</dd>
          {profile.kycStatus && <><dt>KYC</dt><dd>{profile.kycStatus}</dd></>}
        </dl>}</Resource>
        <TaskForm label="Change password" confirm="Change the password and end all sessions?" submit={async fields => {
          await api.changePassword({ currentPassword: fields.currentPassword, newPassword: fields.newPassword });
          clearSession();
        }}>
          <Field label="Current password" name="currentPassword" type="password" max={72} />
          <Field label="New password" name="newPassword" type="password" max={72} />
        </TaskForm>
      </>;
      break;
    case 'employee':
      content = <Resource load={api.getPendingKyc} revision={revision}>{items => <Table headers={['Customer', 'Reference', 'Decision']}
        rows={items.map(item => [item.firstName + ' ' + item.lastName, item.customerId,
          <Actions key="decision">{['VERIFIED', 'REJECTED'].map(status => <Button key={status}
            onClick={() => void update(() => api.verifyKyc(item.id, { status }), 'Confirm this fictional KYC decision?')}>
            {status === 'VERIFIED' ? 'Verify' : 'Reject'}</Button>)}</Actions>])} />}</Resource>;
      break;
    case 'admin':
      content = <>
        <Resource load={api.getAdminStats} revision={revision}>{stats => <dl className="bank-panel grid grid-cols-2 gap-3">
          <dt>Total deposits</dt><dd>{formatINR(stats.totalDeposits)}</dd><dt>Customers</dt><dd>{stats.totalCustomers}</dd>
          <dt>Active accounts</dt><dd>{stats.activeAccounts}</dd><dt>Frozen accounts</dt><dd>{stats.frozenAccounts}</dd>
        </dl>}</Resource>
        <h2 className="text-xl font-bold">Audit logs</h2>
        <Resource load={() => api.getAdminAuditLogs(currentPage)} revision={currentPage}>{result => <>
          <Table headers={['Time', 'User', 'Action', 'Status']} rows={result.content.map(item =>
            [new Date(item.timestamp).toLocaleString('en-IN'), item.username, item.action, item.status])} />
          <Actions>
            {currentPage > 0 && <Button onClick={() => setCurrentPage(currentPage - 1)}>Previous</Button>}
            {currentPage + 1 < result.totalPages && <Button onClick={() => setCurrentPage(currentPage + 1)}>Next</Button>}
          </Actions>
        </>}</Resource>
      </>;
      break;
  }

  return <section className="space-y-5">
    <h1 className="text-2xl font-bold text-slate-900">{titles[page]}</h1>
    {error && <p role="alert" className="text-rose-800">{error}</p>}
    {content}
  </section>;
}
