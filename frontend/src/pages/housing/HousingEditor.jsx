import { useState } from 'react';
import { Field, Options } from '../../components/ui/Controls';
import { Drawer } from '../../components/ui/Dialog';
import { normalizeHousingDates } from '../../services/housingDates';
import api from '../../services/api';
import { optionsFor } from '../../utils/display';

const relations = [
  'Chủ hộ',
  'Vợ',
  'Chồng',
  'Con',
  'Bố',
  'Mẹ',
  'Anh trai',
  'Em trai',
  'Chị gái',
  'Em gái',
  'Khác',
];
export function HousingEditor({ item, resource, name, data, save, ...props }) {
  const [form, setForm] = useState(() => normalizeHousingDates(resource, item));
  const bind = (name) => ({
    value: form[name] ?? '',
    name,
    onChange: (e) => setForm({ ...form, [name]: e.target.value }),
  });
  function submit() {
    const url = '/housing/' + resource;
    const payload = normalizeHousingDates(resource, form);
    save(
      () => (item.id ? api.put(url + '/' + item.id, payload) : api.post(url, payload)),
      item.id ? 'Đã cập nhật dữ liệu.' : 'Đã thêm ' + name + '.',
    );
  }
  return (
    <Drawer {...props} title={(item.id ? 'Sửa ' : 'Thêm ') + name} onSubmit={submit}>
      <div className="form-grid">
        {resource === 'apartments' ? (
          <>
            <Field label="Mã căn hộ" required {...bind('apartment_code')} />
            <Field label="Tầng" type="number" min="1" required {...bind('floor')} />
            <Field label="Diện tích (m²)" type="number" min="0.01" step="0.01" required {...bind('area')} />
            <Field label="Loại căn hộ" required {...bind('room_type')} />
            <Field label="Trạng thái" required {...bind('status')}>
              <Options items={optionsFor(['VACANT', 'OCCUPIED', 'MAINTENANCE'])} />
            </Field>
          </>
        ) : resource === 'households' ? (
          <>
            <Field label="Mã hộ gia đình" required {...bind('household_code')} />
            <Field label="Căn hộ" required {...bind('apartment_id')}>
              <option value="">Chọn căn hộ</option>
              {data.apartments.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.apartment_code}
                </option>
              ))}
            </Field>
            <Field label="Tên chủ hộ" required {...bind('owner_name')} />
            <Field label="Số điện thoại" inputMode="numeric" {...bind('phone')} />
            <Field label="Ngày vào ở" type="date" required {...bind('move_in_date')} />
            <Field label="Trạng thái" required {...bind('status')}>
              <Options items={optionsFor(['ACTIVE', 'MOVED_OUT'])} />
            </Field>
          </>
        ) : (
          <>
            <Field label="Họ và tên" required {...bind('full_name')} />
            <Field label="Thuộc hộ" required disabled={!!item.id} {...bind('household_id')}>
              <option value="">Chọn hộ gia đình</option>
              {data.households
                .filter((h) => h.status === 'ACTIVE' || (item.id && h.id === item.household_id))
                .map((h) => (
                  <option key={h.id} value={h.id}>
                    {h.apartmentCode} · {h.household_code}
                  </option>
                ))}
            </Field>
            <Field label="Ngày sinh" required type="date" {...bind('date_of_birth')} />
            <Field label="Giới tính" required {...bind('gender')}>
              <Options items={{ MALE: 'Nam', FEMALE: 'Nữ', OTHER: 'Khác' }} />
            </Field>
            <Field
              label="CCCD (12 chữ số)"
              required
              inputMode="numeric"
              maxLength={12}
              pattern="[0-9]{12}"
              invalid="CCCD phải có đúng 12 chữ số."
              {...bind('cccd')}
            />
            <Field
              label="Số điện thoại"
              inputMode="numeric"
              maxLength={11}
              pattern="[0-9]{10,11}"
              invalid="Số điện thoại phải có 10 hoặc 11 chữ số."
              {...bind('phone')}
            />
            <Field label="Quan hệ với chủ hộ" required {...bind('relation_to_owner')}>
              {relations.map((r) => (
                <option key={r}>{r}</option>
              ))}
            </Field>
            <Field label="Trạng thái cư trú" required {...bind('residence_status')}>
              <Options items={optionsFor(['THUONG_TRU', 'TAM_TRU', 'TAM_VANG'])} />
            </Field>
          </>
        )}
      </div>
    </Drawer>
  );
}
export function OwnerForm({ household, save, ...props }) {
  const [id, setId] = useState('');
  const choices = household.members.filter((m) => m.relation_to_owner !== 'Chủ hộ');
  return (
    <Drawer
      {...props}
      title="Thay đổi chủ hộ"
      disabled={!id}
      action="Xác nhận đổi chủ hộ"
      onSubmit={() => {
        if (id)
          save(() => api.put(`/housing/households/${household.id}/owner/${id}`), 'Đã thay đổi chủ hộ.');
      }}
    >
      <p>
        Hộ {household.household_code} · Căn hộ {household.apartmentCode}
      </p>
      <p>
        Chủ hộ hiện tại: <strong>{household.owner_name}</strong>
      </p>
      <Field
        label="Chủ hộ mới"
        id="new-owner"
        required
        disabled={!choices.length}
        value={id}
        onChange={(e) => setId(e.target.value)}
      >
        <option value="">Chọn thành viên trong gia đình</option>
        {choices.map((m) => (
          <option key={m.id} value={m.id}>
            {m.full_name} · {m.relation_to_owner} · CCCD: {m.cccd || 'Chưa có'}
          </option>
        ))}
      </Field>
      <p>
        {choices.length
          ? 'Chủ hộ cũ vẫn thuộc gia đình với quan hệ “Khác”. Bạn có thể cập nhật quan hệ tại trang Cư dân.'
          : 'Chưa có thành viên khác. Hãy bổ sung cư dân thuộc hộ này trước.'}
      </p>
    </Drawer>
  );
}
