import { useCallback, useEffect, useState } from 'react';
import { Button, Form, Input, Modal, Popconfirm, Select, Space, Switch, Tag, message } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { PlusOutlined } from '@ant-design/icons';
import {
  createAcademicYearApi,
  createSubjectApi,
  deleteAcademicYearApi,
  deleteSubjectApi,
  listAcademicYearsApi,
  listSubjectsApi,
  setCurrentAcademicYearApi,
  updateSubjectApi,
} from '@/api/scoreImports';
import type {
  ScoreAcademicYearItem,
  ScoreAcademicYearPayload,
  ScoreSubjectItem,
  ScoreSubjectPayload,
} from '@/api/scoreImports';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';

export function ScoreAcademicYearPanel({ canManage }: { canManage: boolean }) {
  const [items, setItems] = useState<ScoreAcademicYearItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<ScoreAcademicYearPayload>();

  const loadData = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listAcademicYearsApi({ page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载学年失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadData(controller.signal);
    return () => controller.abort();
  }, [loadData]);

  const handleCreate = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      await createAcademicYearApi(values);
      message.success('学年创建成功');
      setModalOpen(false);
      form.resetFields();
      await loadData();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleSetCurrent = async (id: number) => {
    try {
      await setCurrentAcademicYearApi(id);
      message.success('已切换当前学年');
      await loadData();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '操作失败');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteAcademicYearApi(id);
      message.success('学年已删除');
      await loadData();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const columns: ColumnsType<ScoreAcademicYearItem> = [
    { title: '学年名称', dataIndex: 'name' },
    {
      title: '当前学年',
      dataIndex: 'isCurrent',
      width: 120,
      render: (val: boolean) => (val ? <Tag color="blue">当前学年</Tag> : <Tag>历史/备选</Tag>),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (val: string) => <Tag color={val === 'ACTIVE' ? 'green' : 'default'}>{val}</Tag>,
    },
    ...(canManage
      ? [
          {
            title: '操作',
            key: 'action',
            width: 190,
            render: (_: unknown, record: ScoreAcademicYearItem) => (
              <Space size={8}>
                {!record.isCurrent && (
                  <Button type="link" size="small" onClick={() => void handleSetCurrent(record.id)}>
                    设为当前
                  </Button>
                )}
                <Popconfirm title="确认软删除该学年？" onConfirm={() => handleDelete(record.id)}>
                  <Button type="link" size="small" danger disabled={record.isCurrent}>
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
    <>
      <BaseDataTable<ScoreAcademicYearItem>
        rowKey="id"
        title="学年字典"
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
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                form.resetFields();
                form.setFieldsValue({ status: 'ACTIVE', isCurrent: false });
                setModalOpen(true);
              }}
            >
              新增学年
            </Button>
          ) : undefined
        }
      />

      <Modal
        title="新增学年"
        open={modalOpen}
        onOk={handleCreate}
        onCancel={() => {
          setModalOpen(false);
          form.resetFields();
        }}
        confirmLoading={submitting}
        okButtonProps={{ disabled: submitting }}
        destroyOnHidden
      >
        <Form<ScoreAcademicYearPayload> form={form} layout="vertical">
          <Form.Item
            name="name"
            label="学年名称（如 2024-2025）"
            rules={[{ required: true, message: '请输入学年名称' }]}
          >
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="isCurrent" label="设为当前学年" valuePropName="checked">
            <Switch disabled={submitting} />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}

export function ScoreSubjectPanel({
  canEdit,
  canDelete,
}: {
  canEdit: boolean;
  canDelete: boolean;
}) {
  const [items, setItems] = useState<ScoreSubjectItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [keyword, setKeyword] = useState('');
  const [queryKeyword, setQueryKeyword] = useState('');
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ScoreSubjectItem | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<ScoreSubjectPayload>();

  const loadData = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listSubjectsApi({ keyword: queryKeyword || undefined, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载科目失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [queryKeyword, page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadData(controller.signal);
    return () => controller.abort();
  }, [loadData]);

  const handleSave = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      if (editing) {
        await updateSubjectApi(editing.id, values);
        message.success('科目更新成功');
      } else {
        await createSubjectApi(values);
        message.success('科目创建成功');
      }
      setModalOpen(false);
      setEditing(null);
      form.resetFields();
      await loadData();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteSubjectApi(id);
      message.success('科目已删除');
      await loadData();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const columns: ColumnsType<ScoreSubjectItem> = [
    { title: 'ID', dataIndex: 'id', width: 80 },
    { title: '科目名称', dataIndex: 'subjectName' },
    { title: '课程类别', dataIndex: 'category', width: 140, render: (v: string) => <Tag>{v}</Tag> },
    ...(canEdit || canDelete
      ? [
          {
            title: '操作',
            key: 'action',
            width: 150,
            render: (_: unknown, record: ScoreSubjectItem) => (
              <Space size={8}>
                {canEdit && (
                  <Button
                    type="link"
                    size="small"
                    onClick={() => {
                      setEditing(record);
                      form.setFieldsValue({
                        subjectName: record.subjectName,
                        category: record.category,
                      });
                      setModalOpen(true);
                    }}
                  >
                    编辑
                  </Button>
                )}
                {canDelete && (
                  <Popconfirm title="确认软删除该科目？" onConfirm={() => handleDelete(record.id)}>
                    <Button type="link" size="small" danger>
                      删除
                    </Button>
                  </Popconfirm>
                )}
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
          setQueryKeyword(keyword.trim());
        }}
        onReset={() => {
          setKeyword('');
          setQueryKeyword('');
          setPage(1);
        }}
      >
        <BaseFilterField label="科目名称">
          <Input
            placeholder="请输入关键词"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            allowClear
            style={{ width: 200 }}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<ScoreSubjectItem>
        rowKey="id"
        title="科目主表"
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
          canEdit ? (
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                setEditing(null);
                form.resetFields();
                form.setFieldsValue({ category: 'REQUIRED' });
                setModalOpen(true);
              }}
            >
              新增科目
            </Button>
          ) : undefined
        }
      />

      <Modal
        title={editing ? '编辑科目' : '新增科目'}
        open={modalOpen}
        onOk={handleSave}
        onCancel={() => {
          setModalOpen(false);
          setEditing(null);
          form.resetFields();
        }}
        confirmLoading={submitting}
        okButtonProps={{ disabled: submitting }}
        destroyOnHidden
      >
        <Form<ScoreSubjectPayload> form={form} layout="vertical">
          <Form.Item
            name="subjectName"
            label="科目名称"
            rules={[{ required: true, message: '请输入科目名称' }]}
          >
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="category" label="课程类别">
            <Select
              disabled={submitting}
              options={[
                { label: '必修课 (REQUIRED)', value: 'REQUIRED' },
                { label: '选修课 (ELECTIVE)', value: 'ELECTIVE' },
                { label: '体育课 (PHYSICAL)', value: 'PHYSICAL' },
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}
