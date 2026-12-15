import { useState } from 'react';
import reportService from '../../services/reportService';
import { useResource } from '../../hooks/useResource';
import { Button, PageHeader, Field, Options, Form, Badge } from '../../components/ui/Controls';
import { LoadState, Empty } from '../../components/ui/Feedback';
import DataTable from '../../components/ui/DataTable';
import { money, number, date, period } from '../../utils/display';
const STATUS_OPTIONS = {
  ALL: [{ value: 'ALL', label: 'Tất cả trạng thái' }],
  APARTMENT: [
    { value: 'ALL', label: 'Tất cả trạng thái' },
    { value: 'OCCUPIED', label: 'Đang ở' },
    { value: 'VACANT', label: 'Còn trống' },
    { value: 'MAINTENANCE', label: 'Đang bảo trì' },
  ],
  HOUSEHOLD: [
    { value: 'ALL', label: 'Tất cả trạng thái' },
    { value: 'ACTIVE', label: 'Đang sinh sống' },
    { value: 'MOVED_OUT', label: 'Đã chuyển đi' },
  ],
  RESIDENT: [
    { value: 'ALL', label: 'Tất cả tình trạng cư trú' },
    { value: 'THUONG_TRU', label: 'Thường trú' },
    { value: 'TAM_TRU', label: 'Tạm trú' },
    { value: 'TAM_VANG', label: 'Tạm vắng' },
  ],
  FEE: [
    { value: 'ALL', label: 'Tất cả trạng thái nộp' },
    { value: 'PAID', label: 'Đã nộp đủ' },
    { value: 'PARTIAL', label: 'Nộp một phần' },
    { value: 'UNPAID', label: 'Chưa nộp' },
  ],
};

const types = {
  ALL: 'Tất cả đối tượng',
  APARTMENT: 'Căn hộ',
  HOUSEHOLD: 'Hộ gia đình',
  RESIDENT: 'Cư dân',
  FEE: 'Khoản thu / Công nợ',
};
const apartment = ['Căn hộ', 'apartmentCode', 'apartmentCode'];
const owner = ['Chủ hộ', 'ownerName', 'ownerName'];
const household = ['Mã hộ', 'householdCode', 'householdCode'];
const status = ['Trạng thái', (r) => <Badge status={r.status} />];
const groups = {
  apartments: [
    'Căn hộ',
    [
      apartment,
      ['Tầng', 'floor', (r) => +r.floor],
      ['Diện tích', (r) => number(r.area) + ' m²'],
      ['Loại phòng', 'roomType'],
      household,
      owner,
      ['SĐT liên hệ', 'ownerPhone'],
      status,
    ],
  ],
  households: [
    'Hộ gia đình',
    [
      household,
      apartment,
      owner,
      ['Điện thoại', 'phone'],
      ['Ngày vào ở', (r) => date(r.moveInDate)],
      ['Nhân khẩu', 'memberCount'],
      ['Phương tiện', 'vehicleCount'],
      status,
    ],
  ],
  residents: [
    'Cư dân',
    [
      ['Họ và tên', 'fullName', 'fullName'],
      apartment,
      household,
      ['Quan hệ', 'relationToOwner'],
      ['Ngày sinh', (r) => date(r.dateOfBirth)],
      ['CCCD', 'cccd'],
      ['Điện thoại', 'phone'],
      ['Cư trú', (r) => <Badge status={r.residenceStatus} />],
    ],
  ],
  feeRecords: [
    'Khoản thu và công nợ',
    [
      apartment,
      owner,
      ['Đợt thu', 'campaignName'],
      ['Kỳ', period],
      ['Phải thu', (r) => money(r.amountDue), null, 'amount'],
      ['Đã nộp', (r) => money(r.amountPaid), null, 'amount'],
      ['Còn thiếu', (r) => money(r.amountRemaining), (r) => +r.amountRemaining, 'amount'],
      status,
    ],
  ],
};
const initial = { type: 'ALL', keyword: '', status: 'ALL' };
export default function SearchPage() {
  const [filters, setFilters] = useState(initial);
  const state = useResource(async (query) => (await reportService.search(query)).data.data || {}, initial);
  const apply = (query) => {
    setFilters(query);
    state.load(query);
  };
  const reset = () => apply(initial);
  const results = Object.entries(groups).filter(([key]) => state.data?.[key]?.length);
  return (
    <div className="page">
      <PageHeader title="Tra cứu thông tin" subtitle="Tìm căn hộ, hộ gia đình, cư dân hoặc khoản thu." />
      <Form className="card filters" onSubmit={() => apply(filters)}>
        <Field
          label="Đối tượng tra cứu"
          value={filters.type}
          onChange={(e) => apply({ ...filters, type: e.target.value, status: 'ALL' })}
        >
          <Options items={types} />
        </Field>
        <Field
          label="Từ khóa"
          icon="search"
          type="search"
          placeholder="Căn hộ, tên, CCCD, điện thoại…"
          value={filters.keyword}
          onChange={(e) => setFilters({ ...filters, keyword: e.target.value })}
        />
        <Field
          label="Trạng thái"
          value={filters.status}
          onChange={(e) => setFilters({ ...filters, status: e.target.value })}
        >
          {STATUS_OPTIONS[filters.type].map((opt) => (
            <option key={opt.value} value={opt.value}>
              {opt.label}
            </option>
          ))}
        </Field>
        <div className="actions">
          <Button variant="primary" type="submit" busy={state.loading}>
            Tìm kiếm
          </Button>
          <Button onClick={reset}>Đặt lại</Button>
        </div>
      </Form>
      <LoadState state={state} />
      {!state.loading &&
        !state.error &&
        (results.length ? (
          <>
            <p role="status">
              {number(results.reduce((sum, [key]) => sum + state.data[key].length, 0))} kết quả ·{' '}
              {types[state.appliedFilters.type]}{' '}
              {state.appliedFilters.keyword && '· “' + state.appliedFilters.keyword + '”'}
            </p>
            {results.map(([key, [title, columns]]) => (
              <DataTable key={key} title={title} rows={state.data[key]} columns={columns} />
            ))}
          </>
        ) : (
          <div className="card">
            <Empty reset={reset} />
          </div>
        ))}
    </div>
  );
}
