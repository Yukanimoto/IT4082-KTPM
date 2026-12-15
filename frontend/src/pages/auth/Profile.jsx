import { useAuth } from '../../hooks/useAuth';
import authService from '../../services/authService';
import { useResource } from '../../hooks/useResource';
import { useSave } from '../../hooks/useSave';
import { Form, Button, PageHeader, Avatar } from '../../components/ui/Controls';
import { Alert, LoadState } from '../../components/ui/Feedback';
import { Contact } from './AuthPage';
export default function Profile() {
  const { updateUserInfo } = useAuth();
  const state = useResource(async () => (await authService.getProfile()).data.data);
  const profile = state.data;
  const { error, saving, save } = useSave((_, res) => updateUserInfo(res.data.data));
  return (
    <div className="page account">
      <PageHeader title="Thông tin cá nhân" />
      <LoadState state={state} />
      {profile && (
        <Form
          className="card stack"
          onSubmit={(e) => {
            const payload = Object.fromEntries(new FormData(e.currentTarget));
            if (profile.phone == null && !payload.phone) payload.phone = profile.phone;
            save(() => authService.updateProfile(payload), 'Đã cập nhật thông tin cá nhân.');
          }}
        >
          <div className="row">
            <Avatar name={profile.fullName} />
            <div>
              <h2>{profile.username}</h2>
              <p>
                {{
                  ADMIN: 'Quản trị viên',
                  BUILDING_MANAGER: 'Quản lý chung cư',
                  SUPER_ADMIN: 'Quản trị hệ thống',
                }[profile.role] || profile.role}
              </p>
            </div>
          </div>
          <Contact profile={profile} />
          <Alert>{error}</Alert>
          <div>
            <Button type="submit" variant="primary" busy={saving}>
              Lưu thay đổi
            </Button>
          </div>
        </Form>
      )}
    </div>
  );
}
