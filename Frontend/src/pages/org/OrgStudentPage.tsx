import { useCallback, useEffect, useMemo, useState } from 'react';
import { Button, Form, Input, Modal, Popconfirm, Select, Space, Tag, message } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { PlusOutlined } from '@ant-design/icons';
import { listUserOptionsApi } from '@/api/auth';
import type { SysUserOption } from '@/api/auth';
import {
  createStudentApi,
  deleteStudentApi,
  listClassesApi,
  listStudentsApi,
  updateStudentApi,
} from '@/api/orgStudents';
import type {
  CreateOrgStudentPayload,
  OrgClassItem,
  OrgStudentListItem,
  UpdateOrgStudentPayload,
} from '@/api/orgStudents';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';
import { BasePageTabs } from '@/components/base/BasePageTabs';
import {
  OrgClassPanel,
  OrgCollegePanel,
  OrgGradePanel,
  OrgMajorPanel,
} from '@/components/org/OrgStructurePanels';
import { StudentProfilePanel } from '@/components/org/StudentProfilePanel';
import { SystemUserPanel } from '@/components/system/SystemUserPanel';
import { useAuth } from '@/stores/authStore';
import type { EducationLevel, RoleCode } from '@/types/common';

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

interface StudentFormValues {
  studentNo: string;
  name: string;
  classId: number;
  teacherId?: number | null;
  advisorId?: number | null;
  educationLevel: EducationLevel;
  phone?: string;
  accountRole?: RoleCode;
}

function OrgStudentListPanel({ canManage }: { canManage: boolean }) {
  const { user } = useAuth();
  const [items, setItems] = useState<OrgStudentListItem[]>([]);
  const [classes, setClasses] = useState<OrgClassItem[]>([]);
  const [teachers, setTeachers] = useState<SysUserOption[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);

  const [classId, setClassId] = useState<number | undefined>();
  const [educationLevel, setEducationLevel] = useState<EducationLevel | undefined>();
  const [keyword, setKeyword] = useState('');
  const [queryParams, setQueryParams] = useState<{
    classId?: number;
    educationLevel?: EducationLevel;
    keyword?: string;
  }>({});
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<OrgStudentListItem | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<StudentFormValues>();

  const loadStudents = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listStudentsApi({ ...queryParams, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) {
          message.error(err instanceof Error ? err.message : '加载学生列表失败');
        }
      } finally {
        if (!signal?.aborted) {
          setLoading(false);
        }
      }
    },
    [queryParams, page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadStudents(controller.signal);
    return () => controller.abort();
  }, [loadStudents]);

  useEffect(() => {
    if (!user || user.role === 'STUDENT') {
      return;
    }
    const controller = new AbortController();
    listClassesApi({ page: 1, size: 100 }, controller.signal)
      .then((res) => setClasses(res.data.items))
      .catch(() => {});
    return () => controller.abort();
  }, [user]);

  const openModal = async (record: OrgStudentListItem | null) => {
    setEditing(record);
    setModalOpen(true);
    if (teachers.length === 0) {
      try {
        const res = await listUserOptionsApi('TEACHER');
        setTeachers(res.data);
      } catch {
        // ignore option load error
      }
    }
    if (record) {
      form.setFieldsValue({
        studentNo: record.studentNo,
        name: record.name,
        classId: record.classId,
        teacherId: record.teacherId,
        advisorId: record.advisorId,
        educationLevel: record.educationLevel,
        phone: record.phone ?? undefined,
      });
    } else {
      form.resetFields();
      form.setFieldsValue({ educationLevel: 'UNDERGRAD', accountRole: 'STUDENT' });
    }
  };

  const handleSave = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      if (editing) {
        const payload: UpdateOrgStudentPayload = {
          name: values.name.trim(),
          classId: values.classId,
          teacherId: values.teacherId ?? null,
          advisorId: values.advisorId ?? null,
          educationLevel: values.educationLevel,
          phone: values.phone?.trim() || undefined,
        };
        await updateStudentApi(editing.id, payload);
        message.success('学生档案更新成功');
      } else {
        const payload: CreateOrgStudentPayload = {
          studentNo: values.studentNo.trim(),
          name: values.name.trim(),
          classId: values.classId,
          teacherId: values.teacherId ?? null,
          advisorId: values.advisorId ?? null,
          educationLevel: values.educationLevel,
          phone: values.phone?.trim() || undefined,
          accountRole: values.accountRole ?? 'STUDENT',
        };
        await createStudentApi(payload);
        message.success('学生档案创建成功（默认初始密码为学号）');
      }
      setModalOpen(false);
      setEditing(null);
      form.resetFields();
      await loadStudents();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await deleteStudentApi(id);
      message.success('学生档案已软删除');
      await loadStudents();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '删除失败');
    }
  };

  const columns: ColumnsType<OrgStudentListItem> = [
    { title: '学号', dataIndex: 'studentNo', width: 140 },
    { title: '姓名', dataIndex: 'name', width: 110 },
    { title: '班级', dataIndex: 'className', width: 140 },
    { title: '年级', dataIndex: 'grade', width: 90 },
    {
      title: '培养层次',
      dataIndex: 'educationLevel',
      width: 100,
      render: (val: EducationLevel) => {
        const tag = EDUCATION_LEVEL_TAG[val];
        return <Tag color={tag.color}>{tag.label}</Tag>;
      },
    },
    { title: '辅导员', dataIndex: 'teacherName', width: 110, render: (v: string | null) => v || '-' },
    { title: '研究生导师', dataIndex: 'advisorName', width: 110, render: (v: string | null) => v || '-' },
    { title: '联系电话', dataIndex: 'phone', width: 130, render: (v: string | null) => v || '-' },
    ...(canManage
      ? [
          {
            title: '操作',
            key: 'action',
            width: 140,
            render: (_: unknown, record: OrgStudentListItem) => (
              <Space size={8}>
                <Button type="link" size="small" onClick={() => void openModal(record)}>
                  编辑
                </Button>
                <Popconfirm title="确认软删除该学生档案？" onConfirm={() => handleDelete(record.id)}>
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
          setQueryParams({
            classId,
            educationLevel,
            keyword: keyword.trim() || undefined,
          });
        }}
        onReset={() => {
          setClassId(undefined);
          setEducationLevel(undefined);
          setKeyword('');
          setQueryParams({});
          setPage(1);
        }}
      >
        {user?.role !== 'STUDENT' && (
          <BaseFilterField label="班级">
            <Select
              placeholder="全部班级"
              allowClear
              value={classId}
              onChange={setClassId}
              style={{ width: 180 }}
              options={classes.map((c) => ({ label: `${c.name} (${c.grade})`, value: c.id }))}
            />
          </BaseFilterField>
        )}
        <BaseFilterField label="培养层次">
          <Select
            placeholder="全部层次"
            allowClear
            value={educationLevel}
            onChange={setEducationLevel}
            style={{ width: 140 }}
            options={EDUCATION_LEVEL_OPTIONS}
          />
        </BaseFilterField>
        <BaseFilterField label="学号 / 姓名">
          <Input
            placeholder="请输入学号或姓名"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            allowClear
            style={{ width: 200 }}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<OrgStudentListItem>
        rowKey="id"
        title="学生学籍列表"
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
              新增学生
            </Button>
          ) : undefined
        }
      />

      <Modal
        title={editing ? '编辑学生学籍' : '新增学生学籍'}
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
        <Form<StudentFormValues> form={form} layout="vertical">
          <Form.Item
            name="studentNo"
            label="学号"
            rules={[{ required: true, message: '请输入学号' }]}
          >
            <Input disabled={submitting || Boolean(editing)} placeholder="学号将作为默认登录账号" />
          </Form.Item>
          <Form.Item name="name" label="学生姓名" rules={[{ required: true, message: '请输入学生姓名' }]}>
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="classId" label="所属班级" rules={[{ required: true, message: '请选择所属班级' }]}>
            <Select
              disabled={submitting}
              options={classes.map((c) => ({ label: `${c.name} (${c.grade})`, value: c.id }))}
            />
          </Form.Item>
          <Form.Item
            name="educationLevel"
            label="培养层次"
            rules={[{ required: true, message: '请选择培养层次' }]}
          >
            <Select disabled={submitting} options={EDUCATION_LEVEL_OPTIONS} />
          </Form.Item>
          {!editing && (
            <Form.Item name="accountRole" label="账号角色">
              <Select
                disabled={submitting}
                options={[
                  { label: '普通学生 (STUDENT)', value: 'STUDENT' },
                  { label: '班委 (COMMITTEE)', value: 'COMMITTEE' },
                ]}
              />
            </Form.Item>
          )}
          <Form.Item name="teacherId" label="负责辅导员">
            <Select
              allowClear
              disabled={submitting}
              placeholder="默认继承班级辅导员"
              options={teachers.map((t) => ({
                label: t.nickname ? `${t.nickname} (${t.username})` : t.username,
                value: t.id,
              }))}
            />
          </Form.Item>
          <Form.Item name="advisorId" label="研究生导师（本科生可留空）">
            <Select
              allowClear
              disabled={submitting}
              placeholder="硕士/博士生可指定指导教师"
              options={teachers.map((t) => ({
                label: t.nickname ? `${t.nickname} (${t.username})` : t.username,
                value: t.id,
              }))}
            />
          </Form.Item>
          <Form.Item name="phone" label="联系电话">
            <Input disabled={submitting} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}

export function OrgStudentPage() {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState('students');

  const isAdmin = user?.role === 'ADMIN';
  const isStudent = user?.role === 'STUDENT';
  const canManageStudents = user?.role === 'ADMIN' || user?.role === 'TEACHER';

  const tabItems = useMemo(() => {
    const list = [
      {
        key: 'students',
        label: '学生学籍',
        children: <OrgStudentListPanel canManage={canManageStudents} />,
      },
    ];
    if (isAdmin || user?.role === 'TEACHER') {
      list.push({
        key: 'classes',
        label: '班级管理',
        children: <OrgClassPanel canManage={user?.role === 'TEACHER'} />,
      });
    }
    if (isAdmin) {
      list.push(
        {
          key: 'users',
          label: '教师与账号',
          children: <SystemUserPanel />,
        },
        {
          key: 'colleges',
          label: '学院管理',
          children: <OrgCollegePanel canManage={isAdmin} />,
        },
        {
          key: 'majors',
          label: '专业管理',
          children: <OrgMajorPanel canManage={isAdmin} />,
        },
        {
          key: 'grades',
          label: '年级字典',
          children: <OrgGradePanel canManage={isAdmin} />,
        },
      );
    }
    return list;
  }, [isAdmin, canManageStudents, user?.role]);

  if (isStudent) {
    return <StudentProfilePanel />;
  }

  return (
    <BasePageTabs
      activeKey={activeTab}
      onChange={setActiveTab}
      destroyOnHidden
      items={tabItems}
    />
  );
}
