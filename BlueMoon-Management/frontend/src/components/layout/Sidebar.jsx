import { NavLink } from 'react-router-dom';

export default function Sidebar() {
  return (
    <aside className="sidebar">
      <div className="sidebar-brand">BlueMoon Admin</div>
      <nav className="sidebar-nav">
        <NavLink to="/fees" className="nav-item">Quản lý thu phí</NavLink>
        <NavLink to="/payments" className="nav-item">Lịch sử thu phí</NavLink>
        <NavLink to="/dashboard" className="nav-item">
          Tổng quan (Dashboard)
        </NavLink>
        <NavLink to="/search" className="nav-item">
          Tra cứu thông tin
        </NavLink>
        <NavLink to="/statistics" className="nav-item">
          Thống kê khoản thu
        </NavLink>
        <NavLink to="/profile" className="nav-item">
          Thông tin cá nhân
        </NavLink>
        <NavLink to="/change-password" className="nav-item">
          Đổi mật khẩu
        </NavLink>
      </nav>
    </aside>
  );
}
