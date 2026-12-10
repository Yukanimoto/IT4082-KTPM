import { Link } from 'react-router-dom';
import reportService from '../../services/reportService';
import useFeeReport from '../../hooks/useFeeReport';
import { CollectionChart, PaymentTable, Summary } from '../../components/fees/FeeComponents';

export default function Dashboard() {
  const report = useFeeReport(reportService.getDashboardSummary);
  const data = report.data;
  return <div className="page-container"><div className="page-header"><div><h2>Dashboard chung cư BlueMoon</h2><p>Tổng quan hiện tại và kết quả thu phí lũy kế mọi kỳ.</p></div><button className="btn btn-primary" onClick={report.refresh} disabled={report.loading}>Làm mới số liệu</button></div>
    {report.error && <p role="alert" className="alert alert-error">{report.error}</p>}
    {report.loading && <p role="status" className="empty-state">Đang tải dữ liệu tổng quan...</p>}
    {data && <><div className="stats-grid">{[
      ['Căn hộ', data.apartments.totalApartments, 'APARTMENT'], ['Hộ gia đình đang ở', data.residents.totalHouseholds, 'HOUSEHOLD'], ['Cư dân', data.residents.totalResidents, 'RESIDENT'],
    ].map(([label, value, type]) => <Link className="stat-card stat-link" key={type} to={`/search?type=${type}${type === 'HOUSEHOLD' ? '&status=ACTIVE' : ''}`}><div className="stat-label">{label}</div><div className="stat-value">{value}</div><span>Xem danh sách</span></Link>)}</div>
      <Summary data={data.summary} />
      <nav className="quick-links"><Link to="/fees">Theo dõi và ghi nhận thanh toán</Link><Link to="/fees?status=OVERDUE">Xem khoản phí quá hạn</Link><Link to="/statistics">Thống kê chi tiết</Link></nav>
      <section className="section-card"><h3 className="section-title">Biểu đồ số tiền đã thu theo loại phí</h3><CollectionChart groups={data.groups} /></section>
      <section className="section-card"><h3 className="section-title">Các đợt thu gần đây</h3><ul className="campaign-list">{data.recentCampaigns.map(r => <li key={r.campaignId}><Link to={`/fees?campaignId=${r.campaignId}`}>{r.campaignName}</Link><span>{r.billingMonth}/{r.billingYear}</span></li>)}</ul>{!data.recentCampaigns.length && <p>Chưa có đợt thu.</p>}</section>
      <section className="section-card"><h3 className="section-title">Giao dịch gần đây</h3><PaymentTable rows={data.recentPayments} /></section>
    </>}
  </div>;
}
