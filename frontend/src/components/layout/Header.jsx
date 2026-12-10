import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

const pageNames = {
  '/dashboard': 'Tổng quan vận hành', '/search': 'Tra cứu thông tin', '/statistics': 'Thống kê khoản thu',
  '/fees/types': 'Loại phí', '/fees/campaigns': 'Đợt thu phí', '/fees/receivables': 'Công nợ',
  '/fees/payments': 'Lịch sử giao dịch', '/profile': 'Thông tin cá nhân', '/change-password': 'Đổi mật khẩu',
};

export default function Header({ onMenuClick }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);

  // UC03: Dang xuat
  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <header className="header">
      <div className="header-left">
        <button className="menu-toggle" onClick={onMenuClick} aria-label="Mở menu">☰</button>
        <div className="breadcrumb"><span>BlueMoon Management</span><b>/</b><strong>{pageNames[location.pathname] || 'Quản lý dữ liệu'}</strong></div>
      </div>
      <div className="header-actions">
        <button className="notification-button" aria-label="Thông báo">♢<span /></button>
        <div className="user-menu-wrap">
          <button className="user-menu-button" onClick={() => setMenuOpen((value) => !value)} aria-expanded={menuOpen}>
            <span className="avatar">{(user?.fullName || user?.username || 'U').charAt(0).toUpperCase()}</span>
            <span className="user-meta"><strong>{user?.fullName || user?.username || 'Người dùng'}</strong><small>Quản trị viên</small></span>
            <span className="chevron">⌄</span>
          </button>
          {menuOpen && <div className="user-dropdown">
            <button onClick={() => { setMenuOpen(false); navigate('/profile'); }}>◎ Thông tin cá nhân</button>
            <button onClick={() => { setMenuOpen(false); navigate('/change-password'); }}>◇ Đổi mật khẩu</button>
            <button className="dropdown-danger" onClick={handleLogout}>↪ Đăng xuất</button>
          </div>}
        </div>
      </div>
    </header>
  );
}