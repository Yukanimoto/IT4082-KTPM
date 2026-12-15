import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute from './ProtectedRoute';
import MainLayout from '../components/layout/MainLayout';
import Login from '../pages/auth/Login';
import Register from '../pages/auth/Register';
import Profile from '../pages/auth/Profile';
import ChangePassword from '../pages/auth/ChangePassword';
import Dashboard from '../pages/dashboard/Dashboard';
import SearchPage from '../pages/search/SearchPage';
import FeeTypes from '../pages/fees/FeeTypes';
import Campaigns from '../pages/fees/Campaigns';
import Receivables from '../pages/fees/Receivables';
import PaymentHistory from '../pages/fees/PaymentHistory';
import VoluntaryContributions from '../pages/fees/VoluntaryContributions';
import Housing from '../pages/housing/Housing';

export default function AppRoutes() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />

        <Route element={<ProtectedRoute />}>
          <Route element={<MainLayout />}>
            {['apartments', 'households', 'residents', 'members'].map(resource => <Route key={resource} path={`/housing/${resource}`} element={<Housing key={resource} resource={resource} />} />)}
            <Route path="/dashboard" element={<Dashboard />} />
            <Route path="/search" element={<SearchPage />} />
            <Route path="/fees/types" element={<FeeTypes />} />
            <Route path="/fees/campaigns" element={<Campaigns />} />
            <Route path="/fees/receivables" element={<Receivables />} />
            <Route path="/fees/payments" element={<PaymentHistory />} />
            <Route path="/fees/voluntary" element={<VoluntaryContributions />} />
            <Route path="/profile" element={<Profile />} />
            <Route path="/change-password" element={<ChangePassword />} />
          </Route>
        </Route>

        <Route path="*" element={<Navigate to="/dashboard" replace />} />
      </Routes>
    </BrowserRouter>
  );
}