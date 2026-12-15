import { useCallback, useEffect, useState } from 'react';
import {
  Button,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Select,
  Space,
  Switch,
  Table,
  Tag,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { PlusOutlined } from '@ant-design/icons';
import {
  addExtraTemplateItemApi,
  createExtraPeriodApi,
  createExtraTemplateApi,
  createExtraWindowApi,
  deleteExtraTemplateApi,
  getExtraTemplateDetailApi,
  listExtraPeriodsApi,
  listExtraTemplatesApi,
  listExtraWindowsApi,
  toggleExtraWindowApi,
} from '@/api/extraApplications';
import type {
  ExtraPeriodItem,
  ExtraTemplateDetail,
  ExtraTemplateItemNode,
  ExtraTemplateItemSummary,
  ExtraTemplatePayload,
  ExtraWindowItem,
} from '@/api/extraApplications';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';
import type { EducationLevel } from '@/types/common';

const EDUCATION_LEVEL_OPTIONS: { label: string; value: EducationLevel }[] = [
  { label: '本科', value: 'UNDERGRAD' },
  { label: '硕士', value: 'MASTER' },
  { label: '博士', value: 'PHD' },
];

const SCORE_TYPE_OPTIONS = [
  { label: '德育 (MORAL)', value: 'MORAL' },
  { label: '智育 (INTELLECTUAL)', value: 'INTELLECTUAL' },
  { label: '体育 (PHYSICAL)', value: 'PHYSICAL' },
  { label: '科研成果 (RESEARCH)', value: 'RESEARCH' },
];

export function ExtraTemplatePanel({ canDelete }: { canDelete: boolean }) {
  const [items, setItems] = useState<ExtraTemplateItemSummary[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [educationLevel, setEducationLevel] = useState<EducationLevel | undefined>();
  const [queryLevel, setQueryLevel] = useState<EducationLevel | undefined>();
  const [loading, setLoading] = useState(false);

  const [createOpen, setCreateOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<ExtraTemplatePayload>();

  const [detailOpen, setDetailOpen] = useState(false);
  const [detail, setDetail] = useState<ExtraTemplateDetail | null>(null);
  const [itemModalOpen, setItemModalOpen] = useState(false);
  const [itemSubmitting, setItemSubmitting] = useState(false);
  const [itemForm] = Form.useForm<{
    itemName: string;
    maxAuthors?: number;
    levelName: string;
    levelScore: number;
    authorLabel?: string;
    authorRatio?: number;
  }>();

  const loadTemplates = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listExtraTemplatesApi({ educationLevel: queryLevel, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载模板失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [queryLevel, page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadTemplates(controller.signal);
    return () => controller.abort();
  }, [loadTemplates]);

  const handleCreateTemplate = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      await createExtraTemplateApi(values);
      message.success('加分模板创建成功');
      setCreateOpen(false);
      form.resetFields();
      await loadTemplates();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const openDetail = async (id: number) => {
    setDetailOpen(true);
    try {
      const res = await getExtraTemplateDetailApi(id);
      setDetail(res.data);
    } catch (err) {
      message.error(err instanceof Error ? err.message : '加载模板详情失败');
    }
  };

  const handleAddItem = async () => {
    if (itemSubmitting || !detail) return;
    try {
      const values = await itemForm.validateFields();
      setItemSubmitting(true);
      await addExtraTemplateItemApi(detail.template.id, {
        itemName: values.itemName.trim(),
        maxAuthors: values.maxAuthors ?? null,
        scoreDirection: 'ADD',
        levelRules: [{ levelName: values.levelName.trim(), score: values.levelScore }],
        authorRules: values.authorLabel
          ? [{ authorLabel: values.authorLabel.trim(), mode: 'RATIO', ratio: values.authorRatio ?? 1 }]
          : [],
      });
      message.success('细项与规则已添加');
      setItemModalOpen(false);
      itemForm.resetFields();
      await openDetail(detail.template.id);
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setItemSubmitting(false);
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteExtraTemplateApi(id);
      message.success('模板已软删除');
      await loadTemplates();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const columns: ColumnsType<ExtraTemplateItemSummary> = [
    { title: '模板名称', dataIndex: 'name' },
    {
      title: '培养层次',
      dataIndex: 'educationLevel',
      width: 100,
      render: (v: EducationLevel) => <Tag color="blue">{v}</Tag>,
    },
    { title: '加分类别', dataIndex: 'scoreType', width: 130, render: (v: string) => <Tag>{v}</Tag> },
    { title: '上限分', dataIndex: 'maxScore', width: 90, render: (v: number | null) => v ?? '-' },
    {
      title: '操作',
      key: 'action',
      width: 180,
      render: (_: unknown, record: ExtraTemplateItemSummary) => (
        <Space size={8}>
          <Button type="link" size="small" onClick={() => void openDetail(record.id)}>
            配置细项
          </Button>
          {canDelete && (
            <Popconfirm title="确认软删除该模板？" onConfirm={() => handleDelete(record.id)}>
              <Button type="link" size="small" danger>
                删除
              </Button>
            </Popconfirm>
          )}
        </Space>
      ),
    },
  ];

  const itemColumns: ColumnsType<ExtraTemplateItemNode> = [
    { title: '细项名称', dataIndex: 'itemName' },
    { title: '人数上限', dataIndex: 'maxAuthors', width: 90, render: (v: number | null) => v ?? '不限' },
    {
      title: '级别规则',
      key: 'levels',
      render: (_, r) =>
        r.levelRules.map((l) => (
          <Tag key={l.id} color="green">
            {l.levelName}: {l.score}分
          </Tag>
        )),
    },
    {
      title: '作者顺位',
      key: 'authors',
      render: (_, r) =>
        r.authorRules.map((a) => (
          <Tag key={a.id}>
            {a.authorLabel} ({a.ratio ?? 1})
          </Tag>
        )),
    },
  ];

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <BaseFilterBar
        loading={loading}
        onSearch={() => {
          setPage(1);
          setQueryLevel(educationLevel);
        }}
        onReset={() => {
          setEducationLevel(undefined);
          setQueryLevel(undefined);
          setPage(1);
        }}
      >
        <BaseFilterField label="培养层次">
          <Select
            placeholder="全部层次"
            allowClear
            value={educationLevel}
            onChange={setEducationLevel}
            options={EDUCATION_LEVEL_OPTIONS}
            style={{ width: 150 }}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<ExtraTemplateItemSummary>
        rowKey="id"
        title="加分模板树（按本/硕/博隔离）"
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
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => {
              form.resetFields();
              form.setFieldsValue({ educationLevel: 'UNDERGRAD', scoreType: 'INTELLECTUAL' });
              setCreateOpen(true);
            }}
          >
            新增模板
          </Button>
        }
      />

      <Modal
        title="新增加分模板"
        open={createOpen}
        onOk={handleCreateTemplate}
        onCancel={() => setCreateOpen(false)}
        confirmLoading={submitting}
        okButtonProps={{ disabled: submitting }}
        destroyOnHidden
      >
        <Form<ExtraTemplatePayload> form={form} layout="vertical">
          <Form.Item name="educationLevel" label="培养层次" rules={[{ required: true }]}>
            <Select options={EDUCATION_LEVEL_OPTIONS} disabled={submitting} />
          </Form.Item>
          <Form.Item name="name" label="模板名称" rules={[{ required: true, message: '请输入模板名称' }]}>
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="scoreType" label="加分类别" rules={[{ required: true }]}>
            <Select options={SCORE_TYPE_OPTIONS} disabled={submitting} />
          </Form.Item>
          <Form.Item name="maxScore" label="封顶分值（选填）">
            <InputNumber min={0} max={100} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
        </Form>
      </Modal>

      <Drawer
        title={detail ? `模板细项 · ${detail.template.name}` : '模板细项'}
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        width={760}
        extra={
          <Button type="primary" size="small" icon={<PlusOutlined />} onClick={() => setItemModalOpen(true)}>
            新增细项
          </Button>
        }
      >
        <Table<ExtraTemplateItemNode>
          rowKey="id"
          columns={itemColumns}
          dataSource={detail?.items ?? []}
          pagination={false}
          size="small"
        />
      </Drawer>

      <Modal
        title="新增模板细项与计分规则"
        open={itemModalOpen}
        onOk={handleAddItem}
        onCancel={() => setItemModalOpen(false)}
        confirmLoading={itemSubmitting}
        okButtonProps={{ disabled: itemSubmitting }}
        destroyOnHidden
      >
        <Form form={itemForm} layout="vertical">
          <Form.Item name="itemName" label="细项名称" rules={[{ required: true, message: '请输入细项名称' }]}>
            <Input disabled={itemSubmitting} />
          </Form.Item>
          <Form.Item name="maxAuthors" label="同成果最多申报人数（防重约束，选填）">
            <InputNumber min={1} max={20} style={{ width: '100%' }} disabled={itemSubmitting} />
          </Form.Item>
          <Form.Item name="levelName" label="级别名称（如 国家级一等奖）" rules={[{ required: true }]}>
            <Input disabled={itemSubmitting} />
          </Form.Item>
          <Form.Item name="levelScore" label="级别基础分" rules={[{ required: true }]}>
            <InputNumber min={0} max={100} precision={2} style={{ width: '100%' }} disabled={itemSubmitting} />
          </Form.Item>
          <Form.Item name="authorLabel" label="作者顺位名称（选填，如 第一作者）">
            <Input disabled={itemSubmitting} />
          </Form.Item>
          <Form.Item name="authorRatio" label="作者系数（如 1.0 或 0.8）">
            <InputNumber min={0.1} max={1} step={0.1} style={{ width: '100%' }} disabled={itemSubmitting} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}

export function ExtraPeriodWindowPanel() {
  const [periods, setPeriods] = useState<ExtraPeriodItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);

  const [periodModalOpen, setPeriodModalOpen] = useState(false);
  const [periodSubmitting, setPeriodSubmitting] = useState(false);
  const [periodForm] = Form.useForm<{
    academicYear: string;
    educationLevel: EducationLevel;
    displayName: string;
    startTime: string;
    endTime: string;
  }>();

  const [windowDrawerOpen, setWindowDrawerOpen] = useState(false);
  const [activePeriod, setActivePeriod] = useState<ExtraPeriodItem | null>(null);
  const [windows, setWindows] = useState<ExtraWindowItem[]>([]);
  const [winModalOpen, setWinModalOpen] = useState(false);
  const [winSubmitting, setWinSubmitting] = useState(false);
  const [winForm] = Form.useForm<{ className: string; startTime: string; endTime: string }>();

  const loadPeriods = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listExtraPeriodsApi({ page, size }, signal);
        setPeriods(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载申报周期失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadPeriods(controller.signal);
    return () => controller.abort();
  }, [loadPeriods]);

  const loadWindows = async (periodId: number) => {
    try {
      const res = await listExtraWindowsApi(periodId);
      setWindows(res.data);
    } catch (err) {
      message.error(err instanceof Error ? err.message : '加载申报窗口失败');
    }
  };

  const handleCreatePeriod = async () => {
    if (periodSubmitting) return;
    try {
      const values = await periodForm.validateFields();
      setPeriodSubmitting(true);
      await createExtraPeriodApi(values);
      message.success('申报周期创建成功');
      setPeriodModalOpen(false);
      periodForm.resetFields();
      await loadPeriods();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setPeriodSubmitting(false);
    }
  };

  const handleCreateWindow = async () => {
    if (winSubmitting || !activePeriod) return;
    try {
      const values = await winForm.validateFields();
      setWinSubmitting(true);
      await createExtraWindowApi({
        periodId: activePeriod.id,
        className: values.className.trim(),
        enabled: true,
        startTime: values.startTime,
        endTime: values.endTime,
      });
      message.success('班级申报窗口已开放');
      setWinModalOpen(false);
      winForm.resetFields();
      await loadWindows(activePeriod.id);
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setWinSubmitting(false);
    }
  };

  const handleToggleWindow = async (win: ExtraWindowItem, enabled: boolean) => {
    try {
      await toggleExtraWindowApi(win.id, enabled);
      message.success(enabled ? '窗口已开启' : '窗口已关闭');
      if (activePeriod) {
        await loadWindows(activePeriod.id);
      }
    } catch (err) {
      message.error(err instanceof Error ? err.message : '更新窗口状态失败');
    }
  };

  const columns: ColumnsType<ExtraPeriodItem> = [
    { title: '周期名称', dataIndex: 'displayName' },
    { title: '学年', dataIndex: 'academicYear', width: 120 },
    { title: '培养层次', dataIndex: 'educationLevel', width: 100, render: (v: string) => <Tag color="blue">{v}</Tag> },
    { title: '起止时间', key: 'time', render: (_, r) => `${r.startTime.slice(0, 16)} ~ ${r.endTime.slice(0, 16)}` },
    {
      title: '操作',
      key: 'action',
      width: 140,
      render: (_, record) => (
        <Button
          type="link"
          size="small"
          onClick={() => {
            setActivePeriod(record);
            setWindowDrawerOpen(true);
            void loadWindows(record.id);
          }}
        >
          管理班级窗口
        </Button>
      ),
    },
  ];

  const windowColumns: ColumnsType<ExtraWindowItem> = [
    { title: '班级名称', dataIndex: 'className' },
    { title: '开始时间', dataIndex: 'startTime', render: (v: string) => v.slice(0, 16) },
    { title: '结束时间', dataIndex: 'endTime', render: (v: string) => v.slice(0, 16) },
    {
      title: '开放状态',
      dataIndex: 'enabled',
      width: 110,
      render: (enabled: boolean, record) => (
        <Switch checked={enabled} onChange={(val) => void handleToggleWindow(record, val)} />
      ),
    },
  ];

  return (
    <>
      <BaseDataTable<ExtraPeriodItem>
        rowKey="id"
        title="申报周期与时间窗口"
        loading={loading}
        columns={columns}
        dataSource={periods}
        page={page}
        size={size}
        total={total}
        onPageChange={(nextPage, nextSize) => {
          setPage(nextPage);
          setSize(nextSize);
        }}
        actions={
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => {
              periodForm.resetFields();
              periodForm.setFieldsValue({
                academicYear: '2024-2025',
                educationLevel: 'UNDERGRAD',
                startTime: '2026-12-01T00:00:00',
                endTime: '2026-12-31T23:59:59',
              });
              setPeriodModalOpen(true);
            }}
          >
            新增申报周期
          </Button>
        }
      />

      <Modal
        title="新增申报周期"
        open={periodModalOpen}
        onOk={handleCreatePeriod}
        onCancel={() => setPeriodModalOpen(false)}
        confirmLoading={periodSubmitting}
        okButtonProps={{ disabled: periodSubmitting }}
        destroyOnHidden
      >
        <Form form={periodForm} layout="vertical">
          <Form.Item name="academicYear" label="学年" rules={[{ required: true }]}>
            <Input disabled={periodSubmitting} />
          </Form.Item>
          <Form.Item name="educationLevel" label="培养层次" rules={[{ required: true }]}>
            <Select options={EDUCATION_LEVEL_OPTIONS} disabled={periodSubmitting} />
          </Form.Item>
          <Form.Item name="displayName" label="周期名称" rules={[{ required: true }]}>
            <Input disabled={periodSubmitting} />
          </Form.Item>
          <Form.Item name="startTime" label="开始时间 (ISO 格式)" rules={[{ required: true }]}>
            <Input disabled={periodSubmitting} placeholder="2026-12-01T00:00:00" />
          </Form.Item>
          <Form.Item name="endTime" label="结束时间 (ISO 格式)" rules={[{ required: true }]}>
            <Input disabled={periodSubmitting} placeholder="2026-12-31T23:59:59" />
          </Form.Item>
        </Form>
      </Modal>

      <Drawer
        title={activePeriod ? `班级申报窗口 · ${activePeriod.displayName}` : '班级申报窗口'}
        open={windowDrawerOpen}
        onClose={() => setWindowDrawerOpen(false)}
        width={680}
        extra={
          <Button
            type="primary"
            size="small"
            icon={<PlusOutlined />}
            onClick={() => {
              winForm.resetFields();
              winForm.setFieldsValue({
                startTime: activePeriod?.startTime ?? '2026-12-01T00:00:00',
                endTime: activePeriod?.endTime ?? '2026-12-31T23:59:59',
              });
              setWinModalOpen(true);
            }}
          >
            开放班级窗口
          </Button>
        }
      >
        <Table<ExtraWindowItem>
          rowKey="id"
          columns={windowColumns}
          dataSource={windows}
          pagination={false}
          size="small"
        />
      </Drawer>

      <Modal
        title="新增班级申报窗口"
        open={winModalOpen}
        onOk={handleCreateWindow}
        onCancel={() => setWinModalOpen(false)}
        confirmLoading={winSubmitting}
        okButtonProps={{ disabled: winSubmitting }}
        destroyOnHidden
      >
        <Form form={winForm} layout="vertical">
          <Form.Item name="className" label="班级名称" rules={[{ required: true }]}>
            <Input disabled={winSubmitting} placeholder="需与学生所属班级名称一致" />
          </Form.Item>
          <Form.Item name="startTime" label="开始时间 (ISO 格式)" rules={[{ required: true }]}>
            <Input disabled={winSubmitting} />
          </Form.Item>
          <Form.Item name="endTime" label="结束时间 (ISO 格式)" rules={[{ required: true }]}>
            <Input disabled={winSubmitting} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}
