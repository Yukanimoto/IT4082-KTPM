import { useState } from 'react';
import feeService from '../../services/feeService';
import {
  amountPreview,
  normalizedQuantity,
  openReceivableCampaigns,
  suggestedQuantity,
  unitNames,
} from '../../services/receivablePricing';

import { money, number } from '../../utils/display';
import { useResource } from '../../hooks/useResource';
import { useSave } from '../../hooks/useSave';
import { Drawer } from '../../components/ui/Dialog';
import { Field } from '../../components/ui/Controls';
import { Alert, LoadState } from '../../components/ui/Feedback';
const blank = { campaignId: '', householdId: '', quantity: '', amountDue: '' };

export default function ReceivableEditor({ onClose, onCreated }) {
  const state = useResource(async () =>
    openReceivableCampaigns((await feeService.campaigns()).data.data || []),
  );
  const campaigns = state.data || [];
  const [form, setForm] = useState(blank);
  const { save, saving, error, setError } = useSave(onCreated);
  const list = useResource(
    async (id) => (id ? (await feeService.activeHouseholds(id)).data.data || [] : []),
    '',
  );
  const households = form.campaignId === list.appliedFilters ? list.data : null;
  const campaign = campaigns.find((c) => String(c.id) === form.campaignId);
  const invoice = campaign?.unit === 'hoa_don';
  const unit = unitNames[campaign?.unit];
  const hasPrice = Boolean(unit) && Number.isFinite(campaign?.unitPrice) && campaign.unitPrice > 0;
  const amount = amountPreview(campaign, form.quantity);
  const invalidQuantity = hasPrice && form.quantity !== '' && amount == null;

  function chooseCampaign(e) {
    const campaignId = e.target.value;
    setError('');
    setForm({ ...blank, campaignId });
    list.load(campaignId);
  }
  const chooseHousehold = (e) => {
    const householdId = e.target.value;
    const household = households.find((h) => String(h.id) === householdId);
    const quantity =
      !form.householdId && form.quantity ? form.quantity : suggestedQuantity(campaign.unit, household);
    setForm({ ...form, householdId, quantity, amountDue: '' });
  };

  function submit() {
    if (!campaign || !form.householdId || (!invoice && amount == null)) return;
    // Older servers require amountDue; current ones recompute it from quantity and the stored tariff.
    const pricing = invoice
      ? { amountDue: form.amountDue }
      : { quantity: normalizedQuantity(form.quantity), amountDue: amount };

    save(
      () =>
        feeService.createReceivable({
          campaignId: form.campaignId,
          householdId: form.householdId,
          ...pricing,
        }),
      'Đã tạo khoản thu ' + money(pricing.amountDue) + '.',
    );
  }
  const hint = invalidQuantity
    ? (campaign.unit === 'm2'
        ? 'Nhập diện tích dương, tối đa 2 chữ số thập phân.'
        : 'Nhập số đơn vị nguyên dương.') + ' Thành tiền tối đa 9.999.999.999,99 đ.'
    : null;
  return (
    <Drawer
      title="Tạo khoản thu bắt buộc"
      action="Tạo khoản thu"
      onClose={onClose}
      saving={saving}
      error={error}
      disabled={!form.householdId || (!invoice && amount == null)}
      onSubmit={submit}
    >
      <LoadState state={state} />
      {state.data && !campaigns.length && <Alert tone="info">Chưa có đợt thu bắt buộc đang mở.</Alert>}
      <Field
        label="Đợt thu"
        id="receivable-campaign"
        required
        value={form.campaignId}
        onChange={chooseCampaign}
      >
        <option value="">Chọn đợt thu</option>
        {campaigns.map((c) => (
          <option key={c.id} value={c.id}>
            {c.campaignName} · {c.feeName} ({c.billingMonth}/{c.billingYear})
          </option>
        ))}
      </Field>
      <Alert retry={list.retry}>{list.error}</Alert>
      <Field
        id="receivable-household"
        label="Chủ hộ"
        required
        disabled={!households?.length || list.loading}
        value={form.householdId}
        onChange={chooseHousehold}
      >
        <option value="">
          {!campaign
            ? 'Chọn đợt thu trước'
            : list.loading
              ? 'Đang tải…'
              : list.error
                ? 'Không tải được hộ'
                : households?.length
                  ? 'Chọn chủ hộ'
                  : 'Không còn hộ chưa lập khoản thu'}
        </option>
        {households?.map((h) => (
          <option key={h.id} value={h.id}>
            {h.ownerName} · {h.householdCode} / {h.apartmentCode}
          </option>
        ))}
      </Field>
      {invoice ? (
        <Field
          label="Số tiền hóa đơn (đ)"
          id="invoice-amount"
          type="number"
          min="0.01"
          max="9999999999.99"
          step="0.01"
          required
          disabled={!form.householdId}
          value={form.amountDue}
          onChange={(e) => setForm({ ...form, amountDue: e.target.value })}
        />
      ) : (
        <>
          {campaign && !hasPrice && (
            <Alert>Đợt thu thiếu đơn giá hoặc đơn vị hợp lệ. Hãy kiểm tra lại loại phí.</Alert>
          )}
          <Field
            label="Đơn giá"
            id="receivable-price"
            readOnly
            value={hasPrice ? money(campaign.unitPrice) + '/' + unit : '—'}
          />
          <Field
            label={'Số đơn vị' + (unit ? ' (' + unit + ')' : '')}
            id="receivable-quantity"
            required
            error={hint}
            inputMode={campaign?.unit === 'm2' ? 'decimal' : 'numeric'}
            disabled={!hasPrice}
            placeholder={campaign?.unit === 'm2' ? 'Ví dụ: 75,5' : 'Nhập số đơn vị'}
            value={form.quantity}
            onChange={(e) => setForm({ ...form, quantity: e.target.value })}
          />
          <div className="payment-summary" aria-live="polite">
            <small>
              {amount == null
                ? 'Đơn giá × Số đơn vị'
                : money(campaign.unitPrice) +
                  '/' +
                  unit +
                  ' × ' +
                  number(normalizedQuantity(form.quantity)) +
                  ' ' +
                  unit}
            </small>
            <div className="between">
              Số tiền phải thu <strong id="receivable-total">{money(amount)}</strong>
            </div>
          </div>
        </>
      )}
    </Drawer>
  );
}
