import { useEffect, useState } from 'react';
import { Card, Descriptions, Empty, Skeleton, Space, Tag, message } from 'antd';
import { listStudentsApi } from '@/api/orgStudents';
import type { OrgStudentListItem } from '@/api/orgStudents';
import type { EducationLevel } from '@/types/common';

const EDUCATION_LEVEL_TAG: Record<EducationLevel, { label: string; color: string }> = {
  UNDERGRAD: { label: '本科', color: 'blue' },
  MASTER: { label: '硕士', color: 'purple' },
  PHD: { label: '博士', color: 'geekblue' },
};

export function StudentProfilePanel() {
  const [profile, setProfile] = useState<OrgStudentListItem | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    listStudentsApi({ page: 1, size: 1 }, controller.signal)
      .then((res) => {
        setProfile(res.data.items[0] ?? null);
      })
      .catch((err) => {
        if (!controller.signal.aborted) {
          message.error(err instanceof Error ? err.message : '加载个人学籍信息失败');
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      });
    return () => controller.abort();
  }, []);

  if (loading) {
    return (
      <Card>
        <Skeleton active paragraph={{ rows: 5 }} />
      </Card>
    );
  }

  if (!profile) {
    return (
      <Card>
        <Empty description="暂未关联个人学籍档案，请联系辅导员核对" />
      </Card>
    );
  }

  const levelMeta = EDUCATION_LEVEL_TAG[profile.educationLevel];

  return (
    <Card
      title={
        <Space size={8}>
          <span>我的学籍档案</span>
          <Tag color={levelMeta.color}>{levelMeta.label}</Tag>
        </Space>
      }
    >
      <Descriptions bordered column={{ xs: 1, sm: 2, md: 2 }}>
        <Descriptions.Item label="学号">{profile.studentNo}</Descriptions.Item>
        <Descriptions.Item label="姓名">{profile.name}</Descriptions.Item>
        <Descriptions.Item label="所属班级">{profile.className || '-'}</Descriptions.Item>
        <Descriptions.Item label="年级">{profile.grade || '-'}</Descriptions.Item>
        <Descriptions.Item label="培养层次">
          <Tag color={levelMeta.color}>{levelMeta.label}</Tag>
        </Descriptions.Item>
        <Descriptions.Item label="联系电话">{profile.phone || '-'}</Descriptions.Item>
        <Descriptions.Item label="负责辅导员">{profile.teacherName || '-'}</Descriptions.Item>
        <Descriptions.Item label="研究生导师">{profile.advisorName || '-'}</Descriptions.Item>
        <Descriptions.Item label="建档时间" span={2}>
          {profile.createdAt ? profile.createdAt.replace('T', ' ').slice(0, 19) : '-'}
        </Descriptions.Item>
      </Descriptions>
    </Card>
  );
}
