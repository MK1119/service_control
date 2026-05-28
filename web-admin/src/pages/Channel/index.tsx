import React, { useRef, useState } from 'react';
import {
  Modal, Form, Input, Select, Tag, message, Popconfirm, Button, Space,
  Card, Descriptions, Divider, Switch, Badge,
} from 'antd';
import {
  PlusOutlined, EditOutlined, DeleteOutlined,
  WechatOutlined, CheckCircleOutlined,
} from '@ant-design/icons';
import { ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import type { Channel, ChannelCreateRequest } from '../../services/knowledge';
import { getChannelList, createChannel, updateChannel, deleteChannel } from '../../services/knowledge';

const Channel: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [modalVisible, setModalVisible] = useState(false);
  const [editingRecord, setEditingRecord] = useState<Channel | null>(null);
  const [form] = Form.useForm();

  const columns: ProColumns<Channel>[] = [
    {
      title: '渠道ID',
      dataIndex: 'id',
      width: 120,
      copyable: true,
      ellipsis: true,
      hideInSearch: true,
    },
    {
      title: '渠道名称',
      dataIndex: 'name',
      width: 150,
    },
    {
      title: '类型',
      dataIndex: 'type',
      width: 120,
      valueType: 'select',
      valueEnum: {
        feishu: { text: '飞书', status: 'Processing' },
        dingtalk: { text: '钉钉', status: 'Processing' },
        wechat: { text: '企业微信', status: 'Processing' },
        webhook: { text: 'Webhook', status: 'Default' },
        api: { text: 'API', status: 'Warning' },
      },
      render: (_, record) => {
        const typeMap: Record<string, { color: string; text: string; icon: React.ReactNode }> = {
          feishu: { color: 'blue', text: '飞书', icon: <WechatOutlined /> },
          dingtalk: { color: 'blue', text: '钉钉', icon: <WechatOutlined /> },
          wechat: { color: 'green', text: '企业微信', icon: <WechatOutlined /> },
          webhook: { color: 'orange', text: 'Webhook', icon: null },
          api: { color: 'purple', text: 'API', icon: null },
        };
        const t = typeMap[record.type] || { color: 'default', text: record.type, icon: null };
        return (
          <Tag color={t.color} icon={t.icon}>
            {t.text}
          </Tag>
        );
      },
    },
    {
      title: '所属租户',
      dataIndex: 'tenantName',
      width: 130,
      hideInSearch: true,
    },
    {
      title: '绑定Agent',
      dataIndex: 'agentName',
      width: 130,
      hideInSearch: true,
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      valueType: 'select',
      valueEnum: {
        active: { text: '启用', status: 'Success' },
        inactive: { text: '停用', status: 'Error' },
      },
      render: (_, record) => (
        <Badge
          status={record.status === 'active' ? 'success' : 'error'}
          text={record.status === 'active' ? '已启用' : '已停用'}
        />
      ),
    },
    {
      title: '最后活跃',
      dataIndex: 'lastActiveAt',
      width: 170,
      hideInSearch: true,
      valueType: 'dateTime',
    },
    {
      title: '操作',
      valueType: 'option',
      width: 160,
      render: (_, record) => (
        <Space>
          <Button
            type="link"
            size="small"
            icon={<EditOutlined />}
            onClick={() => handleEdit(record)}
          >
            编辑
          </Button>
          <Popconfirm
            title="确定删除该渠道吗？"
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

  const handleEdit = (record: Channel) => {
    setEditingRecord(record);
    form.setFieldsValue(record);
    setModalVisible(true);
  };

  const handleDelete = async (id: string) => {
    try {
      await deleteChannel(id);
      message.success('删除成功');
      actionRef.current?.reload();
    } catch {
      message.error('删除失败');
    }
  };

  const handleSubmit = async () => {
    try {
      const values = await form.validateFields();
      if (editingRecord) {
        await updateChannel(editingRecord.id, values);
        message.success('更新成功');
      } else {
        await createChannel(values as ChannelCreateRequest);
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
      <ProTable<Channel>
        headerTitle="渠道管理"
        actionRef={actionRef}
        rowKey="id"
        columns={columns}
        request={async (params) => {
          const { current, pageSize, ...rest } = params;
          const result = await getChannelList({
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
            新建渠道
          </Button>,
        ]}
        search={{
          labelWidth: 'auto',
          defaultCollapsed: false,
        }}
        pagination={{
          defaultPageSize: 10,
          showSizeChanger: true,
        }}
      />

      <Modal
        title={editingRecord ? '编辑渠道' : '新建渠道'}
        open={modalVisible}
        onOk={handleSubmit}
        onCancel={() => setModalVisible(false)}
        width={650}
        destroyOnClose
      >
        <Form form={form} layout="vertical" preserve={false}>
          <Form.Item
            name="name"
            label="渠道名称"
            rules={[{ required: true, message: '请输入渠道名称' }]}
          >
            <Input placeholder="请输入渠道名称" />
          </Form.Item>
          <Form.Item
            name="type"
            label="渠道类型"
            rules={[{ required: true, message: '请选择渠道类型' }]}
          >
            <Select
              placeholder="请选择渠道类型"
              options={[
                { value: 'feishu', label: '飞书' },
                { value: 'dingtalk', label: '钉钉' },
                { value: 'wechat', label: '企业微信' },
                { value: 'webhook', label: 'Webhook' },
                { value: 'api', label: 'API' },
              ]}
            />
          </Form.Item>
          <Form.Item name="agentId" label="绑定Agent">
            <Select
              placeholder="请选择要绑定的Agent"
              allowClear
              options={[]}
            />
          </Form.Item>

          <Divider orientation="left">飞书配置</Divider>
          <Form.Item name="feishuAppId" label="App ID">
            <Input placeholder="飞书应用 App ID" />
          </Form.Item>
          <Form.Item name="feishuAppSecret" label="App Secret">
            <Input.Password placeholder="飞书应用 App Secret" />
          </Form.Item>
          <Form.Item name="feishuEncryptKey" label="Encrypt Key">
            <Input.Password placeholder="事件订阅 Encrypt Key" />
          </Form.Item>
          <Form.Item name="feishuVerificationToken" label="Verification Token">
            <Input placeholder="事件订阅 Verification Token" />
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
    </div>
  );
};

export default Channel;
