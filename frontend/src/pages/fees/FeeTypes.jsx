import { useState } from 'react';
import feeService from '../../services/feeService';
import { useResource } from '../../hooks/useResource';
import { useSave } from '../../hooks/useSave';
import { Badge, Button, PageHeader, Field, Options } from '../../components/ui/Controls';
import { ConfirmDialog, Drawer } from '../../components/ui/Dialog';
import { LoadState } from '../../components/ui/Feedback';
import DataTable from '../../components/ui/DataTable';
import ListFilter from '../../components/ui/ListFilter';
import { optionsFor, fold, money } from '../../utils/display';
const empty = {
  feeCode: '',
  feeName: '',
  category: 'MANDATORY',
  unit: 'ho',
  unitPrice: '',
  description: '',
};
const units = {
  m2: 'm²/tháng',
  ho: 'Hộ/tháng',
  xe_may: 'Xe máy/tháng',
  o_to: 'Ô tô/tháng',
  xe: 'Xe (mọi loại)/tháng',
  hoa_don: 'Hóa đơn/hộ/tháng',
};
const templates = {
  service: { feeName: 'Phí dịch vụ chung cư', unit: 'm2', unitPrice: 7000, min: 2500, max: 16500 },
  management: { feeName: 'Phí quản lý chung cư', unit: 'm2', unitPrice: 7000, min: 7000 },
  motorbike: { feeName: 'Phí gửi xe máy', unit: 'xe_may', unitPrice: 70000 },
  car: { feeName: 'Phí gửi ô tô', unit: 'o_to', unitPrice: 1200000 },
  power: { feeName: 'Tiền điện', unit: 'hoa_don' },
  water: { feeName: 'Tiền nước', unit: 'hoa_don' },
  internet: { feeName: 'Internet', unit: 'hoa_don' },
};

const categories = optionsFor(['MANDATORY', 'VOLUNTARY']);
function TypeEditor({ item, save, ...props }) {
  const [form, setForm] = useState(
    item
      ? {
          feeCode: item.fee_code,
          feeName: item.fee_name,
          category: item.category,
          unit: item.unit || 'ho',
          unitPrice: item.unit_price,
          description: item.description ?? '',
        }
      : empty,
  );
  const [template, setTemplate] = useState('');
  const voluntary = form.category === 'VOLUNTARY';
  const invoice = form.unit === 'hoa_don';
  const preset = templates[template];

  const change = (key) => (e) => setForm({ ...form, [key]: e.target.value });
  const selectTemplate = (key) => {
    setTemplate(key);
    const t = templates[key];
    if (t) setForm({ ...form, feeName: t.feeName, unit: t.unit, unitPrice: t.unitPrice ?? '' });
  };

  function submit() {
    const payload = {
      ...form,
      unitPrice: voluntary || invoice ? 0 : form.unitPrice,
      unit: voluntary ? 'tuy_tam' : form.unit,
    };

    save(
      () => (item ? feeService.updateType(item.id, payload) : feeService.createType(payload)),
      voluntary ? 'Đã lưu quỹ. Bạn có thể chọn quỹ tại Đóng góp tự nguyện.' : 'Đã lưu loại phí.',
    );
  }
  function switchField(name, value) {
    setTemplate('');
    setForm({ ...form, unit: 'ho', [name]: value, unitPrice: '' });
  }
  return (
    <Drawer {...props} title={item ? 'Sửa loại phí' : 'Thêm loại phí'} onSubmit={submit}>
      <Field
        label="Danh mục"
        id="fee-category"
        value={form.category}
        onChange={(e) => switchField('category', e.target.value)}
      >
        <Options items={categories} />
      </Field>
      {!voluntary && (
        <Field
          label="Mẫu loại phí"
          id="fee-template"
          value={template}
          onChange={(e) => selectTemplate(e.target.value)}
        >
          <option value="">Tự nhập</option>
          {Object.entries(templates).map(([k, t]) => (
            <option key={k} value={k}>
              {t.feeName}
            </option>
          ))}
        </Field>
      )}
      <Field
        label="Mã phí"
        id="fee-code"
        required
        maxLength={30}
        value={form.feeCode}
        onChange={change('feeCode')}
      />
      <Field
        label={voluntary ? 'Tên quỹ' : 'Tên loại phí'}
        required
        id="fee-name"
        maxLength={100}
        value={form.feeName}
        onChange={change('feeName')}
      />
      <div className="form-grid">
        <Field
          label="Đơn vị"
          id="fee-unit"
          disabled={voluntary}
          value={voluntary ? 'tuy_tam' : form.unit}
          onChange={(e) => switchField('unit', e.target.value)}
        >
          <Options items={voluntary ? { tuy_tam: 'Tùy tâm' } : units} />
        </Field>
        {voluntary || invoice ? (
          <Field
            label="Đơn giá"
            id="fee-price"
            disabled
            value={voluntary ? 'Không cố định' : 'Theo từng hóa đơn'}
          />
        ) : (
          <Field
            label="Đơn giá (đ)"
            id="fee-price"
            type="number"
            required
            min={preset?.min ?? 0.01}
            max={preset?.max ?? 9999999999.99}
            step="0.01"
            value={form.unitPrice ?? ''}
            onChange={change('unitPrice')}
          />
        )}
      </div>
      <p>
        {voluntary
          ? 'Nhập số tiền thực đóng tại Đóng góp tự nguyện. Quỹ không sinh công nợ.'
          : invoice
            ? 'Sau khi tạo đợt thu, nhập số tiền theo thông báo của nhà cung cấp cho từng hộ tại Công nợ.'
            : 'Dịch vụ: 2.500–16.500 đ/m²/tháng · Quản lý: từ 7.000 đ/m²/tháng · Xe máy: 70.000 đ/xe/tháng · Ô tô: 1.200.000 đ/xe/tháng.'}
      </p>
    </Drawer>
  );
}
const initial = { keyword: '', status: '' };
export default function FeeTypes() {
  const state = useResource(async () => (await feeService.types()).data.data || []);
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
  const rows = state.data?.filter(
    (r) =>
      (!filter.status || r.category === filter.status) &&
      fold(r.fee_code + ' ' + r.fee_name).includes(fold(filter.keyword)),
  );
  const columns = [
    ['Mã phí', 'fee_code', 'fee_code'],
    ['Tên loại phí', 'fee_name', 'fee_name'],
    ['Danh mục', (r) => <Badge status={r.category} />],
    [
      'Đơn giá',
      (r) =>
        r.category === 'VOLUNTARY'
          ? 'Tùy tâm'
          : r.unit === 'hoa_don'
            ? 'Theo hóa đơn'
            : money(r.unit_price),
      null,
      'amount',
    ],
    ['Đơn vị', (r) => (r.category === 'VOLUNTARY' ? 'Đợt đóng góp' : units[r.unit] || r.unit)],
    [
      'Thao tác',
      (r) => (
        <div className="actions">
          <Button
            label={'Sửa ' + r.fee_name}
            disabled={blocked}
            icon="edit"
            variant="ghost"
            onClick={() => open('edit', r)}
          />
          <Button
            label={'Xóa ' + r.fee_name}
            disabled={blocked}
            icon="delete"
            variant="ghost"
            className="error-text"
            onClick={() => open('delete', r)}
          />
        </div>
      ),
      null,
      'tight',
    ],
  ];
  return (
    <div className="page">
      <PageHeader title="Quản lý loại phí" subtitle="Đơn giá phí bắt buộc và các quỹ tự nguyện.">
        <Button icon="plus" variant="primary" disabled={blocked} onClick={() => open('edit')}>
          Thêm loại phí
        </Button>
      </PageHeader>
      <ListFilter
        {...{ filter, setFilter, reset }}
        options={categories}
        label="Danh mục"
        placeholder="Mã phí hoặc tên loại phí"
      />
      <LoadState state={state} />
      {rows && (
        <DataTable
          title="Danh sách loại phí"
          rows={rows}
          columns={columns}
          key={JSON.stringify(filter)}
          reset={filter !== initial ? reset : null}
        />
      )}
      {panel?.mode === 'edit' && (
        <TypeEditor {...{ save, saving, error }} onClose={close} item={panel.item} />
      )}
      {panel?.mode === 'delete' && (
        <ConfirmDialog
          title="Xóa loại phí?"
          action="Xóa loại phí"
          onClose={close}
          {...{ saving, error }}
          onConfirm={() => save(() => feeService.deleteType(panel.item.id), 'Đã xóa loại phí.')}
        >
          Xác nhận xóa {panel.item.fee_name} ({panel.item.fee_code})?
        </ConfirmDialog>
      )}
    </div>
  );
}
