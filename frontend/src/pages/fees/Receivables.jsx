import { useEffect, useState } from 'react';
import feeService from '../../services/feeService';

const money = (value) => new Intl.NumberFormat('vi-VN').format(Number(value || 0)) + ' đ';
const statusLabel = { ALL: 'Tất cả', UNPAID: 'Chưa nộp', PARTIAL: 'Nộp một phần', PAID: 'Đã nộp đủ' };

export default function Receivables() {
  const [filters, setFilters] = useState({ keyword: '', status: 'ALL' });
  const [items, setItems] = useState([]);
  const [selected, setSelected] = useState(null);
  const [form, setForm] = useState({ amount: '', paymentMethod: '', payerName: '', note: '' });
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const load = async (event) => {
    event?.preventDefault(); setLoading(true); setError('');
    try { const response = await feeService.receivables(filters); setItems(response.data.data || []); }
    catch (e) { setError(e.response?.data?.message || 'Không thể tải danh sách công nợ.'); }
    finally { setLoading(false); }
  };
  useEffect(() => { load(); }, []);
  const select = (record) => { setSelected(record); setForm({ amount: '', paymentMethod: '', payerName: record.ownerName || '', note: '' }); setMessage(''); };
  const change = (key) => (event) => setForm({ ...form, [key]: event.target.value });
  const pay = async (event) => {
    event.preventDefault();
    if (!selected || !form.paymentMethod) { setError('Vui lòng chọn phương thức thanh toán.'); return; }
    const amount = Number(form.amount); const remaining = Number(selected.amountRemaining);
    if (!Number.isFinite(amount) || amount <= 0 || amount > remaining) { setError('Số tiền phải lớn hơn 0 và không vượt quá số tiền còn thiếu.'); return; }
    if (!window.confirm(`Xác nhận ghi nhận ${money(amount)} cho ${selected.householdCode}?`)) return;
    setSaving(true); setError('');
    try { await feeService.pay(selected.id, { amount, paymentMethod: form.paymentMethod, payerName: form.payerName, note: form.note }); setMessage('Ghi nhận thanh toán thành công.'); setSelected(null); await load(); }
    catch (e) { setError(e.response?.data?.message || 'Không thể ghi nhận thanh toán.'); }
    finally { setSaving(false); }
  };
  return <div className="page-container"><div className="page-header"><div><h2>Công nợ và ghi nhận thanh toán</h2></div></div>
    {error && <div className="alert alert-error">{error}</div>}{message && <div className="alert alert-success">{message}</div>}
    <form className="filter-bar" onSubmit={load}><div className="filter-item grow"><label>Từ khóa</label><input value={filters.keyword} onChange={e => setFilters({ ...filters, keyword: e.target.value })} placeholder="Mã hộ, căn hộ, chủ hộ..." /></div><div className="filter-item"><label>Trạng thái</label><select value={filters.status} onChange={e => setFilters({ ...filters, status: e.target.value })}><option value="ALL">Tất cả</option><option value="UNPAID">Chưa nộp</option><option value="PARTIAL">Nộp một phần</option><option value="PAID">Đã nộp đủ</option></select></div><button className="btn btn-primary">Lọc</button></form>
    {selected && <form className="section-card" onSubmit={pay}><div className="section-title">Ghi nhận cho {selected.householdCode} - {selected.campaignName}</div><p>Phải thu: <b>{money(selected.amountDue)}</b> · Đã nộp: <b>{money(selected.amountPaid)}</b> · Còn thiếu: <b>{money(selected.amountRemaining)}</b></p><div className="filter-bar"><div className="filter-item"><label>Số tiền</label><input type="number" min="0.01" max={selected.amountRemaining} step="0.01" value={form.amount} onChange={change('amount')} required /></div><div className="filter-item"><label>Phương thức</label><select value={form.paymentMethod} onChange={change('paymentMethod')} required><option value="">Chọn phương thức</option><option value="CASH">Tiền mặt</option><option value="BANK_TRANSFER">Chuyển khoản</option></select></div><div className="filter-item"><label>Người nộp</label><input value={form.payerName} onChange={change('payerName')} /></div><div className="filter-item grow"><label>Ghi chú</label><input value={form.note} onChange={change('note')} /></div><button className="btn btn-primary" disabled={saving}>{saving ? 'Đang lưu...' : 'Xác nhận'}</button><button type="button" className="btn btn-secondary" onClick={() => setSelected(null)}>Hủy</button></div></form>}
    <div className="section-card"><div className="table-wrapper"><table className="data-table"><thead><tr><th>Hộ/Căn hộ</th><th>Chủ hộ</th><th>Đợt thu</th><th>Phải thu</th><th>Đã nộp</th><th>Còn thiếu</th><th>Trạng thái</th><th></th></tr></thead><tbody>{loading ? <tr><td colSpan="8">Đang tải...</td></tr> : items.length === 0 ? <tr><td colSpan="8">Không có dữ liệu.</td></tr> : items.map(r => <tr key={r.id}><td>{r.householdCode} / {r.apartmentCode}</td><td>{r.ownerName}</td><td>{r.campaignName}</td><td>{money(r.amountDue)}</td><td>{money(r.amountPaid)}</td><td>{money(r.amountRemaining)}</td><td>{statusLabel[r.status] || r.status}</td><td>{r.status !== 'PAID' && <button className="btn btn-primary" onClick={() => select(r)}>Thanh toán</button>}</td></tr>)}</tbody></table></div></div>
  </div>;
}