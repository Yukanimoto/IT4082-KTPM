import useAuth from '../../hooks/useAuth';
export default function Header(){const {user,logout}=useAuth();return <header className="topbar"><span>{user.fullName} · {user.role==='ADMIN'?'Quản trị viên':'Nhân viên'}</span><button className="btn btn-outline-secondary btn-sm" onClick={logout}>Đăng xuất</button></header>;}
