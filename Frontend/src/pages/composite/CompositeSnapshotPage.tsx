import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Button,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Table,
  Tag,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { SettingOutlined, SyncOutlined } from '@ant-design/icons';
import {
  listCompositeRefreshLogsApi,
  listCompositeSnapshotsApi,
  listCompositeWeightsApi,
  refreshCompositeSnapshotsApi,
  upsertCompositeWeightApi,
} from '@/api/compositeSnapshots';
import type {
  CompositeRefreshLogItem,
  CompositeSnapshotItem,
  CompositeWeightItem,
  RefreshCompositeSnapshotPayload,
  UpsertCompositeWeightPayload,
} from '@/api/compositeSnapshots';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';
import { BasePageTabs } from '@/components/base/BasePageTabs';
import { useAuth } from '@/stores/authStore';
import type { EducationLevel } from '@/types/common';

const EDUCATION_LEVEL_OPTIONS: { label: string; value: EducationLevel }[] = [
  { label: '本科 (UNDERGRAD)', value: 'UNDERGRAD' },
  { label: '硕士 (MASTER)', value: 'MASTER' },
  { label: '博士 (PHD)', value: 'PHD' },
];

function CompositeLeaderboardPanel({ canRefresh }: { canRefresh: boolean }) {
  const [items, setItems] = useState<CompositeSnapshotItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);

  const [academicYear, setAcademicYear] = useState('2024-2025');
  const [educationLevel, setEducationLevel] = useState<EducationLevel>('UNDERGRAD');
  const [className, setClassName] = useState('');
  const [queryParams, setQueryParams] = useState<{
    academicYear?: string;
    educationLevel?: EducationLevel;
    className?: string;
  }>({ academicYear: '2024-2025', educationLevel: 'UNDERGRAD' });
  const [loading, setLoading] = useState(false);

  const [refreshOpen, setRefreshOpen] = useState(false);
  const [refreshing, setRefreshing] = useState(false);
  const [refreshForm] = Form.useForm<RefreshCompositeSnapshotPayload>();

  const loadSnapshots = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listCompositeSnapshotsApi({ ...queryParams, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载综测快照失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [queryParams, page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadSnapshots(controller.signal);
    return () => controller.abort();
  }, [loadSnapshots]);

  const handleRefresh = async () => {
    if (refreshing) return;
    try {
      const values = await refreshForm.validateFields();
      setRefreshing(true);
      const res = await refreshCompositeSnapshotsApi(values);
      message.success(
        `重算完成（${res.data.educationLevel}），已更新 ${res.data.refreshCount} 名学生快照并写入刷新日志 #${res.data.refreshLogId}`,
      );
      setRefreshOpen(false);
      setAcademicYear(values.academicYear);
      setEducationLevel(values.educationLevel);
      setQueryParams({
        academicYear: values.academicYear,
        educationLevel: values.educationLevel,
        className: className.trim() || undefined,
      });
      setPage(1);
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setRefreshing(false);
    }
  };

  const columns: ColumnsType<CompositeSnapshotItem> = [
    {
      title: '排名',
      dataIndex: 'rankNo',
      width: 70,
      render: (v: number | null) => (v != null ? <Tag color={v <= 3 ? 'gold' : 'blue'}>#{v}</Tag> : '-'),
    },
    { title: '学号', dataIndex: 'studentNo', width: 120 },
    { title: '姓名', dataIndex: 'studentName', width: 95 },
    { title: '班级', dataIndex: 'className', width: 120 },
    { title: '培养层次', dataIndex: 'scopeType', width: 100, render: (v: string) => <Tag>{v}</Tag> },
    { title: '德育(基/加)', key: 'moral', width: 115, render: (_, r) => `${r.moralBaseScore} / ${r.moralExtraScore}` },
    {
      title: '智育(基/加)',
      key: 'intel',
      width: 115,
      render: (_, r) => `${r.intellectualBaseScore} / ${r.intellectualExtraScore}`,
    },
    {
      title: '体育(基/加)',
      key: 'phys',
      width: 115,
      render: (_, r) => `${r.physicalBaseScore} / ${r.physicalExtraScore}`,
    },
    {
      title: '综测总分',
      dataIndex: 'totalScore',
      width: 100,
      render: (v: number) => <strong>{Number(v).toFixed(2)}</strong>,
    },
  ];

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <BaseFilterBar
        loading={loading}
        onSearch={() => {
          setPage(1);
          setQueryParams({
            academicYear: academicYear.trim() || undefined,
            educationLevel,
            className: className.trim() || undefined,
          });
        }}
        onReset={() => {
          setAcademicYear('2024-2025');
          setEducationLevel('UNDERGRAD');
          setClassName('');
          setQueryParams({ academicYear: '2024-2025', educationLevel: 'UNDERGRAD' });
          setPage(1);
        }}
      >
        <BaseFilterField label="学年">
          <Input
            value={academicYear}
            onChange={(e) => setAcademicYear(e.target.value)}
            style={{ width: 140 }}
            placeholder="2024-2025"
          />
        </BaseFilterField>
        <BaseFilterField label="培养层次（独立排名）">
          <Select
            value={educationLevel}
            onChange={setEducationLevel}
            options={EDUCATION_LEVEL_OPTIONS}
            style={{ width: 170 }}
          />
        </BaseFilterField>
        <BaseFilterField label="班级">
          <Input
            value={className}
            onChange={(e) => setClassName(e.target.value)}
            allowClear
            placeholder="选填班级名"
            style={{ width: 160 }}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<CompositeSnapshotItem>
        rowKey="id"
        title="综测成绩快照榜单（只读快照 · 本研隔离）"
        loading={loading}
        columns={columns}
        dataSource={items}
        page={page}
        size={size}
        total={total}
        onPageChange={(nextPage, nextSize) => {
          setPage(nextPage);
          setSize(nextSize);
        }}
        actions={
          canRefresh ? (
            <Button
              type="primary"
              icon={<SyncOutlined />}
              onClick={() => {
                refreshForm.setFieldsValue({ academicYear, educationLevel });
                setRefreshOpen(true);
              }}
            >
              触发快照重算
            </Button>
          ) : undefined
        }
      />

      <Modal
        title="触发综测快照重算"
        open={refreshOpen}
        onOk={handleRefresh}
        onCancel={() => setRefreshOpen(false)}
        confirmLoading={refreshing}
        okButtonProps={{ disabled: refreshing }}
        destroyOnHidden
      >
        <Alert
          type="info"
          showIcon
          message="重算严格按培养层次（本/硕/博）隔离，仅汇总终审通过且未撤回的加分记录，并自动写入刷新审计日志。"
          style={{ marginBottom: 16 }}
        />
        <Form<RefreshCompositeSnapshotPayload> form={refreshForm} layout="vertical">
          <Form.Item name="academicYear" label="学年" rules={[{ required: true }]}>
            <Input disabled={refreshing} />
          </Form.Item>
          <Form.Item name="educationLevel" label="培养层次" rules={[{ required: true }]}>
            <Select options={EDUCATION_LEVEL_OPTIONS} disabled={refreshing} />
          </Form.Item>
          <Form.Item name="classId" label="指定班级 ID（选填，留空则重算全部所辖班级）">
            <InputNumber min={1} style={{ width: '100%' }} disabled={refreshing} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}

function CompositeWeightPanel({ canEdit }: { canEdit: boolean }) {
  const [weights, setWeights] = useState<CompositeWeightItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<UpsertCompositeWeightPayload>();

  const loadWeights = useCallback(async (signal?: AbortSignal) => {
    setLoading(true);
    try {
      const res = await listCompositeWeightsApi(signal);
      setWeights(res.data);
    } catch (err) {
      if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载权重失败');
    } finally {
      if (!signal?.aborted) setLoading(false);
    }
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    void loadWeights(controller.signal);
    return () => controller.abort();
  }, [loadWeights]);

  const handleSave = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      await upsertCompositeWeightApi(values);
      message.success('权重配置已保存');
      setModalOpen(false);
      await loadWeights();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const columns: ColumnsType<CompositeWeightItem> = [
    { title: '培养层次', dataIndex: 'educationLevel', render: (v: string) => <Tag color="blue">{v}</Tag> },
    { title: '德育基础', dataIndex: 'moralBaseWeight' },
    { title: '德育加分', dataIndex: 'moralExtraWeight' },
    { title: '智育基础', dataIndex: 'intellectualBaseWeight' },
    { title: '智育加分', dataIndex: 'intellectualExtraWeight' },
    { title: '体育基础', dataIndex: 'physicalBaseWeight' },
    { title: '体育加分', dataIndex: 'physicalExtraWeight' },
  ];

  return (
    <div className="base-table-card">
      <div className="base-table-header">
        <div className="base-table-title-wrap">
          <h3 className="base-table-title">本研隔离权重配置（六项之和须为 1.0000，研究生允许体育权重为 0）</h3>
        </div>
        {canEdit && (
          <Button
            type="primary"
            icon={<SettingOutlined />}
            onClick={() => {
              form.setFieldsValue({
                educationLevel: 'MASTER',
                moralBaseWeight: 0.15,
                moralExtraWeight: 0.05,
                intellectualBaseWeight: 0.6,
                intellectualExtraWeight: 0.2,
                physicalBaseWeight: 0,
                physicalExtraWeight: 0,
              });
              setModalOpen(true);
            }}
          >
            配置权重
          </Button>
        )}
      </div>

      <Table<CompositeWeightItem>
        rowKey="id"
        loading={loading}
        columns={columns}
        dataSource={weights}
        pagination={false}
      />

      <Modal
        title="配置培养层次综测权重"
        open={modalOpen}
        onOk={handleSave}
        onCancel={() => setModalOpen(false)}
        confirmLoading={submitting}
        okButtonProps={{ disabled: submitting }}
        destroyOnHidden
      >
        <Form<UpsertCompositeWeightPayload> form={form} layout="vertical">
          <Form.Item name="educationLevel" label="培养层次" rules={[{ required: true }]}>
            <Select options={EDUCATION_LEVEL_OPTIONS} disabled={submitting} />
          </Form.Item>
          <Form.Item name="moralBaseWeight" label="德育基础权重" rules={[{ required: true }]}>
            <InputNumber min={0} max={1} step={0.05} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
          <Form.Item name="moralExtraWeight" label="德育加分权重" rules={[{ required: true }]}>
            <InputNumber min={0} max={1} step={0.05} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
          <Form.Item name="intellectualBaseWeight" label="智育基础权重" rules={[{ required: true }]}>
            <InputNumber min={0} max={1} step={0.05} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
          <Form.Item name="intellectualExtraWeight" label="智育加分权重" rules={[{ required: true }]}>
            <InputNumber min={0} max={1} step={0.05} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
          <Form.Item name="physicalBaseWeight" label="体育基础权重（研究生可填 0）" rules={[{ required: true }]}>
            <InputNumber min={0} max={1} step={0.02} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
          <Form.Item name="physicalExtraWeight" label="体育加分权重（研究生可填 0）" rules={[{ required: true }]}>
            <InputNumber min={0} max={1} step={0.02} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}

function CompositeRefreshLogPanel() {
  const [logs, setLogs] = useState<CompositeRefreshLogItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);

  const loadLogs = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listCompositeRefreshLogsApi({ page, size }, signal);
        setLogs(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载刷新日志失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadLogs(controller.signal);
    return () => controller.abort();
  }, [loadLogs]);

  const columns: ColumnsType<CompositeRefreshLogItem> = [
    { title: '日志 ID', dataIndex: 'id', width: 90 },
    { title: '学年', dataIndex: 'academicYear', width: 120 },
    { title: '培养层次范围', dataIndex: 'scopeType', width: 130, render: (v: string) => <Tag>{v}</Tag> },
    { title: '影响人数', dataIndex: 'refreshCount', width: 100 },
    { title: '操作人', dataIndex: 'updatedByName', width: 120 },
    { title: '角色', dataIndex: 'updatedByRole', width: 100 },
    { title: '重算时间', dataIndex: 'createdAt', render: (v: string) => v.replace('T', ' ').slice(0, 19) },
  ];

  return (
    <BaseDataTable<CompositeRefreshLogItem>
      rowKey="id"
      title="综测重算审计日志"
      loading={loading}
      columns={columns}
      dataSource={logs}
      page={page}
      size={size}
      total={total}
      onPageChange={(nextPage, nextSize) => {
        setPage(nextPage);
        setSize(nextSize);
      }}
    />
  );
}

export function CompositeSnapshotPage() {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState('snapshots');

  const isAdmin = user?.role === 'ADMIN';
  const canRefresh = user?.role === 'ADMIN' || user?.role === 'TEACHER';

  const tabItems = useMemo(() => {
    const list = [
      {
        key: 'snapshots',
        label: '综测榜单快照',
        children: <CompositeLeaderboardPanel canRefresh={canRefresh} />,
      },
      {
        key: 'weights',
        label: '本研权重规则',
        children: <CompositeWeightPanel canEdit={isAdmin} />,
      },
    ];
    if (canRefresh) {
      list.push({
        key: 'logs',
        label: '重算审计日志',
        children: <CompositeRefreshLogPanel />,
      });
    }
    return list;
  }, [isAdmin, canRefresh]);

  return (
    <BasePageTabs
      activeKey={activeTab}
      onChange={setActiveTab}
      destroyOnHidden
      items={tabItems}
    />
  );
}
