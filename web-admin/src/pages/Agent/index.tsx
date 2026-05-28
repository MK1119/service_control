import React, { useRef, useState } from 'react';
import {
  Modal, Form, Input, Select, Tag, message, Popconfirm, Button, Space,
  Card, Drawer, List, Avatar, Typography,
} from 'antd';
import {
  PlusOutlined, EditOutlined, DeleteOutlined,
  PlayCircleOutlined, RobotOutlined, SendOutlined, UserOutlined,
} from '@ant-design/icons';
import { ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import type { Agent, AgentCreateRequest } from '../../services/agent';
import { getAgentList, createAgent, updateAgent, deleteAgent, testChat } from '../../services/agent';

const { Text } = Typography;
const { TextArea } = Input;

interface ChatMessage {
  role: 'user' | 'assistant';
  content: string;
}

const Agent: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [modalVisible, setModalVisible] = useState(false);
  const [chatDrawerOpen, setChatDrawerOpen] = useState(false);
  const [editingRecord, setEditingRecord] = useState<Agent | null>(null);
  const [chatMessages, setChatMessages] = useState<ChatMessage[]>([]);
  const [chatInput, setChatInput] = useState('');
  const [chatLoading, setChatLoading] = useState(false);
  const [currentAgentId, setCurrentAgentId] = useState<string>('');
  const [form] = Form.useForm();

  const columns: ProColumns<Agent>[] = [
    {
      title: 'Agent ID',
      dataIndex: 'id',
      width: 120,
      copyable: true,
      ellipsis: true,
      hideInSearch: true,
    },
    {
      title: '名称',
      dataIndex: 'name',
      width: 150,
    },
    {
      title: '描述',
      dataIndex: 'description',
      width: 200,
      ellipsis: true,
      hideInSearch: true,
    },
    {
      title: '模型',
      dataIndex: 'modelName',
      width: 130,
      hideInSearch: true,
    },
    {
      title: '所属租户',
      dataIndex: 'tenantName',
      width: 130,
      hideInSearch: true,
    },
    {
      title: '类型',
      dataIndex: 'type',
      width: 100,
      valueType: 'select',
      valueEnum: {
        chat: { text: '对话', status: 'Processing' },
        completion: { text: '补全', status: 'Default' },
        function: { text: '函数', status: 'Warning' },
      },
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 80,
      valueType: 'select',
      valueEnum: {
        active: { text: '启用', status: 'Success' },
        inactive: { text: '停用', status: 'Error' },
      },
      render: (_, record) => (
        <Tag color={record.status === 'active' ? 'green' : 'red'}>
          {record.status === 'active' ? '启用' : '停用'}
        </Tag>
      ),
    },
    {
      title: '操作',
      valueType: 'option',
      width: 220,
      render: (_, record) => (
        <Space>
          <Button
            type="link"
            size="small"
            icon={<PlayCircleOutlined />}
            onClick={() => handleTestChat(record)}
          >
            测试
          </Button>
          <Button
            type="link"
            size="small"
            icon={<EditOutlined />}
            onClick={() => handleEdit(record)}
          >
            编辑
          </Button>
          <Popconfirm
            title="确定删除该Agent吗？"
            onConfirm={() => handleDelete(record.id)}
            okText="确定"
            cancelText="取消"
          >
            <Button type="link" size="small" danger icon={<DeleteOutlined />}>
              删除
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  const handleCreate = () => {
    setEditingRecord(null);
    form.resetFields();
    setModalVisible(true);
  };

  const handleEdit = (record: Agent) => {
    setEditingRecord(record);
    form.setFieldsValue(record);
    setModalVisible(true);
  };

  const handleDelete = async (id: string) => {
    try {
      await deleteAgent(id);
      message.success('删除成功');
      actionRef.current?.reload();
    } catch {
      message.error('删除失败');
    }
  };

  const handleTestChat = (record: Agent) => {
    setCurrentAgentId(record.id);
    setChatMessages([
      { role: 'assistant', content: `你好！我是 ${record.name}，${record.description || '很高兴为您服务'}。` },
    ]);
    setChatDrawerOpen(true);
  };

  const handleSendChat = async () => {
    if (!chatInput.trim() || chatLoading) return;

    const userMessage = chatInput.trim();
    setChatInput('');
    setChatMessages((prev) => [...prev, { role: 'user', content: userMessage }]);
    setChatLoading(true);

    try {
      const response = await testChat(currentAgentId, {
        message: userMessage,
        history: chatMessages,
      });
      setChatMessages((prev) => [...prev, { role: 'assistant', content: response.reply }]);
    } catch {
      setChatMessages((prev) => [
        ...prev,
        { role: 'assistant', content: '抱歉，发生错误，请稍后重试。' },
      ]);
    } finally {
      setChatLoading(false);
    }
  };

  const handleSubmit = async () => {
    try {
      const values = await form.validateFields();
      if (editingRecord) {
        await updateAgent(editingRecord.id, values);
        message.success('更新成功');
      } else {
        await createAgent(values as AgentCreateRequest);
        message.success('创建成功');
      }
      setModalVisible(false);
      actionRef.current?.reload();
    } catch {
      message.error('操作失败');
    }
  };

  return (
    <div>
      <ProTable<Agent>
        headerTitle="Agent管理"
        actionRef={actionRef}
        rowKey="id"
        columns={columns}
        request={async (params) => {
          const { current, pageSize, ...rest } = params;
          const result = await getAgentList({
            page: current || 1,
            pageSize: pageSize || 10,
            ...rest,
          });
          return {
            data: result.items,
            total: result.total,
            success: true,
          };
        }}
        toolBarRender={() => [
          <Button key="add" type="primary" icon={<PlusOutlined />} onClick={handleCreate}>
            新建Agent
          </Button>,
        ]}
        search={{
          labelWidth: 'auto',
          defaultCollapsed: false,
        }}
        pagination={{
          defaultPageSize: 10,
          showSizeChanger: true,
          showQuickJumper: true,
        }}
      />

      {/* Create/Edit Modal */}
      <Modal
        title={editingRecord ? '编辑Agent' : '新建Agent'}
        open={modalVisible}
        onOk={handleSubmit}
        onCancel={() => setModalVisible(false)}
        width={650}
        destroyOnClose
      >
        <Form form={form} layout="vertical" preserve={false}>
          <Form.Item
            name="name"
            label="Agent名称"
            rules={[{ required: true, message: '请输入Agent名称' }]}
          >
            <Input placeholder="请输入Agent名称" prefix={<RobotOutlined />} />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <TextArea rows={2} placeholder="请输入描述" />
          </Form.Item>
          <Form.Item
            name="modelName"
            label="模型"
            rules={[{ required: true, message: '请选择模型' }]}
          >
            <Select
              placeholder="请选择模型"
              options={[
                { value: 'gpt-4', label: 'GPT-4' },
                { value: 'gpt-3.5-turbo', label: 'GPT-3.5 Turbo' },
                { value: 'claude-3-opus', label: 'Claude 3 Opus' },
                { value: 'claude-3-sonnet', label: 'Claude 3 Sonnet' },
                { value: 'qwen-max', label: '通义千问 Max' },
                { value: 'deepseek-chat', label: 'DeepSeek Chat' },
              ]}
            />
          </Form.Item>
          <Form.Item
            name="type"
            label="类型"
            initialValue="chat"
          >
            <Select
              options={[
                { value: 'chat', label: '对话' },
                { value: 'completion', label: '补全' },
                { value: 'function', label: '函数调用' },
              ]}
            />
          </Form.Item>
          <Form.Item name="systemPrompt" label="系统提示词">
            <TextArea rows={4} placeholder="请输入系统提示词" />
          </Form.Item>
          <Form.Item name="temperature" label="温度" initialValue={0.7}>
            <Input type="number" min={0} max={2} step={0.1} />
          </Form.Item>
          <Form.Item name="maxTokens" label="最大Token数" initialValue={2048}>
            <Input type="number" min={1} max={128000} />
          </Form.Item>
          <Form.Item name="status" label="状态" initialValue="active">
            <Select
              options={[
                { value: 'active', label: '启用' },
                { value: 'inactive', label: '停用' },
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>

      {/* Test Chat Drawer */}
      <Drawer
        title="Agent测试对话"
        placement="right"
        width={450}
        open={chatDrawerOpen}
        onClose={() => setChatDrawerOpen(false)}
        footer={null}
      >
        <div style={{ display: 'flex', flexDirection: 'column', height: 'calc(100vh - 120px)' }}>
          <div style={{ flex: 1, overflow: 'auto', padding: '0 0 16px' }}>
            <List
              dataSource={chatMessages}
              renderItem={(msg) => (
                <List.Item style={{ border: 'none', padding: '8px 0' }}>
                  <List.Item.Meta
                    avatar={
                      <Avatar
                        icon={msg.role === 'assistant' ? <RobotOutlined /> : <UserOutlined />}
                        style={{
                          backgroundColor: msg.role === 'assistant' ? '#1677ff' : '#52c41a',
                        }}
                      />
                    }
                    description={
                      <Card
                        size="small"
                        style={{
                          backgroundColor: msg.role === 'assistant' ? '#f0f5ff' : '#f6ffed',
                          border: 'none',
                        }}
                      >
                        <Text>{msg.content}</Text>
                      </Card>
                    }
                  />
                </List.Item>
              )}
            />
            {chatLoading && (
              <div style={{ textAlign: 'center', padding: 16 }}>
                <Text type="secondary">正在思考中...</Text>
              </div>
            )}
          </div>
          <div style={{ display: 'flex', gap: 8, padding: '16px 0' }}>
            <Input
              value={chatInput}
              onChange={(e) => setChatInput(e.target.value)}
              onPressEnter={handleSendChat}
              placeholder="输入消息..."
              disabled={chatLoading}
            />
            <Button
              type="primary"
              icon={<SendOutlined />}
              onClick={handleSendChat}
              loading={chatLoading}
            >
              发送
            </Button>
          </div>
        </div>
      </Drawer>
    </div>
  );
};

export default Agent;
