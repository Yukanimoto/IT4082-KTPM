import { useState } from 'react';
import authService from '../../services/authService';

export default function ChangePassword() {
  const [form, setForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmNewPassword: '',
  });
  const [message, setMessage] = useState({ type: '', text: '' });
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMessage({ type: '', text: '' });
    setLoading(true);
    try {
      const res = await authService.changePassword(form);
      localStorage.removeItem('token');
      localStorage.removeItem('user');
      window.location.assign('/login');
      setMessage({ type: 'success', text: res.data.message });
      setForm({ currentPassword: '', newPassword: '', confirmNewPassword: '' });
    } catch (err) {
      setMessage({ type: 'error', text: err.response?.data?.message || 'Đổi mật khẩu thất bại.' });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="card">
      <h2>Đổi mật khẩu</h2>
      {message.text && (
        <div className={`alert ${message.type === 'success' ? 'alert-success' : 'alert-error'}`}>
          {message.text}
        </div>
      )}

      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label>Mật khẩu hiện tại *</label>
          <input type="password" name="currentPassword" value={form.currentPassword} onChange={handleChange} />
        </div>
        <div className="form-group">
          <label>Mật khẩu mới *</label>
          <input type="password" name="newPassword" value={form.newPassword} onChange={handleChange} placeholder="Tối thiểu 8 ký tự (Hoa, thường, số)" />
        </div>
        <div className="form-group">
          <label>Xác nhận mật khẩu mới *</label>
          <input type="password" name="confirmNewPassword" value={form.confirmNewPassword} onChange={handleChange} />
        </div>
        <button type="submit" className="btn btn-primary" disabled={loading}>
          {loading ? 'Đang cập nhật...' : 'Xác nhận đổi mật khẩu'}
        </button>
      </form>
    </div>
  );
}