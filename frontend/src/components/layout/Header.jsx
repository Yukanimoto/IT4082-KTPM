import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import Icon from '../ui/Icon';
import { Avatar, Button, Dropdown } from '../ui/Controls';

export default function Header({ open, page }) {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const name = user?.fullName || user?.username || 'Người dùng';
  const detail = user?.buildingName || user?.username;
  return (
    <header className="topbar">
      <Button className="toggle" label="Mở menu" icon="menu" variant="ghost" onClick={open} />
      <span className="muted">{page.group}</span>
      <span className="crumb-arrow">
        <Icon name="right" size={14} />
      </span>
      <strong className="crumb">{page.title}</strong>
      <Dropdown
        trigger={
          <>
            <span className="account-label">Tài khoản </span>
            <Avatar name={name} decorative={false} />
            <span className="identity">
              <strong>{name}</strong>
              <small>{detail}</small>
            </span>
            <Icon name="down" />
          </>
        }
      >
        <Button variant="ghost" icon="user" onClick={() => navigate('/profile')}>
          Thông tin cá nhân
        </Button>
        <Button variant="ghost" icon="lock" onClick={() => navigate('/change-password')}>
          Đổi mật khẩu
        </Button>
        <Button
          variant="ghost"
          icon="delete"
          className="error-text"
          onClick={() => navigate('/change-password#delete-account')}
        >
          Xóa tài khoản
        </Button>
        <hr />
        <Button
          variant="ghost"
          icon="logout"
          onClick={async () => {
            await logout();
            navigate('/login');
          }}
        >
          Đăng xuất
        </Button>
      </Dropdown>
    </header>
  );
}
