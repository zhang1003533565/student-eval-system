import type { ReactNode } from 'react';
import { Table } from 'antd';
import type { TableProps } from 'antd';

export interface BaseDataTableProps<T extends object>
  extends Omit<TableProps<T>, 'pagination' | 'title' | 'size'> {
  title?: string;
  statusTag?: ReactNode;
  actions?: ReactNode;
  page: number;
  size: number;
  total: number;
  onPageChange: (page: number, size: number) => void;
}

export function BaseDataTable<T extends object>({
  title,
  statusTag,
  actions,
  page,
  size,
  total,
  onPageChange,
  ...tableProps
}: BaseDataTableProps<T>) {
  return (
    <div className="base-table-card">
      {(title || statusTag || actions) && (
        <div className="base-table-header">
          <div className="base-table-title-wrap">
            {title && <h3 className="base-table-title">{title}</h3>}
            {statusTag}
          </div>
          {actions && <div>{actions}</div>}
        </div>
      )}
      <Table<T>
        {...tableProps}
        pagination={{
          current: page,
          pageSize: size,
          total,
          showSizeChanger: true,
          showTotal: (count) => `共 ${count} 条`,
          onChange: onPageChange,
        }}
      />
    </div>
  );
}
