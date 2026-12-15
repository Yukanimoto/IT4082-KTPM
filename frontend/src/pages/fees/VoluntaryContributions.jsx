import { useState } from 'react';
import feeService from '../../services/feeService';
import api from '../../services/api';
import { money, dateTime, number } from '../../utils/display';
import { useResource } from '../../hooks/useResource';
import { useSave } from '../../hooks/useSave';
import { Button, PageHeader, Field } from '../../components/ui/Controls';
import { Drawer } from '../../components/ui/Dialog';
import { Alert, LoadState } from '../../components/ui/Feedback';
import DataTable from '../../components/ui/DataTable';
const totalCols = [
  ['Quỹ', 'feeName', 'feeName'],
  ['Số giao dịch', (r) => number(r.contributionCount), (r) => +r.contributionCount, 'amount'],
  ['Tổng đã đóng', (r) => money(r.totalAmount), (r) => +r.totalAmount, 'amount'],
];
const historyCols = [
  ['Thời gian', (r) => dateTime(r.createdAt), 'createdAt'],
  ['Khoản phí', 'feeName', 'feeName'],
  [
    'Mã hộ / Chủ hộ',
    (r) => (
      <>
        {r.householdCode}
        <small>{r.ownerName}</small>
      </>
    ),
  ],
  ['Người đóng', (r) => r.residentName || 'Chưa ghi nhận'],
  ['Số tiền', (r) => money(r.amount), (r) => +r.amount, 'amount'],
  ['Ghi chú', 'note'],
];
const rows = async (response) => (await response).data.data || [];
function Contribution({ onClose, onSaved }) {
  const [form, setForm] = useState({ feeTypeId: '', householdId: '', amount: '', note: '' });
  const { save, error, saving, setError } = useSave(onSaved);
  const types = useResource(async () =>
    (await rows(feeService.types())).filter((r) => r.category === 'VOLUNTARY'),
  );
  const families = useResource(() => rows(api.get('/housing/households')));
  const people = useResource((id) => (id ? rows(feeService.contributionMembers(id)) : []), '');
  const members = form.householdId && people.appliedFilters === form.householdId ? people.data : null;
  const head = members?.find((m) => m.relationToOwner === 'Chủ hộ');
  const residentId = form.residentId ?? (head ? String(head.id) : '');
  const ready =
    types.data?.some((t) => String(t.id) === form.feeTypeId) &&
    !people.loading &&
    !people.error &&
    members?.some((m) => String(m.id) === residentId);
  const bind = (name) => ({
    name,
    value: form[name],
    onChange: (e) => setForm({ ...form, [name]: e.target.value }),
  });
  function select(e) {
    const householdId = e.target.value;
    setError('');
    setForm({ ...form, householdId, residentId: undefined });
    people.load(householdId);
  }
  function submit() {
    if (ready)
      save(
        () => feeService.addVoluntaryContribution({ ...form, residentId }),
        'Đã ghi nhận khoản tự nguyện, công nợ bắt buộc không thay đổi.',
      );
  }
  return (
    <Drawer
      title="Ghi nhận đóng góp"
      action="Ghi nhận"
      onSubmit={submit}
      disabled={!ready}
      onClose={onClose}
      saving={saving}
      error={error}
    >
      <Alert retry={types.retry}>{types.error}</Alert>
      <Field label="Khoản tự nguyện" required disabled={types.loading} {...bind('feeTypeId')}>
        <option value="">{types.data?.length === 0 ? 'Chưa có quỹ tự nguyện' : 'Chọn khoản phí'}</option>
        {types.data?.map((t) => (
          <option key={t.id} value={t.id}>
            {t.fee_name}
          </option>
        ))}
      </Field>
      <Alert retry={families.retry}>{families.error}</Alert>
      <Field
        id="contribution-household"
        label="Hộ gia đình"
        required
        disabled={families.loading}
        value={form.householdId}
        onChange={select}
      >
        <option value="">Chọn hộ</option>
        {families.data?.map((h) => (
          <option key={h.id} value={h.id}>
            {h.household_code} · {h.owner_name}
          </option>
        ))}
      </Field>
      <Alert retry={people.retry}>{people.error}</Alert>
      <Field
        label="Người đóng"
        required
        id="contributor"
        disabled={!members?.length || people.loading}
        value={residentId}
        onChange={(e) => setForm({ ...form, residentId: e.target.value })}
      >
        <option value="">
          {!form.householdId
            ? 'Chọn hộ trước'
            : people.loading
              ? 'Đang tải thành viên…'
              : members?.length === 0
                ? 'Hộ chưa có cư dân'
                : 'Chọn người đóng'}
        </option>
        {members?.map((m) => (
          <option key={m.id} value={m.id}>
            {m.fullName}
            {m.relationToOwner && ' · ' + m.relationToOwner}
          </option>
        ))}
      </Field>
      {members?.length === 0 && <Alert>Hãy kiểm tra thành viên của hộ ở trang Cư dân.</Alert>}
      <Field
        label="Số tiền (đ)"
        type="number"
        min="0.01"
        max="9999999999.99"
        step="0.01"
        required
        {...bind('amount')}
      />
      <Field label="Ghi chú" maxLength={255} {...bind('note')} />
    </Drawer>
  );
}
export default function VoluntaryContributions() {
  const [open, show] = useState(false);
  const history = useResource(() => rows(feeService.voluntaryContributions()));
  const totals = useResource(() => rows(feeService.voluntaryContributionTotals()));
  function saved(message) {
    show(false);
    history.refresh(message);
    totals.refresh(message);
  }
  return (
    <div className="page">
      <PageHeader
        title="Đóng góp tự nguyện"
        subtitle="Theo dõi riêng từng quỹ, không bù trừ công nợ bắt buộc."
      >
        <Button
          icon="plus"
          variant="primary"
          disabled={[history, totals].some((s) => s.loading || !!s.successNotice)}
          onClick={() => show(true)}
        >
          Ghi nhận đóng góp
        </Button>
      </PageHeader>
      <LoadState state={totals} />
      {totals.data && (
        <DataTable
          title="Tổng đóng góp theo quỹ"
          rows={totals.data}
          rowKey="feeTypeId"
          columns={totalCols}
          empty="Chưa có quỹ tự nguyện"
        />
      )}
      <LoadState state={history} />
      {history.data && (
        <DataTable
          title="Lịch sử đóng góp"
          rows={history.data}
          columns={historyCols}
          empty="Chưa có đóng góp"
        />
      )}
      {open && <Contribution onClose={() => show(false)} onSaved={saved} />}
    </div>
  );
}
