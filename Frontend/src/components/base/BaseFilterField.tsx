import type { ReactNode } from 'react';

export interface BaseFilterFieldProps {
  label: string;
  children: ReactNode;
}

export function BaseFilterField({ label, children }: BaseFilterFieldProps) {
  return (
    <div className="base-filter-field">
      <span className="base-filter-field-label">{label}</span>
      {children}
    </div>
  );
}
