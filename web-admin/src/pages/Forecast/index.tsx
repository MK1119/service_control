import React, { useRef, useState } from 'react';
import {
  Modal, Form, Input, Select, Tag, message, Popconfirm, Button, Space,
  Card, Descriptions, Progress, Timeline, Typography, InputNumber,
} from 'antd';
import {
  PlusOutlined, EditOutlined, DeleteOutlined,
  PlayCircleOutlined, PauseCircleOutlined, ReloadOutlined,
  CheckCircleOutlined, ClockCircleOutlined,
} from '@ant-design/icons';
import { ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import type { ForecastTask, ForecastCreateRequest } from '../../services/forecast';
import {
  getForecastList, createForecast, updateForecast, deleteForecast,
  triggerForecast,
} from '../../services/forecast';

const { Text } = Typography;
const { TextArea } = Input;

const Forecast: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [modalVisible, setModalVisible] = useState(false);
  const [detailVisible, setDetailVisible] = useState(false);
  const [editingRecord, setEditingRecord] = useState<ForecastTask | null>(null);
  const [selectedTask, setSelectedTask] = useState<ForecastTask | null>(null);
  const [form] = Form.useForm();

  const columns: ProColumns<ForecastTask>[] = [
    {
      title: '任务ID',
      dataIndex: 'id',
      width: 120,
      copyable: true,
      ellipsis: true,
      hideInSearch: true,
    },
    {
      title: '任务名称',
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
      title: '所属租户',
      dataIndex: 'tenantName',
      width: 130,
      hideInSearch: true,
    },
    {
      title: '模型',
      dataIndex: 'modelName',
      width: 130,
      hideInSearch: true,
    },
    {
      title: '调度规则',
      dataIndex: 'cronExpression',
      width: 130,
      hideInSearch: true,
      render: (_, record) => (
        <Text code>{record.cronExpression || '手动触发'}</Text>
      ),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      valueType: 'select',
      valueEnum: {
        running: { text: '运行中', status: 'Processing' },
        completed: { text: '已完成', status: 'Success' },
        failed: { text: '失败', status: 'Error' },
        pending: { text: '待执行', status: 'Default' },
        paused: { text: '已暂停', status: 'Warning' },
      },
      render: (_, record) => {
        const statusMap: Record<string, { color: string; text: string; icon: React.ReactNode }> = {
          running: { color: 'processing', text: '运行中', icon: <ReloadOutlined spin /> },
          completed: { color: 'success', text: '已完成', icon: <CheckCircleOutlined /> },
          failed: { color: 'error', text: '失败', icon: null },
          pending: { color: 'default', text: '待执行', icon: <ClockCircleOutlined /> },
          paused: { color: 'warning', text: '已暂停', icon: <PauseCircleOutlined /> },
        };
        const s = statusMap[record.status] || { color: 'default', text: record.status, icon: null };
        return <Tag color={s.color} icon={s.icon}>{s.text}</Tag>;
      },
    },
    {
      title: '进度',
      dataIndex: 'progress',
      width: 120,
      hideInSearch: true,
      render: (_, record) => (
        <Progress
          percent={record.progress || 0}
          size="small"
          status={record.status === 'failed' ? 'exception' : undefined}
        />
      ),
    },
    {
      title: '最后执行',
      dataIndex: 'lastRunAt',
      width: 170,
      hideInSearch: true,
      valueType: 'dateTime',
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
            onClick={() => handleTrigger(record)}
            disabled={record.status === 'running'}
          >
            执行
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
            title="确定删除该任务吗？"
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

  const handleTrigger = async (record: ForecastTask) => {
    try {
      await triggerForecast(record.id);
      message.success('任务已触发执行');
      actionRef.current?.reload();
    } catch {
      message.error('触发失败');
    }
  };

  const handleCreate = () => {
    setEditingRecord(null);
    form.resetFields();
    setModalVisible(true);
  };

  const handleEdit = (record: ForecastTask) => {
    setEditingRecord(record);
    form.setFieldsValue(record);
    setModalVisible(true);
  };

  const handleDelete = async (id: string) => {
    try {
      await deleteForecast(id);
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
        await updateForecast(editingRecord.id, values);
        message.success('更新成功');
      } else {
        await createForecast(values as ForecastCreateRequest);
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
      <ProTable<ForecastTask>
        headerTitle="预测任务"
        actionRef={actionRef}
        rowKey="id"
        columns={columns}
        request={async (params) => {
          const { current, pageSize, ...rest } = params;
          const result = await getForecastList({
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
            新建任务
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
        title={editingRecord ? '编辑预测任务' : '新建预测任务'}
        open={modalVisible}
        onOk={handleSubmit}
        onCancel={() => setModalVisible(false)}
        width={650}
        destroyOnClose
      >
        <Form form={form} layout="vertical" preserve={false}>
          <Form.Item
            name="name"
            label="任务名称"
            rules={[{ required: true, message: '请输入任务名称' }]}
          >
            <Input placeholder="请输入任务名称" />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <TextArea rows={2} placeholder="请输入描述" />
          </Form.Item>
          <Form.Item
            name="modelName"
            label="预测模型"
            rules={[{ required: true, message: '请选择预测模型' }]}
          >
            <Select
              placeholder="请选择预测模型"
              options={[
                { value: 'gpt-4', label: 'GPT-4' },
                { value: 'claude-3-opus', label: 'Claude 3 Opus' },
                { value: 'prophet', label: 'Prophet (时序)' },
                { value: 'arima', label: 'ARIMA (时序)' },
                { value: 'custom', label: '自定义模型' },
              ]}
            />
          </Form.Item>
          <Form.Item
            name="taskType"
            label="任务类型"
            rules={[{ required: true, message: '请选择任务类型' }]}
          >
            <Select
              placeholder="请选择任务类型"
              options={[
                { value: 'llm_forecast', label: 'LLM预测' },
                { value: 'time_series', label: '时序预测' },
                { value: 'classification', label: '分类预测' },
                { value: 'regression', label: '回归预测' },
              ]}
            />
          </Form.Item>
          <Form.Item name="cronExpression" label="调度规则 (Cron)">
            <Input placeholder="0 0 * * * (每天零点)" />
          </Form.Item>
          <Form.Item name="dataConfig" label="数据配置 (JSON)">
            <TextArea rows={4} placeholder='{"source": "database", "query": "...", "columns": []}' />
          </Form.Item>
          <Form.Item name="promptTemplate" label="预测提示词模板">
            <TextArea rows={4} placeholder="请输入预测提示词模板，支持 {{变量}} 占位符" />
          </Form.Item>
          <Form.Item name="status" label="状态" initialValue="active">
            <Select
              options={[
                { value: 'active', label: '启用' },
                { value: 'inactive', label: '停用' },
                { value: 'paused', label: '暂停' },
              ]}
            />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
};

export default Forecast;
