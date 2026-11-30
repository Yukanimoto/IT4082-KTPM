import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';

export default function Header() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  // UC03: Dang xuat
  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <header className="header">
      <div>Hệ thống Quản lý Thu phí Chung cư BlueMoon</div>
      <div className="header-actions">
        <span>Xin chào, <strong>{user?.fullName || user?.username}</strong></span>
        <button onClick={handleLogout} className="btn btn-danger">
          Đăng xuất
        </button>
      </div>
    </header>
  );
}