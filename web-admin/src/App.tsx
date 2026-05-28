import React from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { ConfigProvider } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import BasicLayout from './layouts/BasicLayout';
import Dashboard from './pages/Dashboard';
import Tenant from './pages/Tenant';
import User from './pages/User';
import Agent from './pages/Agent';
import Model from './pages/Model';
import Knowledge from './pages/Knowledge';
import Channel from './pages/Channel';
import Forecast from './pages/Forecast';

const App: React.FC = () => {
  return (
    <ConfigProvider locale={zhCN}>
      <Routes>
        <Route path="/" element={<BasicLayout />}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<Dashboard />} />
          <Route path="tenant" element={<Tenant />} />
          <Route path="user" element={<User />} />
          <Route path="agent" element={<Agent />} />
          <Route path="model" element={<Model />} />
          <Route path="knowledge" element={<Knowledge />} />
          <Route path="channel" element={<Channel />} />
          <Route path="forecast" element={<Forecast />} />
        </Route>
      </Routes>
    </ConfigProvider>
  );
};

export default App;
