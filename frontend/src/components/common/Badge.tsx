import React from 'react';

interface BadgeProps {
  status: string;
  className?: string;
}

export const Badge: React.FC<BadgeProps> = ({ status, className = '' }) => {
  const normalized = status?.toUpperCase() || 'UNKNOWN';

  let colorClasses = 'bg-slate-100 text-slate-700 border-slate-200';

  if (['SUCCESS', 'ACTIVE', 'VERIFIED'].includes(normalized)) {
    colorClasses = 'bg-emerald-50 text-emerald-700 border-emerald-200';
  } else if (['PENDING', 'DORMANT'].includes(normalized)) {
    colorClasses = 'bg-amber-50 text-amber-700 border-amber-200';
  } else if (['FAILED', 'FROZEN', 'BLOCKED', 'REJECTED', 'CLOSED'].includes(normalized)) {
    colorClasses = 'bg-rose-50 text-rose-700 border-rose-200';
  } else if (['IMPS', 'NEFT', 'RTGS'].includes(normalized)) {
    colorClasses = 'bg-blue-50 text-blue-700 border-blue-200 font-mono';
  }

  return (
    <span
      className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-semibold tracking-wide border ${colorClasses} ${className}`}
    >
      {normalized}
    </span>
  );
};
