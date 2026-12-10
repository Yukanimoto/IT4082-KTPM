import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { Link } from 'react-router-dom';

export default function Login() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [form, setForm] = useState({ username: '', password: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await login(form);
      navigate(location.state?.from || '/dashboard', { replace: true });
    } catch (err) {
      setError(
        err.response
          ? (err.response.data?.message || 'Tên đăng nhập hoặc mật khẩu không chính xác.')
          : 'Không thể kết nối đến máy chủ. Vui lòng kiểm tra backend và cấu hình CORS.'
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-wrapper">
      <div className="auth-card">
        <h1 className="auth-title">BlueMoon Management</h1>
        <p className="auth-subtitle">Đăng nhập hệ thống quản lý chung cư</p>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Tên đăng nhập *</label>
            <input name="username" value={form.username} onChange={handleChange} placeholder="Nhập tên đăng nhập" />
          </div>
          <div className="form-group">
            <label>Mật khẩu *</label>
            <input type="password" name="password" value={form.password} onChange={handleChange} placeholder="Nhập mật khẩu" />
          </div>
          <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
            {loading ? 'Đang đăng nhập...' : 'Đăng nhập'}
          </button>
        </form>
        <p className="auth-link"><Link to="/register">Đăng ký tài khoản quản lý</Link></p>

      </div>
    </div>
  );
}