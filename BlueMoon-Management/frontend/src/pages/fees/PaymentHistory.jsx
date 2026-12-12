import { useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import reportService from '../../services/reportService';
import useFeeReport from '../../hooks/useFeeReport';
import useFeeOptions from '../../hooks/useFeeOptions';
import { Modal, Pagination, PaymentInfo, PaymentTable } from '../../components/fees/FeeComponents';
import { money } from '../../components/fees/feeFormat';

export default function PaymentHistory() {
  const [params] = useSearchParams();
  const report = useFeeReport(reportService.payments, Object.fromEntries(params));
  const [detail, setDetail] = useState(null);
  const [error, setError] = useState('');
  const latest = useRef(0);
  const { options, error: optionError } = useFeeOptions();
  const change = e => report.setFilters(prev => ({ ...prev, [e.target.name]: e.target.value }));
  const show = async id => {
    const request = ++latest.current; setError('');
    try { const res = await reportService.paymentDetail(id); if (request === latest.current) setDetail(res.data.data); }
    catch (err) { if (request === latest.current) setError(err.response?.data?.message || 'Không thể tải giao dịch.'); }
  };
  return <div className="page-container"><div className="page-header"><div><h2>Lịch sử thu phí</h2><p>Đối chiếu các lần thanh toán theo ngày thực tế. Chức năng tra cứu không thay đổi giao dịch.</p></div></div>
    <form className="filter-bar" onSubmit={report.load}>
      <div className="filter-item"><label htmlFor="history-paymentId">Mã giao dịch (số sau GD)</label><input id="history-paymentId" name="paymentId" type="number" min="1" step="1" value={report.filters.paymentId || ''} onChange={change} /></div>
      {[['householdId', 'Hộ gia đình', options.households], ['campaignId', 'Đợt thu', options.campaigns], ['feeTypeId', 'Khoản thu', options.feeTypes]].map(([name, label, rows]) => <div className="filter-item" key={name}><label htmlFor={`history-${name}`}>{label}</label><select id={`history-${name}`} name={name} value={report.filters[name] || ''} onChange={change}><option value="">Tất cả</option>{rows.map(row => <option key={row.id} value={row.id}>{row.code ? `${row.code} - ` : ''}{row.name}</option>)}</select></div>)}
      {['fromDate', 'toDate'].map((name, i) => <div className="filter-item" key={name}><label htmlFor={`history-${name}`}>{i ? 'Đến ngày thanh toán' : 'Từ ngày thanh toán'}</label><input id={`history-${name}`} type="date" name={name} max="9998-12-31" value={report.filters[name] || ''} onChange={change} /></div>)}
      <div className="filter-item"><label htmlFor="history-method">Phương thức</label><select id="history-method" name="paymentMethod" value={report.filters.paymentMethod || 'ALL'} onChange={change}><option value="ALL">Tất cả</option><option value="CASH">Tiền mặt</option><option value="BANK_TRANSFER">Chuyển khoản</option></select></div>
      <button className="btn btn-primary" disabled={report.loading}>Tìm kiếm</button><button type="button" className="btn btn-secondary" onClick={() => { report.setFilters({}); report.load(null, {}); }}>Đặt lại</button>
    </form>
    {(report.error || error || optionError) && <p role="alert" className="alert alert-error">{report.error || error || optionError}</p>}
    {report.loading && <p role="status">Đang tải lịch sử...</p>}
    {report.data && <section className="section-card"><p className="helper-text">{report.data.pagination.totalElements} giao dịch · Tổng tiền toàn bộ kết quả: {money(report.data.summary.totalAmount)}</p><PaymentTable rows={report.data.content} onDetail={show} /><Pagination data={report.data.pagination} onPage={report.pageTo} loading={report.loading} /></section>}
    {detail && <Modal title={`Chi tiết giao dịch GD${detail.id}`} onClose={() => { latest.current++; setDetail(null); }}><PaymentInfo data={detail} /></Modal>}
  </div>;
}
