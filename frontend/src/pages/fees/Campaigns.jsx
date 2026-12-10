import { useCallback, useEffect, useState } from 'react';
import CampaignUpdate from './CampaignUpdate';
import feeService from '../../services/feeService';

const newCampaign = () => ({ campaignName: '', feeTypeId: '', billingMonth: new Date().getMonth() + 1, billingYear: new Date().getFullYear(), dueDate: '' });
const dateText = value => String(value || '').slice(0, 10);

export default function Campaigns() {
  const [types, setTypes] = useState([]); const [items, setItems] = useState([]); const [form, setForm] = useState(newCampaign); const [editing, setEditing] = useState(null); const [message, setMessage] = useState('');
  const load = useCallback(async () => { const [typeResponse, campaignResponse] = await Promise.all([feeService.types(), feeService.campaigns()]); setTypes(typeResponse.data.data || []); setItems(campaignResponse.data.data || []); }, []);
  useEffect(() => { load().catch(() => setMessage('Không thể tải dữ liệu.')); }, [load]);
  const submit = async event => { event.preventDefault(); try { await feeService.createCampaign(form); setForm(newCampaign()); setMessage('Đã tạo đợt thu và sinh công nợ cho hộ đang ở.'); await load(); } catch (error) { setMessage(error.response?.data?.message || 'Tạo đợt thu thất bại.'); } };
  const close = async id => { if (!window.confirm('Đóng đợt thu? Sau khi đóng không thể sửa.')) return; try { await feeService.closeCampaign(id); setMessage('Đã đóng đợt thu.'); await load(); } catch (error) { setMessage(error.response?.data?.message || 'Không thể đóng đợt thu.'); } };
  return <div className="page-container">
    <div className="page-header"><div><h2>Quản lý đợt thu phí</h2></div></div>
    {message && <div className="alert alert-info">{message}</div>}
    <div className="section-card"><div className="section-title">Tạo đợt thu</div><form className="filter-bar" onSubmit={submit}>
      <div className="filter-item grow"><label>Tên đợt thu</label><input placeholder="Để trống để tự động đặt tên theo chu kỳ" value={form.campaignName} onChange={e => setForm({ ...form, campaignName: e.target.value })} /></div>
      <div className="filter-item"><label>Loại phí</label><select required value={form.feeTypeId} onChange={e => setForm({ ...form, feeTypeId: e.target.value })}><option value="">Chọn loại phí</option>{types.map(type => <option key={type.id} value={type.id}>{type.fee_name}</option>)}</select></div>
      <div className="filter-item"><label>Tháng</label><input type="number" min="1" max="12" required value={form.billingMonth} onChange={e => setForm({ ...form, billingMonth: e.target.value })} /></div>
      <div className="filter-item"><label>Năm</label><input type="number" min="2000" required value={form.billingYear} onChange={e => setForm({ ...form, billingYear: e.target.value })} /></div>
      <div className="filter-item"><label>Hạn nộp *</label><input type="date" required value={form.dueDate} onChange={e => setForm({ ...form, dueDate: e.target.value })} /></div><button className="btn btn-primary">Tạo đợt thu</button>
    </form></div>
    <div className="section-card"><div className="section-title">Danh sách đợt thu ({items.length})</div><div className="table-wrapper"><table className="data-table"><thead><tr><th>Tên đợt</th><th>Loại phí</th><th>Kỳ</th><th>Hạn nộp</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody>
      {items.map(item => <tr key={item.id}><td>{item.campaign_name}</td><td>{item.feeName || item.fee_name}</td><td>{item.billing_month}/{item.billing_year}</td><td>{dateText(item.due_date)}</td><td>{item.status === 'CLOSED' ? 'Đã đóng' : 'Đang mở'}</td><td>{item.status !== 'CLOSED' && <><button className="btn btn-secondary" onClick={() => setEditing(item)}>Sửa</button>{' '}<button className="btn btn-danger" onClick={() => close(item.id)}>Đóng</button></>}</td></tr>)}
    </tbody></table></div></div>
    {editing && <div className="section-card"><div className="section-title">Cập nhật đợt thu</div><CampaignUpdate campaign={editing} onSaved={async () => { setEditing(null); setMessage('Đã cập nhật đợt thu.'); await load(); }} /></div>}
  </div>;
}