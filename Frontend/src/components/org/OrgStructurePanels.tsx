import { useCallback, useEffect, useState } from 'react';
import { Button, Form, Input, Modal, Popconfirm, Select, Space, Tag, message } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { PlusOutlined } from '@ant-design/icons';
import { listUserOptionsApi } from '@/api/auth';
import type { SysUserOption } from '@/api/auth';
import {
  createClassApi,
  createCollegeApi,
  createGradeApi,
  createMajorApi,
  deleteClassApi,
  deleteCollegeApi,
  deleteGradeApi,
  deleteMajorApi,
  listClassesApi,
  listCollegesApi,
  listGradesApi,
  listMajorsApi,
  updateClassApi,
  updateCollegeApi,
  updateGradeApi,
  updateMajorApi,
} from '@/api/orgStudents';
import type {
  OrgClassItem,
  OrgClassPayload,
  OrgCollegeItem,
  OrgCollegePayload,
  OrgGradeItem,
  OrgGradePayload,
  OrgMajorItem,
  OrgMajorPayload,
} from '@/api/orgStudents';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';
import type { EducationLevel } from '@/types/common';

const EDUCATION_LEVEL_OPTIONS: { label: string; value: EducationLevel }[] = [
  { label: '本科', value: 'UNDERGRAD' },
  { label: '硕士', value: 'MASTER' },
  { label: '博士', value: 'PHD' },
];

const EDUCATION_LEVEL_TAG: Record<EducationLevel, { label: string; color: string }> = {
  UNDERGRAD: { label: '本科', color: 'blue' },
  MASTER: { label: '硕士', color: 'purple' },
  PHD: { label: '博士', color: 'geekblue' },
};

export function OrgCollegePanel({ canManage }: { canManage: boolean }) {
  const [items, setItems] = useState<OrgCollegeItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [keyword, setKeyword] = useState('');
  const [queryKeyword, setQueryKeyword] = useState('');
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<OrgCollegeItem | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<OrgCollegePayload>();

  const loadData = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listCollegesApi({ keyword: queryKeyword || undefined, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!(signal?.aborted)) {
          message.error(err instanceof Error ? err.message : '加载学院失败');
        }
      } finally {
        if (!(signal?.aborted)) {
          setLoading(false);
        }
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
        await updateCollegeApi(editing.id, values);
        message.success('学院更新成功');
      } else {
        await createCollegeApi(values);
        message.success('学院创建成功');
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
      await deleteCollegeApi(id);
      message.success('学院已删除');
      await loadData();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const columns: ColumnsType<OrgCollegeItem> = [
    { title: 'ID', dataIndex: 'id', width: 80 },
    { title: '学院名称', dataIndex: 'name' },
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
            width: 150,
            render: (_: unknown, record: OrgCollegeItem) => (
              <Space size={8}>
                <Button
                  type="link"
                  size="small"
                  onClick={() => {
                    setEditing(record);
                    form.setFieldsValue({ name: record.name, status: record.status });
                    setModalOpen(true);
                  }}
                >
                  编辑
                </Button>
                <Popconfirm title="确认软删除该学院？" onConfirm={() => handleDelete(record.id)}>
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
          setQueryKeyword(keyword.trim());
        }}
        onReset={() => {
          setKeyword('');
          setQueryKeyword('');
          setPage(1);
        }}
      >
        <BaseFilterField label="学院名称">
          <Input
            placeholder="请输入关键词"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            allowClear
            style={{ width: 200 }}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<OrgCollegeItem>
        rowKey="id"
        title="学院列表"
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
                setEditing(null);
                form.resetFields();
                form.setFieldsValue({ status: 'ACTIVE' });
                setModalOpen(true);
              }}
            >
              新增学院
            </Button>
          ) : undefined
        }
      />

      <Modal
        title={editing ? '编辑学院' : '新增学院'}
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
        <Form<OrgCollegePayload> form={form} layout="vertical">
          <Form.Item name="name" label="学院名称" rules={[{ required: true, message: '请输入学院名称' }]}>
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select
              disabled={submitting}
              options={[
                { label: '启用 (ACTIVE)', value: 'ACTIVE' },
                { label: '停用 (INACTIVE)', value: 'INACTIVE' },
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}

export function OrgMajorPanel({ canManage }: { canManage: boolean }) {
  const [items, setItems] = useState<OrgMajorItem[]>([]);
  const [colleges, setColleges] = useState<OrgCollegeItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [collegeId, setCollegeId] = useState<number | undefined>();
  const [queryCollegeId, setQueryCollegeId] = useState<number | undefined>();
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<OrgMajorItem | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<OrgMajorPayload>();

  useEffect(() => {
    const controller = new AbortController();
    listCollegesApi({ page: 1, size: 100 }, controller.signal)
      .then((res) => setColleges(res.data.items))
      .catch(() => {});
    return () => controller.abort();
  }, []);

  const loadData = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listMajorsApi({ collegeId: queryCollegeId, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载专业失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [queryCollegeId, page, size],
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
        await updateMajorApi(editing.id, values);
        message.success('专业更新成功');
      } else {
        await createMajorApi(values);
        message.success('专业创建成功');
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
      await deleteMajorApi(id);
      message.success('专业已删除');
      await loadData();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const columns: ColumnsType<OrgMajorItem> = [
    { title: 'ID', dataIndex: 'id', width: 80 },
    { title: '所属学院', dataIndex: 'collegeName' },
    { title: '专业名称', dataIndex: 'name' },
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
            width: 150,
            render: (_: unknown, record: OrgMajorItem) => (
              <Space size={8}>
                <Button
                  type="link"
                  size="small"
                  onClick={() => {
                    setEditing(record);
                    form.setFieldsValue({
                      collegeId: record.collegeId,
                      name: record.name,
                      status: record.status,
                    });
                    setModalOpen(true);
                  }}
                >
                  编辑
                </Button>
                <Popconfirm title="确认软删除该专业？" onConfirm={() => handleDelete(record.id)}>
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
          setQueryCollegeId(collegeId);
        }}
        onReset={() => {
          setCollegeId(undefined);
          setQueryCollegeId(undefined);
          setPage(1);
        }}
      >
        <BaseFilterField label="所属学院">
          <Select
            placeholder="全部学院"
            allowClear
            value={collegeId}
            onChange={setCollegeId}
            style={{ width: 200 }}
            options={colleges.map((c) => ({ label: c.name, value: c.id }))}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<OrgMajorItem>
        rowKey="id"
        title="专业列表"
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
                setEditing(null);
                form.resetFields();
                form.setFieldsValue({ status: 'ACTIVE' });
                setModalOpen(true);
              }}
            >
              新增专业
            </Button>
          ) : undefined
        }
      />

      <Modal
        title={editing ? '编辑专业' : '新增专业'}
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
        <Form<OrgMajorPayload> form={form} layout="vertical">
          <Form.Item name="collegeId" label="所属学院" rules={[{ required: true, message: '请选择所属学院' }]}>
            <Select
              disabled={submitting}
              options={colleges.map((c) => ({ label: c.name, value: c.id }))}
            />
          </Form.Item>
          <Form.Item name="name" label="专业名称" rules={[{ required: true, message: '请输入专业名称' }]}>
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select
              disabled={submitting}
              options={[
                { label: '启用 (ACTIVE)', value: 'ACTIVE' },
                { label: '停用 (INACTIVE)', value: 'INACTIVE' },
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}

export function OrgGradePanel({ canManage }: { canManage: boolean }) {
  const [items, setItems] = useState<OrgGradeItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<OrgGradeItem | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<OrgGradePayload>();

  const loadData = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listGradesApi({ page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载年级失败');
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

  const handleSave = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      if (editing) {
        await updateGradeApi(editing.id, values);
        message.success('年级更新成功');
      } else {
        await createGradeApi(values);
        message.success('年级创建成功');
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
      await deleteGradeApi(id);
      message.success('年级已删除');
      await loadData();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const columns: ColumnsType<OrgGradeItem> = [
    { title: 'ID', dataIndex: 'id', width: 80 },
    { title: '年级名称', dataIndex: 'name' },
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
            width: 150,
            render: (_: unknown, record: OrgGradeItem) => (
              <Space size={8}>
                <Button
                  type="link"
                  size="small"
                  onClick={() => {
                    setEditing(record);
                    form.setFieldsValue({ name: record.name, status: record.status });
                    setModalOpen(true);
                  }}
                >
                  编辑
                </Button>
                <Popconfirm title="确认软删除该年级？" onConfirm={() => handleDelete(record.id)}>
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
    <>
      <BaseDataTable<OrgGradeItem>
        rowKey="id"
        title="年级字典"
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
                setEditing(null);
                form.resetFields();
                form.setFieldsValue({ status: 'ACTIVE' });
                setModalOpen(true);
              }}
            >
              新增年级
            </Button>
          ) : undefined
        }
      />

      <Modal
        title={editing ? '编辑年级' : '新增年级'}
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
        <Form<OrgGradePayload> form={form} layout="vertical">
          <Form.Item name="name" label="年级名称（如 2024级）" rules={[{ required: true, message: '请输入年级名称' }]}>
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="status" label="状态">
            <Select
              disabled={submitting}
              options={[
                { label: '启用 (ACTIVE)', value: 'ACTIVE' },
                { label: '停用 (INACTIVE)', value: 'INACTIVE' },
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>
    </>
  );
}

export function OrgClassPanel({ canManage }: { canManage: boolean }) {
  const [items, setItems] = useState<OrgClassItem[]>([]);
  const [colleges, setColleges] = useState<OrgCollegeItem[]>([]);
  const [majors, setMajors] = useState<OrgMajorItem[]>([]);
  const [teachers, setTeachers] = useState<SysUserOption[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [educationLevel, setEducationLevel] = useState<EducationLevel | undefined>();
  const [keyword, setKeyword] = useState('');
  const [queryParams, setQueryParams] = useState<{ educationLevel?: EducationLevel; keyword?: string }>({});
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<OrgClassItem | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<OrgClassPayload>();
  const selectedCollegeId = Form.useWatch('collegeId', form);

  const loadData = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listClassesApi({ ...queryParams, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载班级失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [queryParams, page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadData(controller.signal);
    return () => controller.abort();
  }, [loadData]);

  const loadFormOptions = async () => {
    const [collegeRes, majorRes, teacherRes] = await Promise.all([
      listCollegesApi({ page: 1, size: 100 }),
      listMajorsApi({ page: 1, size: 100 }),
      listUserOptionsApi('TEACHER'),
    ]);
    setColleges(collegeRes.data.items);
    setMajors(majorRes.data.items);
    setTeachers(teacherRes.data);
  };

  const openModal = async (record: OrgClassItem | null) => {
    setEditing(record);
    setModalOpen(true);
    try {
      await loadFormOptions();
    } catch {
      // ignore option error
    }
    if (record) {
      form.setFieldsValue({
        collegeId: record.collegeId,
        majorId: record.majorId,
        teacherId: record.teacherId,
        name: record.name,
        grade: record.grade,
        educationLevel: record.educationLevel,
        status: record.status,
      });
    } else {
      form.resetFields();
      form.setFieldsValue({ educationLevel: 'UNDERGRAD', status: 'ACTIVE' });
    }
  };

  const handleSave = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      if (editing) {
        await updateClassApi(editing.id, values);
        message.success('班级更新成功');
      } else {
        await createClassApi(values);
        message.success('班级创建成功');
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
      await deleteClassApi(id);
      message.success('班级已删除');
      await loadData();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const filteredMajors = selectedCollegeId
    ? majors.filter((m) => m.collegeId === selectedCollegeId)
    : majors;

  const columns: ColumnsType<OrgClassItem> = [
    { title: '班级名称', dataIndex: 'name' },
    { title: '年级', dataIndex: 'grade', width: 100 },
    { title: '学院', dataIndex: 'collegeName' },
    { title: '专业', dataIndex: 'majorName' },
    {
      title: '培养层次',
      dataIndex: 'educationLevel',
      width: 100,
      render: (val: EducationLevel) => {
        const tag = EDUCATION_LEVEL_TAG[val];
        return <Tag color={tag.color}>{tag.label}</Tag>;
      },
    },
    { title: '负责辅导员', dataIndex: 'teacherName', render: (v: string | null) => v || '-' },
    ...(canManage
      ? [
          {
            title: '操作',
            key: 'action',
            width: 150,
            render: (_: unknown, record: OrgClassItem) => (
              <Space size={8}>
                <Button type="link" size="small" onClick={() => void openModal(record)}>
                  编辑
                </Button>
                <Popconfirm title="确认软删除该班级？" onConfirm={() => handleDelete(record.id)}>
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
          setQueryParams({ educationLevel, keyword: keyword.trim() || undefined });
        }}
        onReset={() => {
          setEducationLevel(undefined);
          setKeyword('');
          setQueryParams({});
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
            style={{ width: 140 }}
          />
        </BaseFilterField>
        <BaseFilterField label="班级名称">
          <Input
            placeholder="请输入关键词"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            allowClear
            style={{ width: 200 }}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<OrgClassItem>
        rowKey="id"
        title="班级列表"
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
            <Button type="primary" icon={<PlusOutlined />} onClick={() => void openModal(null)}>
              新增班级
            </Button>
          ) : undefined
        }
      />

      <Modal
        title={editing ? '编辑班级' : '新增班级'}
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
        <Form<OrgClassPayload> form={form} layout="vertical">
          <Form.Item name="collegeId" label="所属学院" rules={[{ required: true, message: '请选择学院' }]}>
            <Select
              disabled={submitting}
              onChange={() => form.setFieldValue('majorId', undefined)}
              options={colleges.map((c) => ({ label: c.name, value: c.id }))}
            />
          </Form.Item>
          <Form.Item name="majorId" label="所属专业" rules={[{ required: true, message: '请选择专业' }]}>
            <Select
              disabled={submitting}
              options={filteredMajors.map((m) => ({ label: m.name, value: m.id }))}
            />
          </Form.Item>
          <Form.Item name="name" label="班级名称" rules={[{ required: true, message: '请输入班级名称' }]}>
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="grade" label="年级" rules={[{ required: true, message: '请输入年级（如 2024级）' }]}>
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="educationLevel" label="培养层次" rules={[{ required: true, message: '请选择培养层次' }]}>
            <Select disabled={submitting} options={EDUCATION_LEVEL_OPTIONS} />
          </Form.Item>
          <Form.Item name="teacherId" label="负责辅导员">
            <Select
              allowClear
              disabled={submitting}
              options={teachers.map((t) => ({
                label: t.nickname ? `${t.nickname} (${t.username})` : t.username,
                value: t.id,
              }))}
            />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}
