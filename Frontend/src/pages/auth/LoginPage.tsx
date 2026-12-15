import { useState } from 'react';
import { Alert, Button, Card, Form, Input, Typography, message } from 'antd';
import { LockOutlined, UserOutlined } from '@ant-design/icons';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '@/stores/authStore';
import type { LoginPayload } from '@/api/auth';

export function LoginPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [submitting, setSubmitting] = useState(false);
  const [errorText, setErrorText] = useState<string | null>(null);

  if (user) {
    return <Navigate to="/org/students" replace />;
  }

  const fromPath = (location.state as { from?: string } | null)?.from || '/org/students';

  const handleSubmit = async (values: LoginPayload) => {
    if (submitting) {
      return;
    }
    setSubmitting(true);
    setErrorText(null);
    try {
      await login({
        username: values.username.trim(),
        password: values.password,
      });
      message.success('登录成功');
      navigate(fromPath, { replace: true });
    } catch (err) {
      setErrorText(err instanceof Error ? err.message : '登录失败，请检查账号或密码');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        background: 'var(--color-page-bg)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 24,
      }}
    >
      <Card style={{ width: 400, maxWidth: '100%' }}>
        <Typography.Title level={4} style={{ marginTop: 0, marginBottom: 4, textAlign: 'center' }}>
          高校学生综合测评管理系统
        </Typography.Title>
        <Typography.Paragraph type="secondary" style={{ textAlign: 'center', marginBottom: 24 }}>
          本科生与研究生一体化综测平台
        </Typography.Paragraph>

        {errorText && (
          <Alert
            type="error"
            showIcon
            message={errorText}
            style={{ marginBottom: 16 }}
          />
        )}

        <Form<LoginPayload> layout="vertical" onFinish={handleSubmit} autoComplete="off">
          <Form.Item
            name="username"
            label="账号 / 学号"
            rules={[{ required: true, message: '请输入账号或学号' }]}
          >
            <Input
              prefix={<UserOutlined />}
              placeholder="请输入账号或学号"
              disabled={submitting}
              size="large"
            />
          </Form.Item>

          <Form.Item
            name="password"
            label="密码"
            rules={[{ required: true, message: '请输入密码' }]}
          >
            <Input.Password
              prefix={<LockOutlined />}
              placeholder="请输入密码"
              disabled={submitting}
              size="large"
            />
          </Form.Item>

          <Form.Item style={{ marginBottom: 8 }}>
            <Button
              type="primary"
              htmlType="submit"
              size="large"
              block
              loading={submitting}
              disabled={submitting}
            >
              登录
            </Button>
          </Form.Item>
        </Form>

        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
          首次启动默认管理员账号：admin / Admin@123456
        </Typography.Text>
      </Card>
    </div>
  );
}
