import { useState } from 'react';
import feeService from '../../services/feeService';
import { paymentMethodLabels, paymentPayload } from '../../services/payments';
import { money } from '../../utils/display';
import { useResource } from '../../hooks/useResource';
import { useSave } from '../../hooks/useSave';
import { Drawer } from '../../components/ui/Dialog';
import { Field, Button, Options, Details } from '../../components/ui/Controls';
import { Alert } from '../../components/ui/Feedback';

export default function PaymentForm({ record, onPaid, onCancel }) {
  const state = useResource(async (id) => (await feeService.paymentMembers(id)).data.data || [], record.id);
  const members = state.data || [];
  const owner = members.find((m) => m.relationToOwner === 'Chủ hộ');
  const [values, setValues] = useState({ amount: '', paymentMethod: '', payerName: '', note: '' });
  const form = { payerResidentId: owner ? String(owner.id) : '', ...values };
  const [review, setReview] = useState(null);
  const { save, saving, error, setError } = useSave(onPaid);
  const bind = (name) => ({
    name,
    value: form[name],
    onChange: (e) => setValues({ ...values, [name]: e.target.value }),
  });
  function preview() {
    if (!state.data || review) return;
    try {
      const payload = paymentPayload(record, form, members);
      const payer = payload.payerName ?? members.find((m) => m.id === payload.payerResidentId).fullName;
      setError('');
      setReview({ payload, payer });
    } catch (err) {
      setError(err.message);
    }
  }
  const submit = () =>
    save(
      () => feeService.pay(record.id, review.payload),
      'Đã ghi nhận thanh toán ' + money(review.payload.amount) + '.',
    );
  const footer = review ? (
    <>
      <Button
        data-initial
        disabled={saving}
        onClick={() => {
          setReview(null);
          setError('');
        }}
      >
        Quay lại
      </Button>
      <Button icon="check" variant="primary" busy={saving} onClick={submit}>
        Xác nhận thanh toán
      </Button>
    </>
  ) : null;
  return (
    <Drawer
      title={review ? 'Xác nhận thanh toán' : 'Ghi nhận thanh toán'}
      onClose={onCancel}
      step={review ? 1 : 0}
      saving={saving}
      guard
      onSubmit={review ? null : preview}
      action="Kiểm tra thanh toán"
      disabled={!state.data}
      error={error}
      footer={footer}
    >
      <section className="payment-summary stack">
        <div>
          <small>
            {record.householdCode} · Căn hộ {record.apartmentCode}
          </small>
          <h3>{record.campaignName}</h3>
          <p>Chủ hộ: {record.ownerName}</p>
        </div>
        <div className="between">
          <span>
            Phải thu <b>{money(record.amountDue)}</b>
          </span>
          <span>
            Đã nộp <b>{money(record.amountPaid)}</b>
          </span>
        </div>
        <div className="between">
          <span>Còn thiếu</span>
          <strong>{money(record.amountRemaining)}</strong>
        </div>
      </section>
      {review ? (
        <div className="stack review">
          <Details
            items={{
              'Người nộp thực tế': review.payer,
              'Phương thức': paymentMethodLabels[review.payload.paymentMethod],
              'Số tiền nộp': money(review.payload.amount),
              'Ghi chú': review.payload.note,
            }}
          />
          <Alert tone="info">
            Kiểm tra số tiền và người nộp trước khi ghi nhận cho hộ {record.householdCode}.
          </Alert>
          <Alert>{error}</Alert>
        </div>
      ) : (
        <>
          <div className="form-grid">
            <Field
              id="payment-amount"
              label="Số tiền (đ)"
              type="number"
              inputMode="decimal"
              min="0.01"
              step="0.01"
              max={record.amountRemaining}
              required
              {...bind('amount')}
              hint="Có thể nộp một phần."
            />
            <Field label="Phương thức" id="payment-method" required {...bind('paymentMethod')}>
              <option value="">Chọn phương thức</option>
              <Options items={paymentMethodLabels} />
            </Field>
          </div>
          <Alert retry={state.retry}>{state.error}</Alert>
          <Field
            id="payment-member"
            label="Người nộp / chuyển tiền"
            disabled={!state.data}
            {...bind('payerResidentId')}
          >
            <option value="">{state.loading ? 'Đang tải thành viên…' : 'Nhập tên người nộp khác'}</option>
            {members.map((m) => (
              <option key={m.id} value={m.id}>
                {m.fullName} · {m.relationToOwner} · CCCD: {m.cccd || 'Chưa có'}
              </option>
            ))}
          </Field>
          {state.data && !form.payerResidentId && (
            <Field
              id="payment-payer-name"
              label="Tên người thực tế nộp"
              maxLength={100}
              required
              pattern=".*[^ ].*"
              invalid="Nhập tên người nộp."
              {...bind('payerName')}
            />
          )}
          <Field id="payment-note" label="Ghi chú" maxLength={255} {...bind('note')} />
          <small>
            Thành viên khác có thể nộp thay. Lịch sử và Excel lưu riêng tên người nộp và chủ hộ.
          </small>
        </>
      )}
    </Drawer>
  );
}
