import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { useSave } from '../../hooks/useSave';
import authService from '../../services/authService';
import { Form, Button, PageHeader, Field } from '../../components/ui/Controls';
import { ConfirmDialog } from '../../components/ui/Dialog';
import { Alert } from '../../components/ui/Feedback';
import { PasswordPair } from './AuthPage';
function Current() {
  return (
    <Field
      label="Mật khẩu hiện tại"
      required
      type="password"
      name="currentPassword"
      autoComplete="current-password"
    />
  );
}
export default function ChangePassword() {
  const { user, clearAuth } = useAuth();
  const navigate = useNavigate();
  const [confirm, setConfirm] = useState(null);
  const { save, saving, error, setError } = useSave((_, res) => {
    clearAuth();
    navigate('/login', { replace: true, state: { message: res.data.message } });
  });
  return (
    <div className="page account">
      <PageHeader title="Đổi mật khẩu" subtitle="Sau khi đổi mật khẩu, bạn cần đăng nhập lại." />
      <Form
        className="card stack"
        onSubmit={(e) => {
          const payload = Object.fromEntries(new FormData(e.currentTarget));
          save(() => authService.changePassword(payload));
        }}
      >
        <Current />
        <PasswordPair />
        <Alert>{!confirm && error}</Alert>
        <div>
          <Button type="submit" variant="primary" busy={saving}>
            Xác nhận đổi mật khẩu
          </Button>
        </div>
      </Form>
      <section id="delete-account" tabIndex={-1} className="card stack">
        <h2 className="error-text">Xóa tài khoản</h2>
        <p>
          Tài khoản sẽ bị vô hiệu hóa. Hồ sơ chung cư và dữ liệu nghiệp vụ, bao gồm lịch sử giao dịch, vẫn
          được lưu giữ.
        </p>
        <Form
          className="stack"
          onSubmit={(e) => {
            setError('');
            setConfirm(Object.fromEntries(new FormData(e.currentTarget)));
          }}
        >
          <Current />
          <Field
            label={'Nhập tên đăng nhập để xác nhận: ' + user?.username}
            name="confirmUsername"
            autoComplete="username"
            required
          />
          <div>
            <Button type="submit" icon="delete" variant="danger" disabled={saving}>
              Xóa tài khoản
            </Button>
          </div>
        </Form>
      </section>
      {confirm && (
        <ConfirmDialog
          title="Xóa tài khoản?"
          action="Xóa tài khoản"
          error={error}
          saving={saving}
          onClose={() => {
            setError('');
            setConfirm(null);
          }}
          onConfirm={() => save(() => authService.deleteAccount(confirm))}
        >
          Bạn sẽ không thể đăng nhập lại bằng tài khoản {user?.username}.
        </ConfirmDialog>
      )}
    </div>
  );
}
