import { useEffect, useState } from 'react';
import authService from '../../services/authService';
import { useAuth } from '../../hooks/useAuth';

export default function Profile() {
  const { updateUserInfo } = useAuth();
  const [profile, setProfile] = useState({
    username: '',
    role: '',
    fullName: '',
    email: '',
    phone: '',
  });
  const [message, setMessage] = useState({ type: '', text: '' });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    authService.getProfile()
      .then((res) => setProfile(res.data.data))
      .catch(() => setMessage({ type: 'error', text: 'Không thể tải thông tin cá nhân.' }));
  }, []);

  const handleChange = (e) => {
    setProfile({ ...profile, [e.target.name]: e.target.value });
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setMessage({ type: '', text: '' });
    setLoading(true);
    try {
      const res = await authService.updateProfile({
        fullName: profile.fullName,
        email: profile.email,
        phone: profile.phone,
      });
      updateUserInfo(res.data.data);
      setMessage({ type: 'success', text: res.data.message });
    } catch (err) {
      setMessage({ type: 'error', text: err.response?.data?.message || 'Cập nhật thất bại.' });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="card">
      <h2>Thông tin cá nhân</h2>
      {message.text && (
        <div className={`alert ${message.type === 'success' ? 'alert-success' : 'alert-error'}`}>
          {message.text}
        </div>
      )}

      <form onSubmit={handleSubmit}>
        <div className="form-group">
          <label>Tên đăng nhập</label>
          <input value={profile.username} disabled />
        </div>
        <div className="form-group">
          <label>Vai trò</label>
          <input value={profile.role} disabled />
        </div>
        <div className="form-group">
          <label>Họ và tên *</label>
          <input name="fullName" value={profile.fullName} onChange={handleChange} />
        </div>
        <div className="form-group">
          <label>Email *</label>
          <input type="email" name="email" value={profile.email} onChange={handleChange} />
        </div>
        <div className="form-group">
          <label>Số điện thoại</label>
          <input name="phone" value={profile.phone} onChange={handleChange} placeholder="0912345678" />
        </div>
        <button type="submit" className="btn btn-primary" disabled={loading}>
          {loading ? 'Đang lưu...' : 'Lưu thay đổi'}
        </button>
      </form>
    </div>
  );
}