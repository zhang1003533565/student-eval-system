import { useMemo, useState } from 'react';
import { Button, Form, Input, Layout, Menu, Modal, Space, Tag, Typography, message } from 'antd';
import type { MenuProps } from 'antd';
import {
  ApartmentOutlined,
  AuditOutlined,
  BarChartOutlined,
  DashboardOutlined,
  FileExcelOutlined,
  FileTextOutlined,
  IdcardOutlined,
  KeyOutlined,
  LogoutOutlined,
} from '@ant-design/icons';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { changePasswordApi } from '@/api/auth';
import type { ChangePasswordPayload } from '@/api/auth';
import { useAuth } from '@/stores/authStore';
import type { RoleCode } from '@/types/common';

const { Header, Sider, Content } = Layout;

const ROLE_LABELS: Record<RoleCode, { text: string; color: string }> = {
  ADMIN: { text: '管理员', color: 'red' },
  TEACHER: { text: '辅导员/教师', color: 'blue' },
  COMMITTEE: { text: '班委', color: 'gold' },
  STUDENT: { text: '学生', color: 'green' },
};

function buildNavItems(role?: RoleCode): MenuProps['items'] {
  if (role === 'STUDENT') {
    return [
      { key: '/org/students', icon: <IdcardOutlined />, label: '我的学籍' },
      { key: '/score/imports', icon: <FileTextOutlined />, label: '我的成绩' },
      { key: '/extra/applications', icon: <AuditOutlined />, label: '我的加分申报' },
      { key: '/composite/snapshots', icon: <BarChartOutlined />, label: '我的综测结果' },
    ];
  }
  if (role === 'COMMITTEE') {
    return [
      { key: '/org/students', icon: <ApartmentOutlined />, label: '本班学籍' },
      { key: '/score/imports', icon: <FileTextOutlined />, label: '成绩查询' },
      { key: '/extra/applications', icon: <AuditOutlined />, label: '加分申报与初审' },
      { key: '/composite/snapshots', icon: <BarChartOutlined />, label: '综测榜单' },
    ];
  }
  if (role === 'TEACHER') {
    return [
      { key: '/org/students', icon: <ApartmentOutlined />, label: '组织与学籍' },
      { key: '/score/imports', icon: <FileExcelOutlined />, label: '成绩与导入' },
      { key: '/extra/applications', icon: <AuditOutlined />, label: '加分申报审批' },
      { key: '/composite/snapshots', icon: <BarChartOutlined />, label: '综测规则与榜单' },
    ];
  }
  return [
    { key: '/system/overview', icon: <DashboardOutlined />, label: '系统概览' },
    { key: '/org/students', icon: <ApartmentOutlined />, label: '组织与学籍' },
    { key: '/score/imports', icon: <FileExcelOutlined />, label: '成绩与导入' },
    { key: '/extra/applications', icon: <AuditOutlined />, label: '加分申报审批' },
    { key: '/composite/snapshots', icon: <BarChartOutlined />, label: '综测规则与榜单' },
  ];
}

export function AppLayout() {
  const location = useLocation();
  const navigate = useNavigate();
  const { user, logout, refreshMe } = useAuth();
  const [pwdModalOpen, setPwdModalOpen] = useState(false);
  const [pwdSubmitting, setPwdSubmitting] = useState(false);
  const [pwdForm] = Form.useForm<ChangePasswordPayload>();

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const handleChangePassword = async () => {
    if (pwdSubmitting) {
      return;
    }
    try {
      const values = await pwdForm.validateFields();
      setPwdSubmitting(true);
      await changePasswordApi(values);
      message.success('密码修改成功');
      setPwdModalOpen(false);
      pwdForm.resetFields();
      await refreshMe();
    } catch (err) {
      if (err instanceof Error) {
        message.error(err.message);
      }
    } finally {
      setPwdSubmitting(false);
    }
  };

  const roleInfo = user ? ROLE_LABELS[user.role] : null;
  const navItems = useMemo(() => buildNavItems(user?.role), [user?.role]);

  return (
    <Layout style={{ minHeight: '100vh', background: 'var(--color-page-bg)' }}>
      <Sider width={220} theme="light" style={{ borderRight: '1px solid var(--color-border)' }}>
        <div
          style={{
            height: 56,
            display: 'flex',
            alignItems: 'center',
            padding: '0 20px',
            borderBottom: '1px solid var(--color-border)',
          }}
        >
          <Typography.Title level={5} style={{ margin: 0 }}>
            高校综测系统 V2
          </Typography.Title>
        </div>
        <Menu
          mode="inline"
          selectedKeys={[location.pathname]}
          items={navItems}
          onClick={({ key }) => navigate(key)}
          style={{ borderRight: 0 }}
        />
      </Sider>
      <Layout style={{ background: 'var(--color-page-bg)' }}>
        <Header
          style={{
            height: 56,
            lineHeight: '56px',
            background: 'var(--color-surface-bg)',
            borderBottom: '1px solid var(--color-border)',
            padding: '0 24px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >
          <Typography.Text strong>高校学生综合测评管理系统（本研一体化）</Typography.Text>
          {user && (
            <Space size={12}>
              {roleInfo && <Tag color={roleInfo.color}>{roleInfo.text}</Tag>}
              <Typography.Text>{user.nickname || user.username}</Typography.Text>
              <Button
                size="small"
                icon={<KeyOutlined />}
                onClick={() => setPwdModalOpen(true)}
              >
                改密
              </Button>
              <Button
                size="small"
                icon={<LogoutOutlined />}
                onClick={handleLogout}
              >
                退出
              </Button>
            </Space>
          )}
        </Header>
        <Content style={{ padding: 24 }}>
          <Outlet />
        </Content>
      </Layout>

      <Modal
        title="修改登录密码"
        open={pwdModalOpen}
        onOk={handleChangePassword}
        onCancel={() => {
          setPwdModalOpen(false);
          pwdForm.resetFields();
        }}
        confirmLoading={pwdSubmitting}
        okButtonProps={{ disabled: pwdSubmitting }}
        destroyOnHidden
      >
        <Form<ChangePasswordPayload> form={pwdForm} layout="vertical">
          <Form.Item
            name="oldPassword"
            label="原密码"
            rules={[{ required: true, message: '请输入原密码' }]}
          >
            <Input.Password disabled={pwdSubmitting} />
          </Form.Item>
          <Form.Item
            name="newPassword"
            label="新密码（至少 6 位）"
            rules={[
              { required: true, message: '请输入新密码' },
              { min: 6, message: '新密码长度至少 6 位' },
            ]}
          >
            <Input.Password disabled={pwdSubmitting} />
          </Form.Item>
        </Form>
      </Modal>
    </Layout>
  );
}
