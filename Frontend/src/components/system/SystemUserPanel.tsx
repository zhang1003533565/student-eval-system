import { useCallback, useEffect, useState } from 'react';
import { Button, Form, Input, Modal, Select, Space, Tag, message } from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { PlusOutlined } from '@ant-design/icons';
import { createSysUserApi, listSysUsersApi } from '@/api/systemUsers';
import type { CreateSysUserPayload, SysUserListItem } from '@/api/systemUsers';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';
import type { RoleCode } from '@/types/common';

const ROLE_OPTIONS: { label: string; value: RoleCode }[] = [
  { label: '辅导员 / 导师 (TEACHER)', value: 'TEACHER' },
  { label: '系统管理员 (ADMIN)', value: 'ADMIN' },
  { label: '班委 (COMMITTEE)', value: 'COMMITTEE' },
  { label: '学生 (STUDENT)', value: 'STUDENT' },
];

const ROLE_TAG: Record<RoleCode, { label: string; color: string }> = {
  ADMIN: { label: '管理员', color: 'red' },
  TEACHER: { label: '辅导员 / 导师', color: 'blue' },
  COMMITTEE: { label: '班委', color: 'orange' },
  STUDENT: { label: '学生', color: 'green' },
};

export function SystemUserPanel() {
  const [items, setItems] = useState<SysUserListItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [roleFilter, setRoleFilter] = useState<RoleCode | undefined>();
  const [queryRole, setQueryRole] = useState<RoleCode | undefined>();
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [form] = Form.useForm<CreateSysUserPayload>();

  const loadUsers = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listSysUsersApi({ role: queryRole, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) {
          message.error(err instanceof Error ? err.message : '加载系统账号失败');
        }
      } finally {
        if (!signal?.aborted) {
          setLoading(false);
        }
      }
    },
    [queryRole, page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadUsers(controller.signal);
    return () => controller.abort();
  }, [loadUsers]);

  const openCreateModal = () => {
    form.resetFields();
    form.setFieldsValue({ role: 'TEACHER' });
    setModalOpen(true);
  };

  const handleCreate = async () => {
    if (submitting) return;
    try {
      const values = await form.validateFields();
      setSubmitting(true);
      await createSysUserApi(values);
      message.success('账号创建成功');
      setModalOpen(false);
      form.resetFields();
      await loadUsers();
    } catch (err) {
      if (err instanceof Error) {
        message.error(err.message);
      }
    } finally {
      setSubmitting(false);
    }
  };

  const columns: ColumnsType<SysUserListItem> = [
    { title: 'ID', dataIndex: 'id', width: 80 },
    { title: '登录账号', dataIndex: 'username', width: 160 },
    {
      title: '姓名 / 昵称',
      dataIndex: 'nickname',
      width: 160,
      render: (val: string | null) => val || '-',
    },
    {
      title: '角色',
      dataIndex: 'role',
      width: 140,
      render: (val: RoleCode) => {
        const meta = ROLE_TAG[val];
        return meta ? <Tag color={meta.color}>{meta.label}</Tag> : <Tag>{val}</Tag>;
      },
    },
    {
      title: '首次改密状态',
      dataIndex: 'passwordResetRequired',
      width: 140,
      render: (val: boolean) =>
        val ? <Tag color="warning">待首次改密</Tag> : <Tag color="default">正常</Tag>,
    },
    {
      title: '创建时间',
      dataIndex: 'createdAt',
      render: (val: string) => (val ? val.replace('T', ' ').slice(0, 19) : '-'),
    },
  ];

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <BaseFilterBar
        onSearch={() => {
          setQueryRole(roleFilter);
          setPage(1);
        }}
        onReset={() => {
          setRoleFilter(undefined);
          setQueryRole(undefined);
          setPage(1);
        }}
      >
        <BaseFilterField label="角色">
          <Select
            placeholder="全部角色"
            allowClear
            style={{ width: 200 }}
            value={roleFilter}
            onChange={setRoleFilter}
            options={ROLE_OPTIONS}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<SysUserListItem>
        title="教师与系统账号列表"
        rowKey="id"
        columns={columns}
        dataSource={items}
        loading={loading}
        page={page}
        size={size}
        total={total}
        onPageChange={(nextPage, nextSize) => {
          setPage(nextPage);
          setSize(nextSize);
        }}
        actions={
          <Button type="primary" icon={<PlusOutlined />} onClick={openCreateModal}>
            新增教师 / 账号
          </Button>
        }
      />

      <Modal
        title="新增教师 / 系统账号"
        open={modalOpen}
        onOk={handleCreate}
        onCancel={() => {
          if (!submitting) {
            setModalOpen(false);
          }
        }}
        confirmLoading={submitting}
        destroyOnHidden
      >
        <Form form={form} layout="vertical">
          <Form.Item
            name="role"
            label="账号角色"
            rules={[{ required: true, message: '请选择账号角色' }]}
          >
            <Select options={ROLE_OPTIONS} disabled={submitting} />
          </Form.Item>
          <Form.Item
            name="username"
            label="登录账号（工号 / 用户名）"
            rules={[
              { required: true, message: '请输入登录账号' },
              { max: 64, message: '登录账号不能超过 64 位' },
            ]}
          >
            <Input placeholder="例如：T2026001" disabled={submitting} />
          </Form.Item>
          <Form.Item
            name="nickname"
            label="姓名 / 昵称"
            rules={[
              { required: true, message: '请输入姓名' },
              { max: 64, message: '姓名不能超过 64 位' },
            ]}
          >
            <Input placeholder="例如：张老师" disabled={submitting} />
          </Form.Item>
          <Form.Item
            name="password"
            label="初始密码"
            rules={[
              { required: true, message: '请输入初始密码' },
              { min: 6, max: 64, message: '密码长度须在 6-64 位之间' },
            ]}
          >
            <Input.Password placeholder="至少 6 位，首次登录将提示修改" disabled={submitting} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}
