import { useEffect, useState } from 'react';
import feeService from '../../services/feeService';
import PaymentForm from './PaymentForm';

const money = (value) => new Intl.NumberFormat('vi-VN').format(Number(value || 0)) + ' đ';
const statusLabel = { ALL: 'Tất cả', UNPAID: 'Chưa nộp', PARTIAL: 'Nộp một phần', PAID: 'Đã nộp đủ' };

export default function Receivables() {
  const [filters, setFilters] = useState({ keyword: '', status: 'ALL' });
  const [items, setItems] = useState([]);
  const [selected, setSelected] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const load = async (event) => {
    event?.preventDefault(); setLoading(true); setError('');
    try { const response = await feeService.receivables(filters); setItems(response.data.data || []); }
    catch (e) { setError(e.response?.data?.message || 'Không thể tải danh sách công nợ.'); }
    finally { setLoading(false); }
  };
  useEffect(() => { load(); }, []);
  const select = record => { setSelected(record); setMessage(''); setError(''); };
  return <div className="page-container"><div className="page-header"><div><h2>Công nợ và ghi nhận thanh toán</h2></div></div>
    {error && <div className="alert alert-error">{error}</div>}{message && <div className="alert alert-success">{message}</div>}
    <form className="filter-bar" onSubmit={load}><div className="filter-item grow"><label>Từ khóa</label><input value={filters.keyword} onChange={e => setFilters({ ...filters, keyword: e.target.value })} placeholder="Mã hộ, căn hộ, chủ hộ..." /></div><div className="filter-item"><label>Trạng thái</label><select value={filters.status} onChange={e => setFilters({ ...filters, status: e.target.value })}><option value="ALL">Tất cả</option><option value="UNPAID">Chưa nộp</option><option value="PARTIAL">Nộp một phần</option><option value="PAID">Đã nộp đủ</option></select></div><button className="btn btn-primary">Lọc</button></form>
    {selected && <PaymentForm key={selected.id} record={selected} onCancel={() => setSelected(null)} onPaid={async () => { setMessage('Ghi nhận thanh toán thành công.'); setSelected(null); await load(); }} />}
    <div className="section-card"><div className="table-wrapper"><table className="data-table"><thead><tr><th>Hộ/Căn hộ</th><th>Chủ hộ</th><th>Đợt thu</th><th>Phải thu</th><th>Đã nộp</th><th>Còn thiếu</th><th>Trạng thái</th><th></th></tr></thead><tbody>{loading ? <tr><td colSpan="8">Đang tải...</td></tr> : items.length === 0 ? <tr><td colSpan="8">Không có dữ liệu.</td></tr> : items.map(r => <tr key={r.id}><td>{r.householdCode} / {r.apartmentCode}</td><td>{r.ownerName}</td><td>{r.campaignName}</td><td>{money(r.amountDue)}</td><td>{money(r.amountPaid)}</td><td>{money(r.amountRemaining)}</td><td>{statusLabel[r.status] || r.status}</td><td>{r.status !== 'PAID' && r.campaignStatus === 'OPEN' && <button className="btn btn-primary" onClick={() => select(r)} disabled={Boolean(selected)}>Thanh toán</button>}</td></tr>)}</tbody></table></div></div>
  </div>;
}