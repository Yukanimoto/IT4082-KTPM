import { useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import reportService from '../../services/reportService';
import useFeeReport from '../../hooks/useFeeReport';
import { FeeFilters, FeeTable, Modal, Pagination, PaymentInfo, PaymentTable, Status, Summary } from '../../components/fees/FeeComponents';
import { localToday, money } from '../../components/fees/feeFormat';

function PaymentForm({ record, onSaved }) {
  const [form, setForm] = useState({ amount: '', paymentDate: localToday(), paymentMethod: 'CASH', payerName: record.ownerName, note: '' });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const submitting = useRef(false);
  const open = record.category === 'VOLUNTARY' && Number(record.amountDue) === 0;
  if (!open && Number(record.amountRemaining) <= 0) return <p className="alert alert-success">Khoản thu đã được thanh toán đầy đủ.</p>;
  const change = e => setForm({ ...form, [e.target.name]: e.target.value });
  const save = async event => {
    event.preventDefault();
    if (submitting.current) return;
    submitting.current = true; setSaving(true); setError('');
    try {
      const res = await reportService.recordPayment({ ...form, feeRecordId: record.id, amount: form.amount });
      onSaved(res.data.data);
    } catch (err) { setError(err.response?.data?.message || 'Chưa xác nhận được kết quả. Hãy kiểm tra lịch sử trước khi gửi lại.'); }
    finally { submitting.current = false; setSaving(false); }
  };
  return <form onSubmit={save} className="payment-form">
    <h4>Ghi nhận thanh toán</h4>
    {error && <p role="alert" className="alert alert-error">{error}</p>}
    <fieldset disabled={saving}>
      <label>Số tiền nhận (đồng)<input autoComplete="off" name="amount" type="number" required min="0.01" step="0.01" max={open ? '9999999999.99' : record.amountRemaining} value={form.amount} onChange={change} /></label>
      <label>Ngày thanh toán<input name="paymentDate" type="date" required min="1900-01-01" max={localToday()} value={form.paymentDate} onChange={change} /></label>
      <label>Phương thức<select name="paymentMethod" value={form.paymentMethod} onChange={change}><option value="CASH">Tiền mặt</option><option value="BANK_TRANSFER">Chuyển khoản</option></select></label>
      <label>Người nộp<input name="payerName" maxLength="100" value={form.payerName} onChange={change} /></label>
      <label>Ghi chú<textarea name="note" maxLength="255" value={form.note} onChange={change} /></label>
      <button className="btn btn-primary" disabled={saving}>{saving ? 'Đang lưu...' : 'Xác nhận thanh toán'}</button>
    </fieldset>
  </form>;
}
export default function FeeManagement() {
  const [params] = useSearchParams();
  const initial = Object.fromEntries(params);
  const report = useFeeReport(reportService.getFees, initial);
  const [detail, setDetail] = useState(null);
  const [receipt, setReceipt] = useState(null);
  const [detailError, setDetailError] = useState('');
  const latestDetail = useRef(0);
  const showDetail = async (id, page = 0, size = 25) => {
    const request = ++latestDetail.current;
    setDetailError('');
    try { const res = await reportService.feeDetail(id, { page, size }); if (request === latestDetail.current) setDetail(res.data.data); }
    catch (err) { if (request === latestDetail.current) setDetailError(err.response?.data?.message || 'Không thể tải chi tiết.'); }
  };
  const saved = receipt => { setReceipt(receipt); setDetail(null); latestDetail.current++; report.refresh(); };
  const recordId = params.get('recordId');
  useEffect(() => {
    let active = true;
    if (recordId) reportService.feeDetail(recordId)
      .then(res => { if (active) setDetail(res.data.data); })
      .catch(err => { if (active) setDetailError(err.response?.data?.message || 'Không thể tải chi tiết.'); });
    return () => { active = false; };
  }, [recordId]);
  return <div className="page-container">
    <div className="page-header"><div><h2>Quản lý thu phí</h2><p>Ghi nhận thanh toán và theo dõi từng khoản phải thu của hộ gia đình.</p></div><Link to="/payments" className="btn btn-secondary">Lịch sử thu phí</Link></div>
    <FeeFilters {...report} onSubmit={report.load} />
    {(report.error || detailError) && <p role="alert" className="alert alert-error">{report.error || detailError}</p>}
    {report.loading && <p role="status" className="empty-state">Đang tải tình trạng thu phí...</p>}
    {report.data && <><Summary data={report.data.summary} /><section className="section-card"><FeeTable rows={report.data.details} onDetail={showDetail} /><Pagination data={report.data.pagination} onPage={report.pageTo} loading={report.loading} /></section></>}
    {detail && <Modal title={`Khoản phải thu #${detail.id}`} onClose={() => { latestDetail.current++; setDetail(null); }}>
      <dl className="detail-grid"><div><dt>Hộ gia đình</dt><dd>{detail.householdCode} - {detail.ownerName} ({detail.apartmentCode})</dd></div>
        <div><dt>Khoản thu</dt><dd>{detail.campaignName}</dd></div><div><dt>Phải đóng / Mục tiêu tự nguyện</dt><dd>{money(detail.amountDue)}</dd></div>
        <div><dt>Đã đóng</dt><dd>{money(detail.amountPaid)}</dd></div><div><dt>Còn lại</dt><dd>{money(detail.amountRemaining)}{detail.category === 'VOLUNTARY' ? ' (không phải công nợ)' : ''}</dd></div>
        <div><dt>Tình trạng</dt><dd><Status row={detail} /></dd></div></dl>
      <PaymentForm key={detail.id} record={detail} onSaved={saved} />
      <h4>Các lần thanh toán của khoản thu</h4><PaymentTable rows={detail.payments} />
      <Pagination data={detail.paymentPagination} onPage={(page, size = detail.paymentPagination.size) => showDetail(detail.id, page, size)} />
    </Modal>}
    {receipt && <Modal title="Ghi nhận thanh toán thành công" onClose={() => setReceipt(null)}><PaymentInfo data={receipt} /><Link to={`/payments?paymentId=${receipt.id}`}>Xem trong lịch sử giao dịch</Link></Modal>}
  </div>;
}
