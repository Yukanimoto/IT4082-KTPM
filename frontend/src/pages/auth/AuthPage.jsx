import { Brand } from '../../components/layout/Sidebar';
import { Field } from '../../components/ui/Controls';
import './auth.css';
export function AuthPage({ title, description, children, wide }) {
  return (
    <main className="auth">
      <title>{title + ' · BlueMoon Management'}</title>
      <div className="cover">
        <Brand />
        <div>
          <p>QUẢN LÝ CHUNG CƯ</p>
          <strong>
            Cư dân và tài chính
            <br />
            trong một không gian.
          </strong>
        </div>
        <svg aria-hidden="true" viewBox="0 0 540 300" fill="none" stroke="currentColor">
          <defs>
            <pattern id="windows" width="18" height="22" patternUnits="userSpaceOnUse">
              <path d="M4 4h7v9H4z" fill="currentColor" opacity=".3" />
            </pattern>
          </defs>
          <circle cx="395" cy="106" r="76" fill="#a6caff" opacity=".85" />
          {[
            [0, 210, 78],
            [70, 139, 100],
            [148, 174, 72],
            [215, 68, 108],
            [316, 112, 70],
            [375, 190, 140],
            [492, 152, 54],
          ].map(([x, y, w]) => (
            <g key={x}>
              <rect x={x} y={y} width={w} height={300 - y} fill="#173a69" />
              <rect x={x + 8} y={y + 8} width={w - 16} height={292 - y} fill="url(#windows)" />
            </g>
          ))}
        </svg>
      </div>
      <section className={'stack auth-panel ' + (wide ? 'register' : '')}>
        <Brand />
        <div>
          <h1>{title}</h1>
          <p>{description}</p>
        </div>
        {children}
      </section>
    </main>
  );
}
export function PasswordPair({ register }) {
  return (
    <>
      <Field
        label={register ? 'Mật khẩu' : 'Mật khẩu mới'}
        name={register ? 'password' : 'newPassword'}
        type="password"
        required
        autoComplete="new-password"
        hint="Tối thiểu 8 ký tự, gồm chữ hoa, chữ thường và số."
      />
      <Field
        label="Xác nhận mật khẩu"
        name={register ? 'confirmPassword' : 'confirmNewPassword'}
        type="password"
        required
        autoComplete="new-password"
      />
    </>
  );
}
export function Contact({ profile }) {
  return (
    <>
      <Field
        required
        name="fullName"
        label="Họ và tên"
        autoComplete="name"
        defaultValue={profile?.fullName}
      />
      {!profile && <Field required name="username" label="Tên đăng nhập" autoComplete="username" />}
      <Field
        required
        type="email"
        name="email"
        label="Email"
        autoComplete="email"
        defaultValue={profile?.email}
      />
      <Field
        type="tel"
        name="phone"
        label="Số điện thoại"
        autoComplete="tel"
        defaultValue={profile?.phone}
      />
    </>
  );
}
