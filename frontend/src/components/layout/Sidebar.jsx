import { NavLink } from 'react-router-dom';

const groups = [
  {
    label: 'Tổng quan',
    items: [{ to: '/dashboard', label: 'Dashboard', icon: '⌂' }],
  },
  {
    label: 'Quản lý cư dân',
    items: [
      { to: '/housing/apartments', label: 'Căn hộ', icon: '▦' },
      { to: '/housing/households', label: 'Hộ gia đình', icon: '⌂' },
      { to: '/housing/residents', label: 'Cư dân', icon: '♙' },
      { to: '/housing/members', label: 'Chủ hộ & thành viên', icon: '♧' },
    ],
  },
  {
    label: 'Quản lý thu phí',
    items: [
      { to: '/fees/types', label: 'Loại phí', icon: '₫' },
      { to: '/fees/campaigns', label: 'Đợt thu phí', icon: '▤' },
      { to: '/fees/receivables', label: 'Công nợ', icon: '!' },
      { to: '/fees/payments', label: 'Lịch sử giao dịch', icon: '↔' },
    ],
  },
  {
    label: 'Báo cáo',
    items: [{ to: '/statistics', label: 'Thống kê khoản thu', icon: '▥' }],
  },
  {
    label: 'Hệ thống',
    items: [
      { to: '/search', label: 'Tra cứu thông tin', icon: '⌕' },
      { to: '/profile', label: 'Thông tin cá nhân', icon: '◎' },
      { to: '/change-password', label: 'Đổi mật khẩu', icon: '◇' },
    ],
  },
];

export default function Sidebar({ open, onClose }) {
  return (
    <>
      <button className={`sidebar-overlay ${open ? 'is-visible' : ''}`} aria-label="Đóng menu" onClick={onClose} />
      <aside className={`sidebar ${open ? 'is-open' : ''}`}>
      <div className="sidebar-brand">
        <div className="brand-mark" aria-hidden="true">B</div>
        <div>
          <strong>BlueMoon</strong>
          <span>Management</span>
        </div>
        <button className="sidebar-close" onClick={onClose} aria-label="Đóng menu">×</button>
      </div>
      <div className="sidebar-caption">Quản lý vận hành chung cư</div>
      <nav className="sidebar-nav">
        {groups.map((group) => (
          <div className="nav-group" key={group.label}>
            <div className="nav-group-label">{group.label}</div>
            {group.items.map((item) => (
              <NavLink key={item.to} to={item.to} onClick={onClose} className="nav-item" title={item.label}>
                <span className="nav-icon" aria-hidden="true">{item.icon}</span>
                <span>{item.label}</span>
              </NavLink>
            ))}
          </div>
        ))}
      </nav>
      <div className="sidebar-footer">BlueMoon Management <span>v1.0</span></div>
      </aside>
    </>
  );
}
