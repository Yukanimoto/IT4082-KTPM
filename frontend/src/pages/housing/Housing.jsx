import { useState } from 'react';
import api from '../../services/api';
import { exportExcel } from '../../services/exportExcel';
import { groupHouseholdMembers } from '../../services/householdMembers';
import { useResource } from '../../hooks/useResource';
import { useSave } from '../../hooks/useSave';
import { Button, Badge, Details, PageHeader } from '../../components/ui/Controls';
import { ConfirmDialog, Modal } from '../../components/ui/Dialog';
import DataTable from '../../components/ui/DataTable';
import { LoadState } from '../../components/ui/Feedback';
import ListFilter from '../../components/ui/ListFilter';
import { date, number, fold } from '../../utils/display';
import { OwnerForm, HousingEditor } from './HousingEditor';
import './Housing.css';
const residenceLabels = { THUONG_TRU: 'Thường trú', TAM_TRU: 'Tạm trú', TAM_VANG: 'Tạm vắng' };
const genderLabels = { MALE: 'Nam', FEMALE: 'Nữ', OTHER: 'Khác' };
const apartmentStatusLabels = { VACANT: 'Còn trống', OCCUPIED: 'Đang sử dụng', MAINTENANCE: 'Bảo trì' };
const householdStatusLabels = { ACTIVE: 'Đang cư trú', MOVED_OUT: 'Đã chuyển đi' };

const emptyResident = {
  household_id: '',
  full_name: '',
  date_of_birth: '',
  gender: 'MALE',
  cccd: '',
  phone: '',
  relation_to_owner: 'Khác',
  residence_status: 'THUONG_TRU',
};
const apartmentEmpty = { apartment_code: '', floor: '', area: '', room_type: '', status: 'VACANT' };
const householdEmpty = {
  household_code: '',
  apartment_id: '',
  owner_name: '',
  phone: '',
  move_in_date: '',
  status: 'ACTIVE',
};
const label = (value, labels) => labels[value] || value || '-';

const config = {
  apartments: ['căn hộ', apartmentEmpty, apartmentStatusLabels],
  households: ['hộ gia đình', householdEmpty, householdStatusLabels],
  residents: ['cư dân', emptyResident, residenceLabels],
  members: ['chủ hộ và thành viên', null, householdStatusLabels],
};
async function load(resource) {
  const names =
    resource === 'apartments'
      ? ['apartments']
      : resource === 'households'
        ? ['apartments', 'households']
        : ['apartments', 'households', 'residents'];
  const responses = await Promise.all(names.map((name) => api.get('/housing/' + name)));
  const [apartments, raw = [], people = []] = responses.map((res) => res.data.data || []);
  const units = new Map(apartments.map((a) => [a.id, a]));
  const households = raw.map((h) => ({
    ...h,
    apartmentCode: units.get(h.apartment_id)?.apartment_code || '-',
  }));
  const families = new Map(households.map((h) => [h.id, h]));
  const residents = people.map((r) => {
    const household = families.get(r.household_id);
    return { ...r, household, apartment: units.get(household?.apartment_id) };
  });
  return {
    apartments,
    households,
    residents,
    members: resource === 'members' ? groupHouseholdMembers(households, residents) : [],
  };
}
function Members({ members }) {
  return (
    <div className="family">
      {members.length ? (
        members.map((m) => (
          <div className="between" key={m.id}>
            <span>
              {m.full_name} · {m.relation_to_owner}
            </span>
            <span>
              {date(m.date_of_birth)} · {m.phone || '—'}
            </span>
            <Badge status={m.residence_status} />
          </div>
        ))
      ) : (
        <p>Hộ này chưa có thông tin thành viên.</p>
      )}
    </div>
  );
}
export default function Housing({ resource }) {
  const [name, empty, options] = config[resource];
  const state = useResource(load, resource);
  const [panel, show] = useState(null);
  const [expanded, expand] = useState(null);
  const [filter, setFilter] = useState({ keyword: '', status: '' });
  const { keyword, status } = filter;
  const reset = () => setFilter({ keyword: '', status: '' });
  const close = () => show(null);
  const { save, saving, error, setError } = useSave((notice) => {
    close();
    state.refresh(notice);
  });
  const open = (type, item) => {
    setError('');
    show({ type, item });
  };
  const item = panel?.item;
  const blocked = state.loading || !!state.error;
  const data = state.data || { apartments: [], households: [], residents: [], members: [] };
  const { households, residents } = data;
  const exportHousing = () => {
    const definitions = {
      apartments: {
        name: 'can-ho',
        columns: [
          ['apartment_code', 'Mã căn hộ'],
          ['floor', 'Tầng'],
          ['area', 'Diện tích'],
          ['room_type', 'Loại'],
          ['status', 'Trạng thái'],
        ],
        rows: data.apartments.map((item) => ({
          ...item,
          status: label(item.status, apartmentStatusLabels),
        })),
      },
      households: {
        name: 'ho-gia-dinh',
        columns: [
          ['household_code', 'Mã hộ'],
          ['apartmentCode', 'Căn hộ'],
          ['owner_name', 'Chủ hộ'],
          ['phone', 'Điện thoại'],
          ['move_in_date', 'Ngày vào'],
          ['status', 'Trạng thái'],
        ],
        rows: households.map((item) => ({ ...item, status: label(item.status, householdStatusLabels) })),
      },
      residents: {
        name: 'cu-dan',
        columns: [
          ['full_name', 'Họ và tên'],
          ['cccd', 'CCCD'],
          ['phone', 'Số điện thoại'],
          ['relation_to_owner', 'Quan hệ'],
          ['apartmentCode', 'Căn hộ'],
          ['residence_status', 'Trạng thái'],
        ],
        rows: residents.map((item) => ({ ...item, apartmentCode: item.apartment?.apartment_code })),
      },
      members: {
        name: 'chu-ho-va-thanh-vien',
        columns: [
          ['owner_name', 'Chủ hộ'],
          ['full_name', 'Thành viên'],
          ['relation_to_owner', 'Quan hệ'],
          ['household_code', 'Mã hộ'],
          ['apartmentCode', 'Căn hộ'],
          ['householdStatus', 'Trạng thái hộ'],
        ],
        rows: residents.map((item) => ({
          owner_name: item.household?.owner_name || '-',
          full_name: item.full_name,
          relation_to_owner: item.relation_to_owner,
          household_code: item.household?.household_code || '-',
          apartmentCode: item.apartment?.apartment_code || '-',
          householdStatus: label(item.household?.status, householdStatusLabels),
        })),
      },
    };
    const definition = definitions[resource];
    exportExcel(
      `${definition.name}-${new Date().toISOString().slice(0, 10)}`,
      definition.columns,
      definition.rows,
    );
  };

  const filtered = data[resource].filter(
    (r) =>
      (!status || status === (r.residence_status ?? r.status)) &&
      (!keyword ||
        [
          r.full_name,
          r.cccd,
          r.owner_name,
          r.household_code,
          r.phone,
          r.apartmentCode,
          r.apartment_code,
          r.room_type,
          r.household?.household_code,
          r.apartment?.apartment_code,
          ...(r.members?.map((m) => m.full_name) || []),
        ].some((x) => fold(x).includes(fold(keyword)))),
  );
  const actions = [
    'Thao tác',
    (r) => (
      <div className="actions">
        {resource === 'residents' && (
          <Button
            label={'Chi tiết ' + r.full_name}
            variant="ghost"
            icon="eye"
            onClick={() => open('detail', r)}
          />
        )}
        <Button
          variant="ghost"
          icon="edit"
          label={'Sửa ' + (r.full_name || r.household_code || r.apartment_code)}
          disabled={blocked}
          onClick={() => open('edit', r)}
        />
        <Button
          variant="ghost"
          className="error-text"
          icon="delete"
          label={'Xóa ' + (r.full_name || r.household_code || r.apartment_code)}
          disabled={blocked}
          onClick={() => open('remove', r)}
        />
      </div>
    ),
    null,
    'tight',
  ];
  const badge = ['Trạng thái', (r) => <Badge status={r.residence_status ?? r.status} />];
  const columns = {
    apartments: [
      ['Mã căn hộ', 'apartment_code', 'apartment_code'],
      ['Tầng', 'floor', (r) => +r.floor],
      ['Diện tích', (r) => number(r.area) + ' m²', (r) => +r.area],
      ['Loại căn hộ', 'room_type'],
      badge,
      actions,
    ],
    households: [
      ['Mã hộ', 'household_code', 'household_code'],
      ['Căn hộ', 'apartmentCode', 'apartmentCode'],
      ['Chủ hộ', 'owner_name', 'owner_name'],
      ['Điện thoại', 'phone'],
      ['Ngày vào ở', (r) => date(r.move_in_date), 'move_in_date'],
      badge,
      actions,
    ],
    residents: [
      ['STT', (_, i) => i + 1, null, 'tight'],
      ['Họ và tên', 'full_name', 'full_name'],
      ['CCCD', 'cccd'],
      ['Điện thoại', 'phone'],
      ['Quan hệ', 'relation_to_owner'],
      ['Căn hộ', (r) => r.apartment?.apartment_code],
      badge,
      actions,
    ],
    members: [
      [
        'Chủ hộ',
        (r) => (
          <Button
            variant="ghost"
            icon={expanded === r.id ? 'down' : 'right'}
            aria-expanded={expanded === r.id}
            onClick={() => expand(expanded === r.id ? null : r.id)}
          >
            {r.owner_name}
          </Button>
        ),
        'owner_name',
      ],
      ['Mã hộ', 'household_code', 'household_code'],
      ['Căn hộ', 'apartmentCode'],
      ['Thành viên', (r) => r.members.length],
      badge,
      [
        'Thao tác',
        (r) => (
          <Button
            className="compact"
            disabled={blocked || r.status !== 'ACTIVE'}
            onClick={() => open('owner', r)}
          >
            Đổi chủ hộ
          </Button>
        ),
        null,
        'tight',
      ],
    ],
  };
  const common = { saving, error, onClose: close, save };
  return (
    <div className="page">
      <PageHeader
        title={'Quản lý ' + name}
        subtitle={
          empty
            ? 'Excel bao gồm toàn bộ danh sách, không giới hạn theo bộ lọc.'
            : 'Chọn tên chủ hộ để xem thành viên. Excel bao gồm toàn bộ danh sách.'
        }
      >
        <Button icon="download" onClick={exportHousing} disabled={blocked}>
          Xuất Excel
        </Button>
        {empty && (
          <Button icon="plus" variant="primary" disabled={blocked} onClick={() => open('edit', empty)}>
            Thêm {name}
          </Button>
        )}
      </PageHeader>
      <ListFilter
        {...{ filter, setFilter, options, reset }}
        placeholder={resource === 'apartments' ? 'Mã hoặc loại căn hộ' : 'Tên, mã hộ, căn hộ…'}
      />
      <LoadState state={state} />
      {state.data && (
        <DataTable
          key={JSON.stringify(filter)}
          title={'Danh sách ' + name}
          rows={filtered}
          columns={columns[resource]}
          reset={keyword || status ? reset : null}
          detail={
            resource === 'members' ? (r) => expanded === r.id && <Members members={r.members} /> : null
          }
        />
      )}
      {panel?.type === 'edit' && <HousingEditor {...common} {...{ resource, item, data, name }} />}
      {panel?.type === 'owner' && <OwnerForm {...common} household={item} />}
      {panel?.type === 'remove' && (
        <ConfirmDialog
          title={'Xóa ' + name + '?'}
          action="Xóa dữ liệu"
          onClose={close}
          saving={saving}
          error={error}
          onConfirm={() =>
            save(() => api.delete('/housing/' + resource + '/' + item.id), 'Đã xóa ' + name + '.')
          }
        >
          Xác nhận xóa <strong>{item.full_name || item.household_code || item.apartment_code}</strong>? Dữ
          liệu có lịch sử liên quan có thể không xóa được.
        </ConfirmDialog>
      )}
      {panel?.type === 'detail' && (
        <Modal title="Chi tiết cư dân" onClose={close}>
          <Details
            items={{
              'Họ và tên': item.full_name,
              CCCD: item.cccd,
              'Ngày sinh': date(item.date_of_birth),
              'Giới tính': label(item.gender, genderLabels),
              'Điện thoại': item.phone,
              'Quan hệ': item.relation_to_owner,
              'Trạng thái': <Badge status={item.residence_status} />,
            }}
          />
        </Modal>
      )}
    </div>
  );
}
