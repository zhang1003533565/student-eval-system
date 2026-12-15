import type { ReactNode } from 'react';
import { Button } from 'antd';

export interface BaseFilterBarProps {
  children: ReactNode;
  onSearch: () => void;
  onReset: () => void;
  loading?: boolean;
}

export function BaseFilterBar({ children, onSearch, onReset, loading = false }: BaseFilterBarProps) {
  return (
    <div className="base-filter-bar">
      <div className="base-filter-fields">{children}</div>
      <div className="base-filter-actions">
        <Button onClick={onReset} disabled={loading}>
          重置
        </Button>
        <Button type="primary" onClick={onSearch} loading={loading}>
          查询
        </Button>
      </div>
    </div>
  );
}
