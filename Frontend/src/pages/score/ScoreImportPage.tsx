import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Button,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Upload,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import type { UploadFile } from 'antd/es/upload/interface';
import { DownloadOutlined, PlusOutlined, RollbackOutlined, UploadOutlined } from '@ant-design/icons';
import { listStudentsApi } from '@/api/orgStudents';
import type { OrgStudentListItem } from '@/api/orgStudents';
import {
  deleteSubjectRecordApi,
  getImportBatchDetailApi,
  listImportBatchesApi,
  listSubjectRecordsApi,
  listSubjectsApi,
  undoImportBatchApi,
  uploadScoreCsvApi,
  upsertSubjectRecordApi,
} from '@/api/scoreImports';
import type {
  ScoreImportBatchDetail,
  ScoreImportBatchItem,
  ScoreImportDetailRow,
  ScoreSubjectItem,
  ScoreSubjectRecordItem,
  UpsertScoreSubjectRecordPayload,
} from '@/api/scoreImports';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';
import { BasePageTabs } from '@/components/base/BasePageTabs';
import { ScoreAcademicYearPanel, ScoreSubjectPanel } from '@/components/score/ScoreMetaPanels';
import { useAuth } from '@/stores/authStore';

function ScoreSubjectRecordsPanel({ canManage }: { canManage: boolean }) {
  const [items, setItems] = useState<ScoreSubjectRecordItem[]>([]);
  const [subjects, setSubjects] = useState<ScoreSubjectItem[]>([]);
  const [students, setStudents] = useState<OrgStudentListItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);

  const [subjectId, setSubjectId] = useState<number | undefined>();
  const [semester, setSemester] = useState('');
  const [queryParams, setQueryParams] = useState<{ subjectId?: number; semester?: string }>({});
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<UpsertScoreSubjectRecordPayload>();

  const loadRecords = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listSubjectRecordsApi({ ...queryParams, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载成绩失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [queryParams, page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadRecords(controller.signal);
    return () => controller.abort();
  }, [loadRecords]);

  useEffect(() => {
    const controller = new AbortController();
    listSubjectsApi({ page: 1, size: 100 }, controller.signal)
      .then((res) => setSubjects(res.data.items))
      .catch(() => {});
    return () => controller.abort();
  }, []);

  const openUpsertModal = async (record: ScoreSubjectRecordItem | null) => {
    setModalOpen(true);
    if (students.length === 0) {
      try {
        const res = await listStudentsApi({ page: 1, size: 100 });
        setStudents(res.data.items);
      } catch {
        // ignore
      }
    }
    if (record) {
      form.setFieldsValue({
        studentId: record.studentId,
        subjectId: record.subjectId,
        semester: record.semester,
        score: record.score,
      });
    } else {
      form.resetFields();
      form.setFieldsValue({ semester: '2024-2025-1' });
    }
  };

  const handleSave = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      await upsertSubjectRecordApi(values);
      message.success('成绩保存成功');
      setModalOpen(false);
      form.resetFields();
      await loadRecords();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteSubjectRecordApi(id);
      message.success('成绩已软删除');
      await loadRecords();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const columns: ColumnsType<ScoreSubjectRecordItem> = [
    { title: '学号', dataIndex: 'studentNo', width: 130 },
    { title: '姓名', dataIndex: 'studentName', width: 100 },
    { title: '班级', dataIndex: 'className', width: 130 },
    { title: '科目', dataIndex: 'subjectName' },
    { title: '学期', dataIndex: 'semester', width: 130 },
    { title: '成绩', dataIndex: 'score', width: 90 },
    ...(canManage
      ? [
          {
            title: '操作',
            key: 'action',
            width: 140,
            render: (_: unknown, record: ScoreSubjectRecordItem) => (
              <Space size={8}>
                <Button type="link" size="small" onClick={() => void openUpsertModal(record)}>
                  编辑
                </Button>
                <Popconfirm title="确认软删除该成绩记录？" onConfirm={() => handleDelete(record.id)}>
                  <Button type="link" size="small" danger>
                    删除
                  </Button>
                </Popconfirm>
              </Space>
            ),
          },
        ]
      : []),
  ];

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <BaseFilterBar
        loading={loading}
        onSearch={() => {
          setPage(1);
          setQueryParams({ subjectId, semester: semester.trim() || undefined });
        }}
        onReset={() => {
          setSubjectId(undefined);
          setSemester('');
          setQueryParams({});
          setPage(1);
        }}
      >
        <BaseFilterField label="科目">
          <Select
            placeholder="全部科目"
            allowClear
            value={subjectId}
            onChange={setSubjectId}
            style={{ width: 180 }}
            options={subjects.map((s) => ({ label: s.subjectName, value: s.id }))}
          />
        </BaseFilterField>
        <BaseFilterField label="学期">
          <Input
            placeholder="如 2024-2025-1"
            value={semester}
            onChange={(e) => setSemester(e.target.value)}
            allowClear
            style={{ width: 160 }}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<ScoreSubjectRecordItem>
        rowKey="id"
        title="学生单科成绩"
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
          canManage ? (
            <Button type="primary" icon={<PlusOutlined />} onClick={() => void openUpsertModal(null)}>
              录入成绩
            </Button>
          ) : undefined
        }
      />

      <Modal
        title="录入 / 更新单科成绩"
        open={modalOpen}
        onOk={handleSave}
        onCancel={() => {
          setModalOpen(false);
          form.resetFields();
        }}
        confirmLoading={submitting}
        okButtonProps={{ disabled: submitting }}
        destroyOnHidden
      >
        <Form<UpsertScoreSubjectRecordPayload> form={form} layout="vertical">
          <Form.Item name="studentId" label="学生" rules={[{ required: true, message: '请选择学生' }]}>
            <Select
              showSearch
              optionFilterProp="label"
              disabled={submitting}
              options={students.map((s) => ({ label: `${s.name} (${s.studentNo})`, value: s.id }))}
            />
          </Form.Item>
          <Form.Item name="subjectId" label="科目" rules={[{ required: true, message: '请选择科目' }]}>
            <Select
              showSearch
              optionFilterProp="label"
              disabled={submitting}
              options={subjects.map((s) => ({ label: s.subjectName, value: s.id }))}
            />
          </Form.Item>
          <Form.Item name="semester" label="学期" rules={[{ required: true, message: '请输入学期' }]}>
            <Input disabled={submitting} placeholder="例如 2024-2025-1" />
          </Form.Item>
          <Form.Item name="score" label="成绩（0~150）" rules={[{ required: true, message: '请输入成绩' }]}>
            <InputNumber min={0} max={150} precision={2} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}

function ScoreImportBatchPanel() {
  const [batches, setBatches] = useState<ScoreImportBatchItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);

  const [importModalOpen, setImportModalOpen] = useState(false);
  const [importing, setImporting] = useState(false);
  const [fileList, setFileList] = useState<UploadFile[]>([]);
  const [importForm] = Form.useForm<{ semester: string; className?: string }>();

  const [detailOpen, setDetailOpen] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [batchDetail, setBatchDetail] = useState<ScoreImportBatchDetail | null>(null);

  const loadBatches = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listImportBatchesApi({ page, size }, signal);
        setBatches(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载导入批次失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadBatches(controller.signal);
    return () => controller.abort();
  }, [loadBatches]);

  const handleDownloadTemplate = () => {
    const csv = '\uFEFF学号,科目名,成绩\n20240101,高等数学,92.5\n20240102,高等数学,86.0\n';
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = 'score-import-template.csv';
    link.click();
    URL.revokeObjectURL(url);
  };

  const handleUploadCsv = async () => {
    if (importing) return;
    try {
      const values = await importForm.validateFields();
      const rawFile = fileList[0]?.originFileObj;
      if (!rawFile) {
        message.warning('请先选择 CSV 文件');
        return;
      }
      setImporting(true);
      const res = await uploadScoreCsvApi(values.semester.trim(), values.className?.trim(), rawFile);
      message.success(
        `导入完成：新增 ${res.data.batch.createdScoreCount} 条，更新 ${res.data.batch.updatedScoreCount} 条，未变更 ${res.data.batch.unchangedScoreCount} 条`,
      );
      setImportModalOpen(false);
      setFileList([]);
      importForm.resetFields();
      await loadBatches();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setImporting(false);
    }
  };

  const handleOpenDetail = async (batchId: string) => {
    setDetailOpen(true);
    setDetailLoading(true);
    try {
      const res = await getImportBatchDetailApi(batchId);
      setBatchDetail(res.data);
    } catch (err) {
      message.error(err instanceof Error ? err.message : '加载批次明细失败');
    } finally {
      setDetailLoading(false);
    }
  };

  const handleUndo = async (batchId: string) => {
    try {
      const res = await undoImportBatchApi(batchId);
      message.success(
        `${res.data.notice}（回滚 ${res.data.rolledBackCount} 条，删除新建 ${res.data.deletedCount} 条）`,
      );
      await loadBatches();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '撤销失败');
    }
  };

  const columns: ColumnsType<ScoreImportBatchItem> = [
    { title: '批次号', dataIndex: 'id', width: 170 },
    { title: '学期', dataIndex: 'semester', width: 120 },
    { title: '班级备注', dataIndex: 'className', width: 120, render: (v: string | null) => v || '-' },
    { title: '新增', dataIndex: 'createdScoreCount', width: 70 },
    { title: '更新', dataIndex: 'updatedScoreCount', width: 70 },
    { title: '未变', dataIndex: 'unchangedScoreCount', width: 70 },
    { title: '错误', dataIndex: 'errorCount', width: 70 },
    {
      title: '状态',
      dataIndex: 'undone',
      width: 95,
      render: (undone: boolean) =>
        undone ? <Tag color="default">已撤销</Tag> : <Tag color="green">已生效</Tag>,
    },
    { title: '操作人', dataIndex: 'createdByName', width: 100 },
    {
      title: '操作',
      key: 'action',
      width: 150,
      render: (_: unknown, record: ScoreImportBatchItem) => (
        <Space size={8}>
          <Button type="link" size="small" onClick={() => void handleOpenDetail(record.id)}>
            明细
          </Button>
          <Popconfirm
            title="确认整批撤销？撤销后将严格回滚分数并提示重算综测快照。"
            onConfirm={() => handleUndo(record.id)}
            disabled={record.undone}
          >
            <Button
              type="link"
              size="small"
              danger
              icon={<RollbackOutlined />}
              disabled={record.undone}
            >
              撤销
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  const detailColumns: ColumnsType<ScoreImportDetailRow> = [
    { title: '学号', dataIndex: 'studentNo', width: 120 },
    { title: '姓名', dataIndex: 'studentName', width: 90 },
    { title: '科目', dataIndex: 'subjectName' },
    {
      title: '变更类型',
      dataIndex: 'actionType',
      width: 100,
      render: (type: string) => {
        const color = type === 'CREATED' ? 'green' : type === 'UPDATED' ? 'blue' : 'default';
        return <Tag color={color}>{type}</Tag>;
      },
    },
    { title: '原成绩', dataIndex: 'previousScore', width: 90, render: (v: number | null) => v ?? '-' },
    { title: '新成绩', dataIndex: 'currentScore', width: 90, render: (v: number | null) => v ?? '-' },
  ];

  return (
    <>
      <BaseDataTable<ScoreImportBatchItem>
        rowKey="id"
        title="成绩批量导入批次（支持整批撤销）"
        loading={loading}
        columns={columns}
        dataSource={batches}
        page={page}
        size={size}
        total={total}
        onPageChange={(nextPage, nextSize) => {
          setPage(nextPage);
          setSize(nextSize);
        }}
        actions={
          <Space>
            <Button icon={<DownloadOutlined />} onClick={handleDownloadTemplate}>
              下载 CSV 模板
            </Button>
            <Button
              type="primary"
              icon={<UploadOutlined />}
              onClick={() => {
                importForm.resetFields();
                importForm.setFieldsValue({ semester: '2024-2025-1' });
                setFileList([]);
                setImportModalOpen(true);
              }}
            >
              CSV 批量导入
            </Button>
          </Space>
        }
      />

      <Modal
        title="CSV 批量导入成绩"
        open={importModalOpen}
        onOk={handleUploadCsv}
        onCancel={() => {
          setImportModalOpen(false);
          setFileList([]);
          importForm.resetFields();
        }}
        confirmLoading={importing}
        okButtonProps={{ disabled: importing }}
        destroyOnHidden
      >
        <Alert
          type="info"
          showIcon
          message="CSV 文件列格式：学号,科目名,成绩（UTF-8 编码，第一行为表头，缺失科目将自动建档并留痕）。"
          style={{ marginBottom: 16 }}
        />
        <Form form={importForm} layout="vertical">
          <Form.Item name="semester" label="学期" rules={[{ required: true, message: '请输入学期' }]}>
            <Input disabled={importing} placeholder="如 2024-2025-1" />
          </Form.Item>
          <Form.Item name="className" label="班级备注（选填）">
            <Input disabled={importing} placeholder="如 软工2401" />
          </Form.Item>
          <Form.Item label="选择 CSV 文件" required>
            <Upload
              accept=".csv,text/csv"
              maxCount={1}
              fileList={fileList}
              beforeUpload={() => false}
              onChange={({ fileList: nextList }) => setFileList(nextList)}
              disabled={importing}
            >
              <Button icon={<UploadOutlined />} disabled={importing}>
                选择文件
              </Button>
            </Upload>
          </Form.Item>
        </Form>
      </Modal>

      <Drawer
        title={batchDetail ? `导入明细 · ${batchDetail.batch.id}` : '导入明细'}
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        width={720}
      >
        <Table<ScoreImportDetailRow>
          rowKey="id"
          loading={detailLoading}
          columns={detailColumns}
          dataSource={batchDetail?.items ?? []}
          pagination={{ pageSize: 20 }}
          size="small"
        />
      </Drawer>
    </>
  );
}

export function ScoreImportPage() {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState('records');

  const isAdmin = user?.role === 'ADMIN';
  const canManage = user?.role === 'ADMIN' || user?.role === 'TEACHER';

  const tabItems = useMemo(() => {
    const list = [
      {
        key: 'records',
        label: '单科成绩',
        children: <ScoreSubjectRecordsPanel canManage={canManage} />,
      },
    ];
    if (canManage) {
      list.push(
        {
          key: 'imports',
          label: '批量导入与撤销',
          children: <ScoreImportBatchPanel />,
        },
        {
          key: 'subjects',
          label: '科目字典',
          children: <ScoreSubjectPanel canEdit={canManage} canDelete={isAdmin} />,
        },
      );
    }
    if (isAdmin) {
      list.push({
        key: 'years',
        label: '学年管理',
        children: <ScoreAcademicYearPanel canManage={isAdmin} />,
      });
    }
    return list;
  }, [isAdmin, canManage]);

  return (
    <BasePageTabs
      activeKey={activeTab}
      onChange={setActiveTab}
      destroyOnHidden
      items={tabItems}
    />
  );
}
