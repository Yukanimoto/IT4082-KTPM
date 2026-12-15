import { useState } from 'react';
import feeService from '../../services/feeService';
import { useResource } from '../../hooks/useResource';
import { useSave } from '../../hooks/useSave';
import { Badge, Button, PageHeader, Field } from '../../components/ui/Controls';
import { ConfirmDialog, Drawer } from '../../components/ui/Dialog';
import { LoadState } from '../../components/ui/Feedback';
import DataTable from '../../components/ui/DataTable';
import ListFilter from '../../components/ui/ListFilter';
import { optionsFor, fold, date } from '../../utils/display';
import CampaignUpdate from './CampaignUpdate';
const newCampaign = () => ({
  campaignName: '',
  feeTypeId: '',
  billingMonth: new Date().getMonth() + 1,
  billingYear: new Date().getFullYear(),
  dueDate: '',
  autoGenerate: false,
});

function NewCampaign({ types, save, ...props }) {
  const [form, setForm] = useState(newCampaign);
  const bind = (name) => ({
    name,
    value: form[name],
    onChange: (e) => setForm({ ...form, [name]: e.target.value }),
  });
  const invoice = types.find((type) => String(type.id) === form.feeTypeId)?.unit === 'hoa_don';
  const autoGenerate = !invoice && form.autoGenerate;

  function submit() {
    save(
      () => feeService.createCampaign({ ...form, autoGenerate }),
      autoGenerate
        ? 'Đã tạo đợt thu và tính công nợ tự động.'
        : 'Đã tạo đợt thu. Vào Công nợ để lập khoản thu cho từng hộ.',
    );
  }
  return (
    <Drawer title="Tạo đợt thu bắt buộc" action="Tạo đợt thu" onSubmit={submit} {...props}>
      <Field label="Tên đợt thu" placeholder="Để trống để đặt tên theo chu kỳ" {...bind('campaignName')} />
      <Field label="Quỹ bắt buộc" required {...bind('feeTypeId')}>
        <option value="">Chọn quỹ bắt buộc</option>
        {types.map((t) => (
          <option key={t.id} value={t.id}>
            {t.fee_name}
          </option>
        ))}
      </Field>
      <div className="form-grid">
        <Field label="Tháng" type="number" required min="1" max="12" {...bind('billingMonth')} />
        <Field label="Năm" type="number" required min="2000" {...bind('billingYear')} />
      </div>
      <Field label="Hạn nộp" type="date" required {...bind('dueDate')} />
      <Field
        id="debt-mode"
        label="Cách lập công nợ"
        disabled={invoice}
        value={autoGenerate ? 'auto' : 'manual'}
        onChange={(e) => setForm({ ...form, autoGenerate: e.target.value === 'auto' })}
      >
        <option value="manual">Nhập từng hộ</option>
        <option value="auto">Tự động cho các hộ</option>
      </Field>
      <p>
        {autoGenerate
          ? 'Tính theo diện tích, số xe đăng ký hoặc một suất mỗi hộ.'
          : 'Sau khi tạo đợt, vào Công nợ để nhập ' +
            (invoice ? 'số tiền hóa đơn' : 'số đơn vị') +
            ' của từng hộ.'}
      </p>
    </Drawer>
  );
}
const initial = { keyword: '', status: '' };
async function fetchCampaigns() {
  const [types, campaigns] = await Promise.all([feeService.types(), feeService.campaigns()]);
  const mandatory = (r) => (r.data.data || []).filter((c) => c.category === 'MANDATORY');
  return { types: mandatory(types), items: mandatory(campaigns) };
}
export default function Campaigns() {
  const state = useResource(fetchCampaigns);
  const [filter, setFilter] = useState(initial);
  const reset = () => setFilter(initial);
  const [panel, show] = useState(null);
  const close = () => show(null);
  const { save, saving, error, setError } = useSave((notice) => {
    close();
    state.refresh(notice);
  });
  const open = (mode, item) => {
    setError('');
    show({ mode, item });
  };
  const blocked = state.loading || !!state.error;
  const rows = state.data?.items.filter(
    (r) =>
      (!filter.status || r.status === filter.status) &&
      fold(
        [r.campaign_name, r.feeName || r.fee_name, r.billing_month + '/' + r.billing_year].join(' '),
      ).includes(fold(filter.keyword)),
  );
  const columns = [
    ['Tên đợt', 'campaign_name', 'campaign_name'],
    ['Loại phí', (r) => r.feeName || r.fee_name],
    [
      'Kỳ thu',
      (r) => r.billing_month + '/' + r.billing_year,
      (r) => r.billing_year * 12 + Number(r.billing_month),
    ],
    ['Hạn nộp', (r) => date(r.due_date), 'due_date'],
    ['Trạng thái', (r) => <Badge status={r.status} />],
    [
      'Thao tác',
      (r) =>
        r.status === 'CLOSED' ? null : (
          <div className="actions">
            <Button
              icon="edit"
              label={'Sửa ' + r.campaign_name}
              variant="ghost"
              disabled={blocked}
              onClick={() => open('edit', r)}
            />
            <Button className="compact" disabled={blocked} onClick={() => open('close', r)}>
              Đóng đợt
            </Button>
          </div>
        ),
      null,
      'tight',
    ],
  ];
  const common = { save, saving, error, onClose: close };
  return (
    <div className="page">
      <PageHeader title="Đợt thu bắt buộc" subtitle="Quản lý kỳ thu, hạn nộp và cách lập công nợ.">
        <Button variant="primary" icon="plus" disabled={blocked} onClick={() => open('create')}>
          Tạo đợt thu
        </Button>
      </PageHeader>
      <ListFilter
        {...{ filter, setFilter, reset }}
        options={optionsFor(['OPEN', 'CLOSED'])}
        placeholder="Tên đợt, loại phí, kỳ thu…"
      />
      <LoadState state={state} />
      {rows && (
        <DataTable
          key={JSON.stringify(filter)}
          title="Danh sách đợt thu"
          columns={columns}
          rows={rows}
          reset={filter !== initial ? reset : null}
        />
      )}
      {panel?.mode === 'create' && <NewCampaign types={state.data.types} {...common} />}
      {panel?.mode === 'edit' && <CampaignUpdate campaign={panel.item} {...common} />}
      {panel?.mode === 'close' && (
        <ConfirmDialog
          title="Đóng đợt thu?"
          action="Đóng đợt thu"
          {...{ saving, error }}
          onClose={close}
          onConfirm={() => save(() => feeService.closeCampaign(panel.item.id), 'Đã đóng đợt thu.')}
        >
          Bạn sẽ không thể sửa đợt <strong>{panel.item.campaign_name}</strong> sau khi đóng.
        </ConfirmDialog>
      )}
    </div>
  );
}
