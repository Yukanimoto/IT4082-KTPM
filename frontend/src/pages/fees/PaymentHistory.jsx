import { useEffect, useRef, useState } from 'react';
import feeService from '../../services/feeService';
import { downloadFile } from '../../services/exportExcel';
import { paymentMethodLabels } from '../../services/payments';

const money = value => new Intl.NumberFormat('vi-VN').format(Number(value || 0)) + ' đ';
const initialFilters = { keyword: '', fromDate: '', toDate: '', paymentMethod: 'ALL', campaignId: '', householdId: '' };
const parameters = filters => Object.fromEntries(Object.entries(filters).filter(([, value]) => value !== ''));

export default function PaymentHistory() {
  const [filters, setFilters] = useState(initialFilters);
  const [appliedFilters, setAppliedFilters] = useState(initialFilters);
  const [data, setData] = useState({ items: [], summary: {}, limit: 1000 });
  const [loading, setLoading] = useState(false);
  const [exporting, setExporting] = useState(false);
  const [error, setError] = useState('');
  const latestRequest = useRef(0);

  const load = async event => {
    event?.preventDefault();
    const requestId = ++latestRequest.current;
    setLoading(true); setError('');
    try {
      const response = await feeService.paymentHistory(parameters(filters));
      if (requestId === latestRequest.current) {
        setData(response.data.data || { items: [], summary: {}, limit: 1000 });
        setAppliedFilters(filters);
      }
    } catch (err) {
      if (requestId === latestRequest.current) setError(err.response?.data?.message || 'Không thể tải lịch sử giao dịch.');
    } finally { if (requestId === latestRequest.current) setLoading(false); }
  };
  useEffect(() => { load(); }, []);
  const change = key => event => setFilters(current => ({ ...current, [key]: event.target.value }));

  const exportHistory = async () => {
    setExporting(true); setError('');
    try {
      const response = await feeService.exportPayments(parameters(appliedFilters));
      downloadFile('lich-su-giao-dich.xlsx', response.data);
    } catch (err) {
      let message = 'Không thể xuất Excel giao dịch. Vui lòng thử lại.';
      if (err.response?.data instanceof Blob) {
        try { message = JSON.parse(await err.response.data.text()).message || message; }
        catch { /* Keep the fallback for non-JSON responses. */ }
      } else message = err.response?.data?.message || message;
      setError(message);
    } finally { setExporting(false); }
  };

  return <div className="page-container">
    <div className="page-header"><div><h2>Lịch sử thu phí và giao dịch</h2><p>Người nộp/chuyển tiền được lưu tại thời điểm giao dịch, độc lập với chủ hộ hiện tại.</p></div><button type="button" className="btn btn-secondary" onClick={exportHistory} disabled={loading || exporting}>{exporting ? 'Đang xuất...' : 'Xuất Excel'}</button></div>
    {error && <div className="alert alert-error" role="alert">{error}</div>}
    <form className="filter-bar" onSubmit={load}>
      <div className="filter-item grow"><label htmlFor="history-keyword">Từ khóa</label><input id="history-keyword" value={filters.keyword} onChange={change('keyword')} placeholder="Mã hộ, căn hộ, chủ hộ, người nộp, đợt thu..." /></div>
      <div className="filter-item"><label htmlFor="history-from">Từ ngày</label><input id="history-from" type="date" value={filters.fromDate} onChange={change('fromDate')} /></div>
      <div className="filter-item"><label htmlFor="history-to">Đến ngày</label><input id="history-to" type="date" value={filters.toDate} onChange={change('toDate')} /></div>
      <div className="filter-item"><label htmlFor="history-method">Phương thức</label><select id="history-method" value={filters.paymentMethod} onChange={change('paymentMethod')}><option value="ALL">Tất cả</option>{Object.entries(paymentMethodLabels).map(([value, name]) => <option key={value} value={value}>{name}</option>)}</select></div>
      <div className="filter-item"><label htmlFor="history-campaign">Mã đợt thu</label><input id="history-campaign" type="number" min="1" value={filters.campaignId} onChange={change('campaignId')} /></div>
      <div className="filter-item"><label htmlFor="history-household">Mã hộ</label><input id="history-household" type="number" min="1" value={filters.householdId} onChange={change('householdId')} /></div>
      <button className="btn btn-primary" disabled={loading || exporting}>Lọc</button>
    </form>
    <p className="form-hint">Excel bao gồm toàn bộ giao dịch theo bộ lọc đã áp dụng, với cột chủ hộ và người nộp/chuyển tiền riêng biệt.</p>
    <div className="section-card">
      <div className="section-title">Tổng giao dịch: {data.summary.transactionCount || 0} | Tổng tiền: {money(data.summary.totalAmount)}</div>
      {Number(data.summary.transactionCount) > data.items.length && <p className="form-hint">Đang hiển thị {data.items.length} giao dịch gần nhất. Xuất Excel để xem đầy đủ.</p>}
      <div className="table-wrapper"><table className="data-table"><thead><tr><th>Mã GD</th><th>Mã hộ/Căn hộ</th><th>Chủ hộ hiện tại</th><th>Đợt thu</th><th>Số tiền</th><th>Phương thức</th><th>Người nộp/chuyển tiền</th><th>Ngày giờ</th><th>Người ghi nhận</th><th>Ghi chú</th></tr></thead><tbody>
        {loading ? <tr><td colSpan="10">Đang tải...</td></tr> : data.items.length === 0 ? <tr><td colSpan="10">Không có giao dịch phù hợp.</td></tr> : data.items.map(payment => <tr key={payment.paymentId}><td>{payment.paymentId}</td><td>{payment.householdCode}/{payment.apartmentCode}</td><td>{payment.ownerName}</td><td>{payment.campaignName}</td><td>{money(payment.paymentAmount)}</td><td>{paymentMethodLabels[payment.paymentMethod] || payment.paymentMethod}</td><td>{payment.payerName?.trim() ? payment.payerName : 'Chưa ghi nhận'}</td><td>{new Date(payment.paymentDate).toLocaleString('vi-VN')}</td><td>{payment.createdByUsername || 'N/A'}</td><td>{payment.note}</td></tr>)}
      </tbody></table></div>
    </div>
  </div>;
}