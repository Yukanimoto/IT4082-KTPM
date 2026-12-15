import { useState } from 'react';
import { Link } from 'react-router-dom';
import authService from '../../services/authService';
import { useSave } from '../../hooks/useSave';
import { Form, Field, Button } from '../../components/ui/Controls';
import { Alert } from '../../components/ui/Feedback';
import { AuthPage, Contact, PasswordPair } from './AuthPage';
export default function Register() {
  const [done, setDone] = useState(false);
  const { save, saving, error } = useSave(() => {
    setDone(true);
    window.scrollTo(0, 0);
  });
  if (done)
    return (
      <AuthPage title="Đăng ký thành công" description="Tài khoản đã được tạo.">
        <Link to="/login">Đăng nhập</Link>
      </AuthPage>
    );
  return (
    <AuthPage wide title="Đăng ký tài khoản quản lý" description="Các trường có dấu * là bắt buộc.">
      <Form
        className="stack"
        onSubmit={(e) => {
          const form = Object.fromEntries(new FormData(e.currentTarget));
          save(() => authService.register(form));
        }}
      >
        <h2>Thông tin tài khoản</h2>
        <div className="form-grid">
          <Contact />
          <PasswordPair register />
        </div>
        <h2>Thông tin chung cư</h2>
        <div className="form-grid">
          <Field name="buildingName" required label="Tên chung cư" />
          <Field name="buildingCode" label="Mã chung cư" />
          <Field wide name="buildingAddress" required label="Địa chỉ" />
          <Field name="buildingPhone" label="Số điện thoại liên hệ" type="tel" />
          <Field name="buildingEmail" label="Email liên hệ" inputMode="email" />
        </div>
        <Alert>{error}</Alert>
        <Button busy={saving} variant="primary" type="submit">
          Gửi đăng ký
        </Button>
      </Form>
      <Link to="/login">Đã có tài khoản? Đăng nhập</Link>
    </AuthPage>
  );
}
