import React, { useRef, useState } from 'react';
import {
  Modal, Form, Input, Select, Upload, Tag, message, Popconfirm, Button, Space,
  Progress, Table, Typography,
} from 'antd';
import {
  PlusOutlined, EditOutlined, DeleteOutlined,
  UploadOutlined, FileTextOutlined, DeleteRowOutlined,
} from '@ant-design/icons';
import { ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import type { KnowledgeBase, Document } from '../../services/knowledge';
import {
  getKnowledgeList, createKnowledgeBase, updateKnowledgeBase, deleteKnowledgeBase,
  getDocuments, uploadDocument, deleteDocument,
} from '../../services/knowledge';

const { Text } = Typography;

const Knowledge: React.FC = () => {
  const actionRef = useRef<ActionType>();
  const [modalVisible, setModalVisible] = useState(false);
  const [uploadModalVisible, setUploadModalVisible] = useState(false);
  const [editingRecord, setEditingRecord] = useState<KnowledgeBase | null>(null);
  const [selectedKB, setSelectedKB] = useState<KnowledgeBase | null>(null);
  const [documents, setDocuments] = useState<Document[]>([]);
  const [docLoading, setDocLoading] = useState(false);
  const [form] = Form.useForm();

  const columns: ProColumns<KnowledgeBase>[] = [
    {
      title: '知识库ID',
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
      title: '所属租户',
      dataIndex: 'tenantName',
      width: 130,
      hideInSearch: true,
    },
    {
      title: '文档数',
      dataIndex: 'documentCount',
      width: 80,
      hideInSearch: true,
    },
    {
      title: '向量维度',
      dataIndex: 'embeddingDimension',
      width: 100,
      hideInSearch: true,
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
      width: 250,
      render: (_, record) => (
        <Space>
          <Button
            type="link"
            size="small"
            icon={<UploadOutlined />}
            onClick={() => handleUpload(record)}
          >
            上传文档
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
            title="确定删除该知识库吗？所有文档也将被删除。"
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

  const docColumns: ProColumns<Document>[] = [
    {
      title: '文件名',
      dataIndex: 'filename',
      width: 200,
      render: (_, record) => (
        <Space>
          <FileTextOutlined />
          <Text>{record.filename}</Text>
        </Space>
      ),
    },
    {
      title: '类型',
      dataIndex: 'fileType',
      width: 80,
    },
    {
      title: '大小',
      dataIndex: 'fileSize',
      width: 100,
      render: (_, record) => {
        const size = record.fileSize;
        if (size < 1024) return `${size} B`;
        if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`;
        return `${(size / (1024 * 1024)).toFixed(1)} MB`;
      },
    },
    {
      title: '分块数',
      dataIndex: 'chunkCount',
      width: 80,
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (_, record) => {
        const statusMap: Record<string, { color: string; text: string }> = {
          processing: { color: 'processing', text: '处理中' },
          completed: { color: 'success', text: '已完成' },
          failed: { color: 'error', text: '失败' },
        };
        const s = statusMap[record.status] || { color: 'default', text: record.status };
        return <Tag color={s.color}>{s.text}</Tag>;
      },
    },
    {
      title: '操作',
      valueType: 'option',
      width: 80,
      render: (_, record) => (
        <Popconfirm
          title="确定删除该文档吗？"
          onConfirm={() => handleDeleteDoc(record.id)}
          okText="确定"
          cancelText="取消"
        >
          <Button type="link" size="small" danger icon={<DeleteOutlined />}>
            删除
          </Button>
        </Popconfirm>
      ),
    },
  ];

  const handleUpload = async (record: KnowledgeBase) => {
    setSelectedKB(record);
    setUploadModalVisible(true);
    setDocLoading(true);
    try {
      const docs = await getDocuments(record.id);
      setDocuments(docs);
    } catch {
      setDocuments([]);
    } finally {
      setDocLoading(false);
    }
  };

  const handleDeleteDoc = async (docId: string) => {
    try {
      await deleteDocument(docId);
      message.success('删除成功');
      if (selectedKB) {
        const docs = await getDocuments(selectedKB.id);
        setDocuments(docs);
      }
    } catch {
      message.error('删除失败');
    }
  };

  const handleCreate = () => {
    setEditingRecord(null);
    form.resetFields();
    setModalVisible(true);
  };

  const handleEdit = (record: KnowledgeBase) => {
    setEditingRecord(record);
    form.setFieldsValue(record);
    setModalVisible(true);
  };

  const handleDelete = async (id: string) => {
    try {
      await deleteKnowledgeBase(id);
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
        await updateKnowledgeBase(editingRecord.id, values);
        message.success('更新成功');
      } else {
        await createKnowledgeBase(values);
        message.success('创建成功');
      }
      setModalVisible(false);
      actionRef.current?.reload();
    } catch {
      message.error('操作失败');
    }
  };

  const handleUploadFile = async (file: File) => {
    if (!selectedKB) return;
    try {
      await uploadDocument(selectedKB.id, file);
      message.success('上传成功');
      const docs = await getDocuments(selectedKB.id);
      setDocuments(docs);
    } catch {
      message.error('上传失败');
    }
    return false;
  };

  return (
    <div>
      <ProTable<KnowledgeBase>
        headerTitle="知识库管理"
        actionRef={actionRef}
        rowKey="id"
        columns={columns}
        request={async (params) => {
          const { current, pageSize, ...rest } = params;
          const result = await getKnowledgeList({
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
            新建知识库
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

      {/* Create/Edit Knowledge Base Modal */}
      <Modal
        title={editingRecord ? '编辑知识库' : '新建知识库'}
        open={modalVisible}
        onOk={handleSubmit}
        onCancel={() => setModalVisible(false)}
        width={600}
        destroyOnClose
      >
        <Form form={form} layout="vertical" preserve={false}>
          <Form.Item
            name="name"
            label="知识库名称"
            rules={[{ required: true, message: '请输入知识库名称' }]}
          >
            <Input placeholder="请输入知识库名称" />
          </Form.Item>
          <Form.Item name="description" label="描述">
            <Input.TextArea rows={3} placeholder="请输入描述" />
          </Form.Item>
          <Form.Item name="embeddingModel" label="向量化模型" initialValue="text-embedding-ada-002">
            <Select
              options={[
                { value: 'text-embedding-ada-002', label: 'text-embedding-ada-002' },
                { value: 'text-embedding-3-small', label: 'text-embedding-3-small' },
                { value: 'text-embedding-3-large', label: 'text-embedding-3-large' },
              ]}
            />
          </Form.Item>
          <Form.Item name="chunkSize" label="分块大小" initialValue={512}>
            <Input type="number" placeholder="512" />
          </Form.Item>
          <Form.Item name="chunkOverlap" label="分块重叠" initialValue={50}>
            <Input type="number" placeholder="50" />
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

      {/* Document Upload & Management Modal */}
      <Modal
        title={`文档管理 - ${selectedKB?.name || ''}`}
        open={uploadModalVisible}
        onCancel={() => setUploadModalVisible(false)}
        footer={null}
        width={800}
      >
        <Upload.Dragger
          name="file"
          multiple
          beforeUpload={handleUploadFile}
          showUploadList={false}
          accept=".pdf,.doc,.docx,.txt,.md,.csv,.json"
          style={{ marginBottom: 16 }}
        >
          <p className="ant-upload-drag-icon">
            <UploadOutlined style={{ fontSize: 32, color: '#1677ff' }} />
          </p>
          <p className="ant-upload-text">点击或拖拽文件到此区域上传</p>
          <p className="ant-upload-hint">
            支持 PDF、Word、TXT、Markdown、CSV、JSON 格式
          </p>
        </Upload.Dragger>
        <Table
          columns={docColumns}
          dataSource={documents}
          rowKey="id"
          loading={docLoading}
          size="small"
          pagination={{ pageSize: 5 }}
        />
      </Modal>
    </div>
  );
};

export default Knowledge;
