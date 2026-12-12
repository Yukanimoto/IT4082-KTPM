import { useEffect, useState } from 'react';
import feeService from '../../services/feeService';
import { paymentMethodLabels, paymentPayload } from '../../services/payments';

const money = value => new Intl.NumberFormat('vi-VN').format(Number(value || 0)) + ' đ';

export default function PaymentForm({ record, onPaid, onCancel }) {
  const [form, setForm] = useState({ amount: '', paymentMethod: '', payerResidentId: '', payerName: '', note: '' });
  const [members, setMembers] = useState([]);
  const [loadingMembers, setLoadingMembers] = useState(true);
  const [membersError, setMembersError] = useState('');
  const [retry, setRetry] = useState(0);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    feeService.paymentMembers(record.id).then(response => {
      if (!active) return;
      const items = response.data.data || [];
      const owner = items.find(member => member.relationToOwner === 'Chủ hộ');
      setMembers(items);
      setForm(current => ({ ...current, payerResidentId: owner ? String(owner.id) : '' }));
    }).catch(err => {
      if (active) setMembersError(err.response?.data?.message || 'Không thể tải thành viên của hộ. Vui lòng thử lại.');
    }).finally(() => { if (active) setLoadingMembers(false); });
    return () => { active = false; };
  }, [record.id, retry]);

  const change = key => event => setForm(current => ({ ...current, [key]: event.target.value }));
  const pay = async event => {
    event.preventDefault();
    if (saving || loadingMembers || membersError) return;
    setError('');
    let payload;
    try { payload = paymentPayload(record, form, members); }
    catch (err) { setError(err.message); return; }
    const payer = form.payerResidentId ? members.find(member => String(member.id) === String(form.payerResidentId))?.fullName : payload.payerName;
    if (!window.confirm(`Xác nhận ${payer} nộp ${money(payload.amount)} cho hộ ${record.householdCode}?`)) return;
    setSaving(true);
    try { await feeService.pay(record.id, payload); await onPaid(); }
    catch (err) { setError(err.response?.data?.message || 'Không thể ghi nhận thanh toán.'); }
    finally { setSaving(false); }
  };

  return <form className="section-card" onSubmit={pay} aria-label="Ghi nhận thanh toán">
    <div className="section-title">Ghi nhận cho {record.householdCode} - {record.campaignName}</div>
    <p className="form-hint">Căn hộ: <b>{record.apartmentCode}</b> · Chủ hộ: <b>{record.ownerName}</b></p>
    <p className="form-hint">Phải thu: <b>{money(record.amountDue)}</b> · Đã nộp: <b>{money(record.amountPaid)}</b> · Còn thiếu: <b>{money(record.amountRemaining)}</b></p>
    <p className="form-hint">Thành viên bất kỳ có thể nộp thay. Tiền được tính cho hộ {record.householdCode}; tên người nộp/chuyển tiền được lưu riêng trong lịch sử và Excel.</p>
    {error && <div className="alert alert-error" role="alert">{error}</div>}
    {membersError && <div className="alert alert-error" role="alert">{membersError} <button type="button" className="btn btn-secondary" onClick={() => { setMembersError(''); setLoadingMembers(true); setRetry(current => current + 1); }}>Thử lại</button></div>}
    <div className="filter-bar">
      <div className="filter-item"><label htmlFor="payment-amount">Số tiền *</label><input id="payment-amount" type="number" min="0.01" max={record.amountRemaining} step="0.01" value={form.amount} onChange={change('amount')} required disabled={saving} /></div>
      <div className="filter-item"><label htmlFor="payment-method">Phương thức *</label><select id="payment-method" value={form.paymentMethod} onChange={change('paymentMethod')} required disabled={saving}><option value="">Chọn phương thức</option>{Object.entries(paymentMethodLabels).map(([value, name]) => <option key={value} value={value}>{name}</option>)}</select></div>
      <div className="filter-item grow"><label htmlFor="payment-member">Người nộp/chuyển tiền *</label><select id="payment-member" value={form.payerResidentId} onChange={change('payerResidentId')} disabled={saving || loadingMembers || Boolean(membersError)}><option value="">{loadingMembers ? 'Đang tải thành viên...' : 'Nhập tên người nộp khác'}</option>{members.map(member => <option key={member.id} value={member.id}>{member.fullName} · {member.relationToOwner} · CCCD: {member.cccd || 'Chưa có'}</option>)}</select></div>
      {!form.payerResidentId && !loadingMembers && <div className="filter-item"><label htmlFor="payment-payer-name">Tên người thực tế nộp *</label><input id="payment-payer-name" value={form.payerName} onChange={change('payerName')} maxLength="100" required disabled={saving} /></div>}
      <div className="filter-item grow"><label htmlFor="payment-note">Ghi chú</label><input id="payment-note" value={form.note} onChange={change('note')} maxLength="255" disabled={saving} /></div>
      <button className="btn btn-primary" disabled={saving || loadingMembers || Boolean(membersError)}>{saving ? 'Đang lưu...' : 'Xác nhận thanh toán'}</button>
      <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={saving}>Hủy</button>
    </div>
  </form>;
}