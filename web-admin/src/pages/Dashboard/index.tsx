import React, { useEffect, useState } from 'react';
import { Row, Col, Statistic, Card, Space, Tag, Typography, Progress, List, Avatar } from 'antd';
import {
  TeamOutlined,
  UserOutlined,
  RobotOutlined,
  ApiOutlined,
  BookOutlined,
  RiseOutlined,
  ClockCircleOutlined,
} from '@ant-design/icons';
import { ProCard } from '@ant-design/pro-components';
import { getDashboardStats } from '../../services/api';

const { Title, Text } = Typography;

interface DashboardStats {
  totalTenants: number;
  activeTenants: number;
  totalUsers: number;
  activeUsers: number;
  totalAgents: number;
  totalModels: number;
  totalKnowledge: number;
  apiCallsToday: number;
  apiCallsTrend: number;
  recentActivities: Array<{
    id: string;
    type: string;
    message: string;
    time: string;
  }>;
}

const Dashboard: React.FC = () => {
  const [stats, setStats] = useState<DashboardStats | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchStats();
  }, []);

  const fetchStats = async () => {
    try {
      setLoading(true);
      const data = await getDashboardStats();
      setStats(data);
    } catch {
      // Use default values when API is not available
      setStats({
        totalTenants: 12,
        activeTenants: 10,
        totalUsers: 156,
        activeUsers: 89,
        totalAgents: 24,
        totalModels: 8,
        totalKnowledge: 45,
        apiCallsToday: 12580,
        apiCallsTrend: 12.5,
        recentActivities: [
          { id: '1', type: 'agent', message: '创建了新Agent: 智能客服助手', time: '10分钟前' },
          { id: '2', type: 'model', message: '模型 gpt-4 健康检查通过', time: '30分钟前' },
          { id: '3', type: 'tenant', message: '新增租户: 科技有限公司', time: '1小时前' },
          { id: '4', type: 'knowledge', message: '知识库文档已更新: 产品手册v3', time: '2小时前' },
          { id: '5', type: 'user', message: '新用户注册: admin@example.com', time: '3小时前' },
        ],
      });
    } finally {
      setLoading(false);
    }
  };

  const statCards = [
    {
      title: '租户总数',
      value: stats?.totalTenants ?? 0,
      icon: <TeamOutlined style={{ fontSize: 24, color: '#1677ff' }} />,
      suffix: (
        <Text type="success" style={{ fontSize: 12 }}>
          {stats?.activeTenants ?? 0} 活跃
        </Text>
      ),
      color: '#e6f4ff',
    },
    {
      title: '用户总数',
      value: stats?.totalUsers ?? 0,
      icon: <UserOutlined style={{ fontSize: 24, color: '#52c41a' }} />,
      suffix: (
        <Text type="success" style={{ fontSize: 12 }}>
          {stats?.activeUsers ?? 0} 在线
        </Text>
      ),
      color: '#f6ffed',
    },
    {
      title: 'Agent总数',
      value: stats?.totalAgents ?? 0,
      icon: <RobotOutlined style={{ fontSize: 24, color: '#722ed1' }} />,
      suffix: null,
      color: '#f9f0ff',
    },
    {
      title: '模型总数',
      value: stats?.totalModels ?? 0,
      icon: <ApiOutlined style={{ fontSize: 24, color: '#fa8c16' }} />,
      suffix: null,
      color: '#fff7e6',
    },
    {
      title: '知识库文档',
      value: stats?.totalKnowledge ?? 0,
      icon: <BookOutlined style={{ fontSize: 24, color: '#13c2c2' }} />,
      suffix: null,
      color: '#e6fffb',
    },
    {
      title: '今日API调用',
      value: stats?.apiCallsToday ?? 0,
      icon: <RiseOutlined style={{ fontSize: 24, color: '#eb2f96' }} />,
      suffix: (
        <Text type="success" style={{ fontSize: 12 }}>
          +{stats?.apiCallsTrend ?? 0}%
        </Text>
      ),
      color: '#fff0f6',
    },
  ];

  const activityIcons: Record<string, React.ReactNode> = {
    agent: <RobotOutlined style={{ color: '#722ed1' }} />,
    model: <ApiOutlined style={{ color: '#fa8c16' }} />,
    tenant: <TeamOutlined style={{ color: '#1677ff' }} />,
    knowledge: <BookOutlined style={{ color: '#13c2c2' }} />,
    user: <UserOutlined style={{ color: '#52c41a' }} />,
  };

  return (
    <div style={{ padding: 0 }}>
      <Title level={4} style={{ marginBottom: 24 }}>仪表盘</Title>

      <Row gutter={[16, 16]}>
        {statCards.map((card, index) => (
          <Col xs={12} sm={8} lg={4} key={index}>
            <ProCard
              loading={loading}
              style={{ borderRadius: 8, background: card.color }}
              hoverable
            >
              <Space direction="vertical" style={{ width: '100%' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <Text type="secondary" style={{ fontSize: 13 }}>{card.title}</Text>
                  {card.icon}
                </div>
                <Statistic
                  value={card.value}
                  valueStyle={{ fontSize: 28, fontWeight: 600 }}
                />
                {card.suffix}
              </Space>
            </ProCard>
          </Col>
        ))}
      </Row>

      <Row gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} lg={16}>
          <ProCard
            title="系统概览"
            headerBordered
            loading={loading}
            style={{ borderRadius: 8 }}
          >
            <Row gutter={[24, 24]}>
              <Col span={8}>
                <div style={{ textAlign: 'center' }}>
                  <Progress
                    type="circle"
                    percent={stats ? Math.round((stats.activeTenants / (stats.totalTenants || 1)) * 100) : 0}
                    format={(percent) => `${percent}%`}
                    strokeColor="#1677ff"
                  />
                  <div style={{ marginTop: 8 }}>
                    <Text type="secondary">租户活跃率</Text>
                  </div>
                </div>
              </Col>
              <Col span={8}>
                <div style={{ textAlign: 'center' }}>
                  <Progress
                    type="circle"
                    percent={stats ? Math.round((stats.activeUsers / (stats.totalUsers || 1)) * 100) : 0}
                    format={(percent) => `${percent}%`}
                    strokeColor="#52c41a"
                  />
                  <div style={{ marginTop: 8 }}>
                    <Text type="secondary">用户在线率</Text>
                  </div>
                </div>
              </Col>
              <Col span={8}>
                <div style={{ textAlign: 'center' }}>
                  <Progress
                    type="circle"
                    percent={92}
                    format={(percent) => `${percent}%`}
                    strokeColor="#722ed1"
                  />
                  <div style={{ marginTop: 8 }}>
                    <Text type="secondary">系统可用性</Text>
                  </div>
                </div>
              </Col>
            </Row>
          </ProCard>
        </Col>

        <Col xs={24} lg={8}>
          <ProCard
            title="最近活动"
            headerBordered
            loading={loading}
            style={{ borderRadius: 8 }}
            extra={<Tag color="blue">实时</Tag>}
          >
            <List
              size="small"
              dataSource={stats?.recentActivities ?? []}
              renderItem={(item) => (
                <List.Item>
                  <List.Item.Meta
                    avatar={
                      <Avatar
                        size="small"
                        icon={activityIcons[item.type] || <ClockCircleOutlined />}
                        style={{ backgroundColor: '#f5f5f5' }}
                      />
                    }
                    title={<Text style={{ fontSize: 13 }}>{item.message}</Text>}
                    description={<Text type="secondary" style={{ fontSize: 11 }}>{item.time}</Text>}
                  />
                </List.Item>
              )}
            />
          </ProCard>
        </Col>
      </Row>
    </div>
  );
};

export default Dashboard;
