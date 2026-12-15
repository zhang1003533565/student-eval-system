import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Button,
  Descriptions,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Popconfirm,
  Select,
  Space,
  Tag,
  Timeline,
  Typography,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import { PlusOutlined } from '@ant-design/icons';
import {
  getExtraApplicationDetailApi,
  getExtraTemplateDetailApi,
  listExtraApplicationsApi,
  listExtraTemplatesApi,
  reviewExtraApplicationApi,
  submitExtraApplicationApi,
  withdrawExtraApplicationApi,
} from '@/api/extraApplications';
import type {
  ExtraApplicationDetail,
  ExtraApplicationListItem,
  ExtraTemplateDetail,
  ExtraTemplateItemSummary,
  ReviewExtraApplicationPayload,
  SubmitExtraApplicationPayload,
} from '@/api/extraApplications';
import { BaseDataTable } from '@/components/base/BaseDataTable';
import { BaseFilterBar } from '@/components/base/BaseFilterBar';
import { BaseFilterField } from '@/components/base/BaseFilterField';
import { BasePageTabs } from '@/components/base/BasePageTabs';
import { ExtraPeriodWindowPanel, ExtraTemplatePanel } from '@/components/extra/ExtraConfigPanels';
import { useAuth } from '@/stores/authStore';

const STATUS_TAG: Record<string, { label: string; color: string }> = {
  SUBMITTED: { label: '待班委初审', color: 'processing' },
  COMMITTEE_APPROVED: { label: '待教师终审', color: 'cyan' },
  APPROVED: { label: '终审通过', color: 'green' },
  RETURNED: { label: '已退回修改', color: 'warning' },
  REJECTED: { label: '已驳回', color: 'error' },
  WITHDRAWN: { label: '已撤回', color: 'default' },
};

function ExtraApplicationListPanel() {
  const { user } = useAuth();
  const [items, setItems] = useState<ExtraApplicationListItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [academicYear, setAcademicYear] = useState('');
  const [status, setStatus] = useState<string | undefined>();
  const [queryParams, setQueryParams] = useState<{ academicYear?: string; status?: string }>({});
  const [loading, setLoading] = useState(false);

  const [submitOpen, setSubmitOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [templates, setTemplates] = useState<ExtraTemplateItemSummary[]>([]);
  const [selectedTemplateDetail, setSelectedTemplateDetail] = useState<ExtraTemplateDetail | null>(null);
  const [submitForm] = Form.useForm<SubmitExtraApplicationPayload>();
  const watchedItemId = Form.useWatch('itemId', submitForm);

  const [detailOpen, setDetailOpen] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detail, setDetail] = useState<ExtraApplicationDetail | null>(null);

  const [reviewOpen, setReviewOpen] = useState(false);
  const [reviewTarget, setReviewTarget] = useState<ExtraApplicationListItem | null>(null);
  const [reviewSubmitting, setReviewSubmitting] = useState(false);
  const [reviewForm] = Form.useForm<ReviewExtraApplicationPayload>();

  const isStudentSide = user?.role === 'STUDENT' || user?.role === 'COMMITTEE';
  const canReview = user?.role === 'ADMIN' || user?.role === 'TEACHER' || user?.role === 'COMMITTEE';

  const loadList = useCallback(
    async (signal?: AbortSignal) => {
      setLoading(true);
      try {
        const res = await listExtraApplicationsApi({ ...queryParams, page, size }, signal);
        setItems(res.data.items);
        setTotal(res.data.total);
      } catch (err) {
        if (!signal?.aborted) message.error(err instanceof Error ? err.message : '加载申报列表失败');
      } finally {
        if (!signal?.aborted) setLoading(false);
      }
    },
    [queryParams, page, size],
  );

  useEffect(() => {
    const controller = new AbortController();
    void loadList(controller.signal);
    return () => controller.abort();
  }, [loadList]);

  const openSubmitModal = async () => {
    setSubmitOpen(true);
    submitForm.resetFields();
    setSelectedTemplateDetail(null);
    try {
      const res = await listExtraTemplatesApi({ page: 1, size: 100 });
      setTemplates(res.data.items);
    } catch {
      // ignore
    }
  };

  const handleTemplateChange = async (templateId: number) => {
    submitForm.setFieldsValue({ itemId: undefined, levelRuleId: undefined, authorRuleId: undefined });
    try {
      const res = await getExtraTemplateDetailApi(templateId);
      setSelectedTemplateDetail(res.data);
    } catch {
      setSelectedTemplateDetail(null);
    }
  };

  const selectedItemNode = selectedTemplateDetail?.items.find((i) => i.id === watchedItemId) ?? null;

  const handleSubmit = async () => {
    if (submitting) return;
    try {
      const values = await submitForm.validateFields();
      setSubmitting(true);
      await submitExtraApplicationApi(values);
      message.success('加分申报已提交');
      setSubmitOpen(false);
      submitForm.resetFields();
      await loadList();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const openDetail = async (id: number) => {
    setDetailOpen(true);
    setDetailLoading(true);
    try {
      const res = await getExtraApplicationDetailApi(id);
      setDetail(res.data);
    } catch (err) {
      message.error(err instanceof Error ? err.message : '加载申报详情失败');
    } finally {
      setDetailLoading(false);
    }
  };

  const handleReview = async () => {
    if (reviewSubmitting || !reviewTarget) return;
    try {
      const values = await reviewForm.validateFields();
      setReviewSubmitting(true);
      await reviewExtraApplicationApi(reviewTarget.id, values);
      message.success('审批已完成并记录不可变留痕');
      setReviewOpen(false);
      setReviewTarget(null);
      reviewForm.resetFields();
      await loadList();
    } catch (err) {
      if (err instanceof Error) message.error(err.message);
    } finally {
      setReviewSubmitting(false);
    }
  };

  const handleWithdraw = async (id: number) => {
    try {
      await withdrawExtraApplicationApi(id, '学生主动撤回');
      message.success('撤回操作已处理');
      await loadList();
    } catch (err) {
      message.error(err instanceof Error ? err.message : '撤回失败');
    }
  };

  const columns: ColumnsType<ExtraApplicationListItem> = [
    { title: '学号', dataIndex: 'studentNo', width: 120 },
    { title: '姓名', dataIndex: 'studentName', width: 90 },
    { title: '班级', dataIndex: 'className', width: 120 },
    { title: '成果 / 证书名称', dataIndex: 'certName' },
    { title: '成果编号', dataIndex: 'achievementCode', width: 130, render: (v: string | null) => v || '-' },
    { title: '预期分', dataIndex: 'expectedScore', width: 80 },
    {
      title: '状态',
      dataIndex: 'status',
      width: 115,
      render: (val: string) => {
        const info = STATUS_TAG[val] ?? { label: val, color: 'default' };
        return <Tag color={info.color}>{info.label}</Tag>;
      },
    },
    { title: '版本', dataIndex: 'currentRevisionNo', width: 70, render: (v: number) => `v${v}` },
    {
      title: '操作',
      key: 'action',
      width: 190,
      render: (_: unknown, record: ExtraApplicationListItem) => {
        const canCommitteeAct =
          user?.role === 'COMMITTEE' &&
          record.status === 'SUBMITTED' &&
          record.reviewStage === 'COMMITTEE';
        const canTeacherAct =
          (user?.role === 'ADMIN' || user?.role === 'TEACHER') &&
          (record.status === 'SUBMITTED' || record.status === 'COMMITTEE_APPROVED');
        const showReview = canReview && (canCommitteeAct || canTeacherAct);
        const showWithdraw =
          isStudentSide &&
          record.studentId === user?.studentId &&
          record.status !== 'WITHDRAWN' &&
          record.status !== 'REJECTED';

        return (
          <Space size={6}>
            <Button type="link" size="small" onClick={() => void openDetail(record.id)}>
              详情/流痕
            </Button>
            {showReview && (
              <Button
                type="link"
                size="small"
                onClick={() => {
                  setReviewTarget(record);
                  reviewForm.resetFields();
                  reviewForm.setFieldsValue({ action: 'APPROVE' });
                  setReviewOpen(true);
                }}
              >
                审批
              </Button>
            )}
            {showWithdraw && (
              <Popconfirm title="确认撤回该申报？" onConfirm={() => handleWithdraw(record.id)}>
                <Button type="link" size="small" danger>
                  撤回
                </Button>
              </Popconfirm>
            )}
          </Space>
        );
      },
    },
  ];

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      <BaseFilterBar
        loading={loading}
        onSearch={() => {
          setPage(1);
          setQueryParams({ academicYear: academicYear.trim() || undefined, status });
        }}
        onReset={() => {
          setAcademicYear('');
          setStatus(undefined);
          setQueryParams({});
          setPage(1);
        }}
      >
        <BaseFilterField label="学年">
          <Input
            placeholder="如 2024-2025"
            value={academicYear}
            onChange={(e) => setAcademicYear(e.target.value)}
            allowClear
            style={{ width: 150 }}
          />
        </BaseFilterField>
        <BaseFilterField label="审批状态">
          <Select
            placeholder="全部状态"
            allowClear
            value={status}
            onChange={setStatus}
            style={{ width: 150 }}
            options={Object.entries(STATUS_TAG).map(([k, v]) => ({ label: v.label, value: k }))}
          />
        </BaseFilterField>
      </BaseFilterBar>

      <BaseDataTable<ExtraApplicationListItem>
        rowKey="id"
        title="加分申报与审批列表"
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
          isStudentSide ? (
            <Button type="primary" icon={<PlusOutlined />} onClick={() => void openSubmitModal()}>
              发起加分申报
            </Button>
          ) : undefined
        }
      />

      <Modal
        title="发起加分申报"
        open={submitOpen}
        onOk={handleSubmit}
        onCancel={() => setSubmitOpen(false)}
        confirmLoading={submitting}
        okButtonProps={{ disabled: submitting }}
        destroyOnHidden
      >
        <Form<SubmitExtraApplicationPayload> form={submitForm} layout="vertical">
          <Form.Item
            name="submissionWindowId"
            label="申报窗口 ID"
            rules={[{ required: true, message: '请输入开放的申报窗口 ID' }]}
          >
            <InputNumber min={1} style={{ width: '100%' }} disabled={submitting} />
          </Form.Item>
          <Form.Item name="templateId" label="加分模板" rules={[{ required: true }]}>
            <Select
              disabled={submitting}
              onChange={(val) => void handleTemplateChange(val)}
              options={templates.map((t) => ({
                label: `${t.name} [${t.educationLevel}]`,
                value: t.id,
              }))}
            />
          </Form.Item>
          <Form.Item name="itemId" label="模板细项" rules={[{ required: true }]}>
            <Select
              disabled={submitting || !selectedTemplateDetail}
              options={(selectedTemplateDetail?.items ?? []).map((i) => ({
                label: i.itemName,
                value: i.id,
              }))}
            />
          </Form.Item>
          <Form.Item name="levelRuleId" label="级别规则" rules={[{ required: true }]}>
            <Select
              disabled={submitting || !selectedItemNode}
              options={(selectedItemNode?.levelRules ?? []).map((l) => ({
                label: `${l.levelName} (${l.score}分)`,
                value: l.id,
              }))}
            />
          </Form.Item>
          <Form.Item name="authorRuleId" label="作者顺位（选填）">
            <Select
              allowClear
              disabled={submitting || !selectedItemNode}
              options={(selectedItemNode?.authorRules ?? []).map((a) => ({
                label: `${a.authorLabel} (${a.ratio ?? 1})`,
                value: a.id,
              }))}
            />
          </Form.Item>
          <Form.Item name="certName" label="证书 / 成果名称" rules={[{ required: true }]}>
            <Input disabled={submitting} />
          </Form.Item>
          <Form.Item name="achievementCode" label="成果防重编号（DOI / 专利号 / 证书编号）">
            <Input disabled={submitting} placeholder="跨学年及多人合作防重校验" />
          </Form.Item>
          <Form.Item name="proofText" label="证明材料说明">
            <Input.TextArea rows={2} disabled={submitting} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={reviewTarget ? `审批申报 · ${reviewTarget.certName}` : '审批申报'}
        open={reviewOpen}
        onOk={handleReview}
        onCancel={() => setReviewOpen(false)}
        confirmLoading={reviewSubmitting}
        okButtonProps={{ disabled: reviewSubmitting }}
        destroyOnHidden
      >
        <Form<ReviewExtraApplicationPayload> form={reviewForm} layout="vertical">
          <Form.Item name="action" label="审批结论" rules={[{ required: true }]}>
            <Select
              disabled={reviewSubmitting}
              options={[
                { label: '通过 (APPROVE)', value: 'APPROVE' },
                { label: '退回修改 (RETURN)', value: 'RETURN' },
                ...(user?.role !== 'COMMITTEE' ? [{ label: '终审驳回 (REJECT)', value: 'REJECT' }] : []),
              ]}
            />
          </Form.Item>
          <Form.Item name="comment" label="审批意见">
            <Input.TextArea rows={3} disabled={reviewSubmitting} />
          </Form.Item>
        </Form>
      </Modal>

      <Drawer
        title="申报详情与不可变审批留痕"
        open={detailOpen}
        onClose={() => setDetailOpen(false)}
        width={640}
        loading={detailLoading}
      >
        {detail && (
          <Space direction="vertical" size={20} style={{ width: '100%' }}>
            <Descriptions bordered column={2} size="small">
              <Descriptions.Item label="学生">
                {detail.application.studentName} ({detail.application.studentNo})
              </Descriptions.Item>
              <Descriptions.Item label="班级">{detail.application.className}</Descriptions.Item>
              <Descriptions.Item label="成果名称" span={2}>
                {detail.application.certName}
              </Descriptions.Item>
              <Descriptions.Item label="防重编号">
                {detail.application.achievementCode || '-'}
              </Descriptions.Item>
              <Descriptions.Item label="预期分值">{detail.application.expectedScore}</Descriptions.Item>
              <Descriptions.Item label="证明说明" span={2}>
                {detail.proofText || '-'}
              </Descriptions.Item>
            </Descriptions>

            <div>
              <Typography.Title level={5} style={{ marginTop: 0 }}>
                不可变审批事件流
              </Typography.Title>
              <Timeline
                items={detail.events.map((ev) => ({
                  children: (
                    <div>
                      <Typography.Text strong>
                        [v{ev.revisionNo}] {ev.eventType}
                      </Typography.Text>{' '}
                      <Tag>{ev.toStatus}</Tag>
                      <div>
                        <Typography.Text type="secondary">
                          {ev.operatorName} ({ev.operatorRole}) · {ev.occurredAt.replace('T', ' ').slice(0, 19)}
                        </Typography.Text>
                      </div>
                      {ev.comment && <div>{ev.comment}</div>}
                    </div>
                  ),
                }))}
              />
            </div>
          </Space>
        )}
      </Drawer>
    </Space>
  );
}

export function ExtraApplicationPage() {
  const { user } = useAuth();
  const [activeTab, setActiveTab] = useState('applications');

  const isAdmin = user?.role === 'ADMIN';
  const canConfigure = user?.role === 'ADMIN' || user?.role === 'TEACHER';

  const tabItems = useMemo(() => {
    const list = [
      {
        key: 'applications',
        label: '申报与审批',
        children: <ExtraApplicationListPanel />,
      },
    ];
    if (canConfigure) {
      list.push(
        {
          key: 'templates',
          label: '加分模板树',
          children: <ExtraTemplatePanel canDelete={isAdmin} />,
        },
        {
          key: 'periods',
          label: '申报周期与窗口',
          children: <ExtraPeriodWindowPanel />,
        },
      );
    }
    return list;
  }, [isAdmin, canConfigure]);

  return (
    <BasePageTabs
      activeKey={activeTab}
      onChange={setActiveTab}
      destroyOnHidden
      items={tabItems}
    />
  );
}
