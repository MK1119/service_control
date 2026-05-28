import React, { useState } from 'react';
import { Outlet, useNavigate, useLocation } from 'react-router-dom';
import { ProLayout } from '@ant-design/pro-components';
import {
  DashboardOutlined,
  TeamOutlined,
  UserOutlined,
  RobotOutlined,
  ApiOutlined,
  BookOutlined,
  ShareAltOutlined,
  LineChartOutlined,
  SettingOutlined,
  LogoutOutlined,
} from '@ant-design/icons';
import { Dropdown, Avatar, Space, message } from 'antd';

const menuRoute = {
  path: '/',
  name: '首页',
  routes: [
    {
      path: '/dashboard',
      name: '仪表盘',
      icon: <DashboardOutlined />,
    },
    {
      path: '/tenant',
      name: '租户管理',
      icon: <TeamOutlined />,
    },
    {
      path: '/user',
      name: '用户管理',
      icon: <UserOutlined />,
    },
    {
      path: '/agent',
      name: 'Agent管理',
      icon: <RobotOutlined />,
    },
    {
      path: '/model',
      name: '模型管理',
      icon: <ApiOutlined />,
    },
    {
      path: '/knowledge',
      name: '知识库',
      icon: <BookOutlined />,
    },
    {
      path: '/channel',
      name: '渠道管理',
      icon: <ShareAltOutlined />,
    },
    {
      path: '/forecast',
      name: '预测服务',
      icon: <LineChartOutlined />,
    },
  ],
};

const BasicLayout: React.FC = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const [collapsed, setCollapsed] = useState(false);

  const handleLogout = () => {
    localStorage.removeItem('token');
    message.success('已退出登录');
    navigate('/login');
  };

  return (
    <ProLayout
      title="云平台管理后台"
      logo={null}
      layout="mix"
      fixSiderbar
      collapsed={collapsed}
      onCollapse={setCollapsed}
      location={{ pathname: location.pathname }}
      route={menuRoute}
      token={{
        sider: {
          colorMenuBackground: '#fff',
          colorTextMenu: '#595959',
          colorTextMenuSelected: '#1677ff',
          colorBgMenuItemSelected: '#e6f4ff',
        },
        header: {
          colorBgHeader: '#fff',
          colorHeaderTitle: '#1a1a1a',
        },
      }}
      menuItemRender={(item, dom) => (
        <div onClick={() => item.path && navigate(item.path)}>{dom}</div>
      )}
      avatarProps={{
        src: undefined,
        size: 'small',
        title: '管理员',
        render: (_props, dom) => (
          <Dropdown
            menu={{
              items: [
                {
                  key: 'settings',
                  icon: <SettingOutlined />,
                  label: '系统设置',
                },
                {
                  type: 'divider',
                },
                {
                  key: 'logout',
                  icon: <LogoutOutlined />,
                  label: '退出登录',
                  onClick: handleLogout,
                },
              ],
            }}
          >
            {dom}
          </Dropdown>
        ),
      }}
      actionsRender={() => [
        <Space key="version">
          <span style={{ fontSize: 12, color: '#999' }}>v1.0.0</span>
        </Space>,
      ]}
      footerRender={() => (
        <div style={{ textAlign: 'center', padding: '16px 0', color: '#999', fontSize: 12 }}>
          云平台管理后台 &copy; 2024
        </div>
      )}
      menuProps={{
        defaultSelectedKeys: [location.pathname],
      }}
    >
      <Outlet />
    </ProLayout>
  );
};

export default BasicLayout;
