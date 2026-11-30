import {NavLink} from 'react-router-dom';
import useAuth from '../../hooks/useAuth';
export default function Sidebar(){const {user}=useAuth();return <aside className="sidebar"><div className="brand">BlueMoon<span>QUẢN LÝ CHUNG CƯ</span></div><NavLink to="/members">Thành viên hộ gia đình</NavLink><NavLink to="/profile">Thông tin cá nhân</NavLink><NavLink to="/change-password">Đổi mật khẩu</NavLink>{user.role==='ADMIN'&&<NavLink to="/register">Đăng ký tài khoản</NavLink>}</aside>;}
