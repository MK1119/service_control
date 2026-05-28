import React, { useRef, useState, useEffect } from 'react';
import {
  Modal, Form, Input, Select, Tag, message, Popconfirm, Button, Space, Badge, Tooltip,
} from 'antd';
import {
  PlusOutlined, EditOutlined, DeleteOutlined,
  CheckCircleOutlined, CloseCircleOutlined, LoadingOutlined,
} from '@ant-design/icons';
import { ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import type { ModelProvider, ModelCreateRequest } from '../../services/model';
import {
  getModelList, createModel, updateModel, deleteModel, checkModelHealth,
} from '../../services/model';

const Model: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [modalVisible, setModalVisible] = useState(false);
  const [editingRecord, setEditingRecord] = useState<ModelProvider | null>(null);
  const [healthStatuses, setHealthStatuses] = useState<Record<string, boolean | null>>({});
  const [form] = Form.useForm();

  const columns: ProColumns<ModelProvider>[] = [
    {
      title: '模型ID',
      dataIndex: 'id',
      width: 120,
      copyable: true,
      ellipsis: true,
      hideInSearch: true,
    },
    {
      title: '模型名称',
      dataIndex: 'name',
      width: 150,
    },
    {
      title: '提供商',
      dataIndex: 'provider',
      width: 120,
      valueType: 'select',
      valueEnum: {
        openai: { text: 'OpenAI', status: 'Processing' },
        anthropic: { text: 'Anthropic', status: 'Processing' },
        alibaba: { text: '阿里云', status: 'Processing' },
        deepseek: { text: 'DeepSeek', status: 'Processing' },
        local: { text: '本地部署', status: 'Default' },
      },
    },
    {
      title: '模型类型',
      dataIndex: 'modelType',
      width: 100,
      hideInSearch: true,
    },
    {
      title: 'API端点',
      dataIndex: 'endpoint',
      width: 200,
      ellipsis: true,
      hideInSearch: true,
    },
    {
      title: '健康状态',
      dataIndex: 'health',
      width: 100,
      hideInSearch: true,
      render: (_, record) => {
        const status = healthStatuses[record.id];
        if (status === true) {
          return <Badge status="success" text="正常" />;
        } else if (status === false) {
          return <Badge status="error" text="异常" />;
        }
        return <Badge status="processing" text="检测中" />;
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
      width: 200,
      render: (_, record) => (
        <Space>
          <Tooltip title="健康检查">
            <Button
              type="link"
              size="small"
              icon={<CheckCircleOutlined />}
              onClick={() => handleHealthCheck(record)}
            />
          </Tooltip>
          <Button
            type="link"
            size="small"
            icon={<EditOutlined />}
            onClick={() => handleEdit(record)}
          >
            编辑
          </Button>
          <Popconfirm
            title="确定删除该模型吗？"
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

  const handleHealthCheck = async (record: ModelProvider) => {
    setHealthStatuses((prev) => ({ ...prev, [record.id]: null }));
    try {
      const healthy = await checkModelHealth(record.id);
      setHealthStatuses((prev) => ({ ...prev, [record.id]: healthy }));
      message.info(healthy ? '模型服务正常' : '模型服务异常');
    } catch {
      setHealthStatuses((prev) => ({ ...prev, [record.id]: false }));
      message.error('健康检查失败');
    }
  };

  const handleCreate = () => {
    setEditingRecord(null);
    form.resetFields();
    setModalVisible(true);
  };

  const handleEdit = (record: ModelProvider) => {
    setEditingRecord(record);
    form.setFieldsValue(record);
    setModalVisible(true);
  };

  const handleDelete = async (id: string) => {
    try {
      await deleteModel(id);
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
        await updateModel(editingRecord.id, values);
        message.success('更新成功');
      } else {
        await createModel(values as ModelCreateRequest);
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
      <ProTable<ModelProvider>
        headerTitle="模型管理"
        actionRef={actionRef}
        rowKey="id"
        columns={columns}
        request={async (params) => {
          const { current, pageSize, ...rest } = params;
          const result = await getModelList({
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
            新增模型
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
        title={editingRecord ? '编辑模型' : '新增模型'}
        open={modalVisible}
        onOk={handleSubmit}
        onCancel={() => setModalVisible(false)}
        width={650}
        destroyOnClose
      >
        <Form form={form} layout="vertical" preserve={false}>
          <Form.Item
            name="name"
            label="模型名称"
            rules={[{ required: true, message: '请输入模型名称' }]}
          >
            <Input placeholder="例如: gpt-4, claude-3-opus" />
          </Form.Item>
          <Form.Item
            name="provider"
            label="提供商"
            rules={[{ required: true, message: '请选择提供商' }]}
          >
            <Select
              placeholder="请选择提供商"
              options={[
                { value: 'openai', label: 'OpenAI' },
                { value: 'anthropic', label: 'Anthropic' },
                { value: 'alibaba', label: '阿里云 (通义千问)' },
                { value: 'deepseek', label: 'DeepSeek' },
                { value: 'local', label: '本地部署' },
              ]}
            />
          </Form.Item>
          <Form.Item name="modelType" label="模型类型">
            <Select
              options={[
                { value: 'chat', label: '对话模型' },
                { value: 'embedding', label: '嵌入模型' },
                { value: 'completion', label: '补全模型' },
                { value: 'image', label: '图像模型' },
              ]}
            />
          </Form.Item>
          <Form.Item
            name="endpoint"
            label="API端点"
            rules={[{ required: true, message: '请输入API端点' }]}
          >
            <Input placeholder="https://api.openai.com/v1" />
          </Form.Item>
          <Form.Item name="apiKey" label="API密钥">
            <Input.Password placeholder="请输入API密钥" />
          </Form.Item>
          <Form.Item name="maxTokens" label="最大Token数">
            <Input type="number" placeholder="4096" />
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

export default Model;
