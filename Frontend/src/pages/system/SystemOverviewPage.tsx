import { useState } from 'react';
import { Input, Select, Tag } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BasePageTabs } from '@/components/base/BasePageTabs';

interface PhaseRow {
  key: string;
  phase: string;
  moduleName: string;
  status: 'DONE' | 'PLANNED';
}

const PHASE_ROWS: PhaseRow[] = [
  { key: '1', phase: '阶段 1', moduleName: '工程骨架 + 32 张表 Flyway 基线', status: 'DONE' },
  { key: '2', phase: '阶段 2', moduleName: '模块 01：认证鉴权与组织学籍', status: 'PLANNED' },
  { key: '3', phase: '阶段 3', moduleName: '模块 02：学年、科目与可撤销成绩导入', status: 'PLANNED' },
  { key: '4', phase: '阶段 4', moduleName: '模块 04 & 03：加分审批流与综测快照重算', status: 'PLANNED' },
];

const COLUMNS: ColumnsType<PhaseRow> = [
  { title: '阶段', dataIndex: 'phase', width: 120 },
  { title: '建设范围', dataIndex: 'moduleName' },
  {
    title: '状态',
    dataIndex: 'status',
    width: 120,
    render: (value: PhaseRow['status']) =>
      value === 'DONE' ? <Tag color="green">已完成</Tag> : <Tag color="blue">待实施</Tag>,
  },
];

export function SystemOverviewPage() {
  const [keyword, setKeyword] = useState('');
  const [statusFilter, setStatusFilter] = useState<string | undefined>(undefined);
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [appliedStatus, setAppliedStatus] = useState<string | undefined>(undefined);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);

  const filteredRows = PHASE_ROWS.filter((row) => {
    const matchKeyword =
      !appliedKeyword || row.moduleName.toLowerCase().includes(appliedKeyword.toLowerCase());
    const matchStatus = !appliedStatus || row.status === appliedStatus;
    return matchKeyword && matchStatus;
  });

  const handleSearch = () => {
    setAppliedKeyword(keyword);
    setAppliedStatus(statusFilter);
    setPage(1);
  };

  const handleReset = () => {
    setKeyword('');
    setStatusFilter(undefined);
    setAppliedKeyword('');
    setAppliedStatus(undefined);
    setPage(1);
  };

  return (
    <div>
      <BasePageTabs
        defaultActiveKey="roadmap"
        items={[{ key: 'roadmap', label: '重构路线图' }]}
      />
      <BaseFilterBar onSearch={handleSearch} onReset={handleReset}>
        <BaseFilterField label="关键字">
          <Input
            placeholder="搜索模块名称"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            allowClear
          />
        </BaseFilterField>
        <BaseFilterField label="状态">
          <Select
            placeholder="全部状态"
            value={statusFilter}
            onChange={(val) => setStatusFilter(val)}
            allowClear
            style={{ width: 160 }}
            options={[
              { value: 'DONE', label: '已完成' },
              { value: 'PLANNED', label: '待实施' },
            ]}
          />
        </BaseFilterField>
      </BaseFilterBar>
      <BaseDataTable<PhaseRow>
        title="系统重构阶段清单"
        statusTag={<Tag color="processing">32 表基线就绪</Tag>}
        rowKey="key"
        columns={COLUMNS}
        dataSource={filteredRows}
        page={page}
        size={size}
        total={filteredRows.length}
        onPageChange={(nextPage, nextSize) => {
          setPage(nextPage);
          setSize(nextSize);
        }}
      />
    </div>
  );
}
