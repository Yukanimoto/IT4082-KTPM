import { AuthPage } from './AuthPage';
import { Alert } from '../../components/ui/Feedback';
import { Form, Field, Button } from '../../components/ui/Controls';
import { userMessage } from '../../utils/display';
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
      navigate('/dashboard');
    } catch (err) {
      setError(userMessage(err, 'Tên đăng nhập hoặc mật khẩu không chính xác.'));
    } finally {
      setLoading(false);
    }
  };
  return (
    <AuthPage title="Đăng nhập" description="Sử dụng tài khoản quản lý chung cư của bạn.">
      <Alert tone="success">{location.state?.message}</Alert>
      <Alert>{error}</Alert>
      <Form className="stack" onSubmit={handleSubmit}>
        <Field
          icon="user"
          name="username"
          label="Tên đăng nhập"
          autoComplete="username"
          required
          value={form.username}
          onChange={handleChange}
        />
        <Field
          icon="lock"
          name="password"
          type="password"
          label="Mật khẩu"
          autoComplete="current-password"
          required
          value={form.password}
          onChange={handleChange}
        />
        <Button variant="primary" busy={loading} type="submit">
          {loading ? 'Đang đăng nhập…' : 'Đăng nhập'}
        </Button>
      </Form>
      <p>
        Chưa có tài khoản? <Link to="/register">Đăng ký tài khoản quản lý</Link>
      </p>
    </AuthPage>
  );
}
