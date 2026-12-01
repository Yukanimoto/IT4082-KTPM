import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import reportService from '../../services/reportService';

const formatMoney = (val) => new Intl.NumberFormat('vi-VN').format(Number(val || 0)) + ' đ';

const formatDateTime = (val) => {
  if (!val) return '-';
  return new Date(val).toLocaleString('vi-VN');
};

export default function Dashboard() {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const fetchDashboard = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await reportService.getDashboardSummary();
      setData(res.data.data);
    } catch (err) {
      setError(err.response?.data?.message || 'Không thể tải dữ liệu Dashboard.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDashboard();
  }, []);

  if (loading) return <div className="empty-state">Đang tải dữ liệu tổng quan...</div>;
  if (error) return <div className="alert alert-error">{error}</div>;
  if (!data) return null;

  const { apartments, occupancyRate, residents, fees, collectionRate, campaignSummaries, recentCampaigns = [], recentPayments } = data;
  const categories = [
    { key: 'MANDATORY', label: 'Phí bắt buộc' },
    { key: 'VOLUNTARY', label: 'Đóng góp tự nguyện' },
  ].map(category => {
    const campaigns = campaignSummaries.filter(c => c.category === category.key);
    const due = campaigns.reduce((sum, c) => sum + Number(c.totalDue), 0);
    const paid = campaigns.reduce((sum, c) => sum + Number(c.totalPaid), 0);
    return { ...category, due, paid, rate: due > 0 ? paid * 100 / due : 0 };
  });

  return (
    <div className="page-container" lang="vi" translate="no">
      <div className="page-header">
        <div>
          <h2>Dashboard Tổng quan Chung cư BlueMoon</h2>
          <p>Số liệu hợp nhất về căn hộ, cư dân và tình hình thu phí toàn tòa nhà</p>
        </div>
        <button className="btn btn-primary" onClick={fetchDashboard}>Làm mới số liệu</button>
      </div>

      {/* 4 THE CHI SO TONG QUAN */}
      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-label">Tình trạng căn hộ</div>
          <div className="stat-value">
            {apartments.occupiedApartments} / {apartments.totalApartments} căn
          </div>
          <div className="stat-sub">
            Tỷ lệ lấp đầy: <strong>{occupancyRate}%</strong> (Trống: {apartments.vacantApartments})
          </div>
          <div className="progress-bar">
            <div className="progress-fill" style={{ width: `${occupancyRate}%` }} />
          </div>
        </div>

        <div className="stat-card green">
          <div className="stat-label">Hộ gia đình & Cư dân</div>
          <div className="stat-value">{residents.totalResidents} nhân khẩu</div>
          <div className="stat-sub">
            {residents.totalHouseholds} hộ • Thường trú: {residents.thuongTruCount} • Tạm trú: {residents.tamTruCount} • Tạm vắng: {residents.tamVangCount}
          </div>
        </div>

        <div className="stat-card amber">
          <div className="stat-label">Phí bắt buộc đã thu</div>
          <div className="stat-value">{formatMoney(fees.totalAmountPaid)}</div>
          <div className="stat-sub">
            Đạt <strong>{collectionRate}%</strong> / {formatMoney(fees.totalAmountDue)}
          </div>
          <div className="progress-bar">
            <div className="progress-fill green" style={{ width: `${collectionRate}%` }} />
          </div>
        </div>

        <div className="stat-card red">
          <div className="stat-label">Công nợ phí bắt buộc</div>
          <div className="stat-value">{formatMoney(fees.totalAmountRemaining)}</div>
          <div className="stat-sub">
            Đã nộp đủ: <strong>{fees.paidRecords}</strong> • Chưa nộp: <strong>{fees.unpaidRecords}</strong> • Một phần: <strong>{fees.partialRecords}</strong> • Quá hạn: <strong>{fees.overdueRecords}</strong>
          </div>
        </div>
      </div>

      <div className="dashboard-overview">
      <section className="section-card dashboard-panel">
        <div className="dashboard-panel-header">
          <div className="section-title">Tình hình thu theo loại phí</div>
          <Link className="dashboard-details-link" to="/statistics">Xem chi tiết →</Link>
        </div>
        {categories.map(category => (
          <div className="dashboard-category" key={category.key}>
            <div className="dashboard-category-heading">
              <strong>{category.label}</strong>
              <span className="dashboard-category-rate">{category.rate.toLocaleString('vi-VN', { maximumFractionDigits: 1 })}%</span>
            </div>
            <div className="dashboard-category-amount">{formatMoney(category.paid)} <span>đã thu / {formatMoney(category.due)}</span></div>
            <div className="progress-bar" role="progressbar" aria-label={category.label} aria-valuemin="0" aria-valuemax="100" aria-valuenow={Math.min(100, category.rate)}>
              <div className={`progress-fill ${category.key === 'VOLUNTARY' ? 'green' : ''}`} style={{ width: `${Math.max(0, Math.min(100, category.rate))}%` }} />
            </div>
          </div>
        ))}
      </section>

      <section className="section-card dashboard-panel">
        <div className="section-title">Khoản thu mới tạo</div>
        {recentCampaigns.length === 0 ? <div className="empty-state">Chưa có khoản thu nào.</div> : (
          <ul className="dashboard-recent">
            {recentCampaigns.map(c => (
              <li key={c.id}>
                <strong>{c.campaignName}</strong>
                <span><span className={`badge ${c.category === 'MANDATORY' ? 'badge-info' : 'badge-neutral'}`}>{c.category === 'MANDATORY' ? 'Bắt buộc' : 'Tự nguyện'}</span> T{c.billingMonth}/{c.billingYear}</span>
              </li>
            ))}
          </ul>
        )}
      </section>
      </div>

      {/* BANG TIEN DO CAC DOT THU PHI */}
      <div className="section-card">
        <div className="section-title">Tiến độ thu phí theo từng đợt</div>
        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Đợt thu phí</th>
                <th>Loại phí</th>
                <th className="text-center">Kỳ thu</th>
                <th className="text-center">Số hộ đã nộp</th>
                <th className="text-right">Phải thu</th>
                <th className="text-right">Đã thu</th>
                <th className="text-right">Còn thiếu</th>
                <th className="text-center">Hoàn thành</th>
              </tr>
            </thead>
            <tbody>
              {campaignSummaries.length === 0 ? (
                <tr><td colSpan="8" className="empty-state">Chưa có đợt thu nào.</td></tr>
              ) : campaignSummaries.map((c) => (
                <tr key={c.campaignId}>
                  <td className="font-bold">{c.campaignName}</td>
                  <td>
                    <span className={`badge ${c.category === 'MANDATORY' ? 'badge-info' : 'badge-neutral'}`}>
                      {c.category === 'MANDATORY' ? 'Bắt buộc' : 'Tự nguyện'}
                    </span>
                  </td>
                  <td className="text-center">T{c.billingMonth}/{c.billingYear}</td>
                  <td className="text-center">{c.paidHouseholds}/{c.totalHouseholds} hộ</td>
                  <td className="text-right">{formatMoney(c.totalDue)}</td>
                  <td className="text-right font-bold">{formatMoney(c.totalPaid)}</td>
                  <td className="text-right">{formatMoney(c.totalRemaining)}</td>
                  <td className="text-center">
                    <span className={`badge ${c.completionRate >= 100 ? 'badge-success' : 'badge-warning'}`}>
                      {Number(c.completionRate).toLocaleString('vi-VN')}%
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* GIAO DICH NOP TIEN GAN DAY */}
      <div className="section-card">
        <div className="section-title">Giao dịch nộp tiền gần đây</div>
        <div className="table-wrapper">
          <table className="data-table">
            <thead>
              <tr>
                <th>Căn hộ</th>
                <th>Chủ hộ</th>
                <th>Khoản thu</th>
                <th>Người nộp</th>
                <th>Hình thức</th>
                <th className="text-right">Số tiền</th>
                <th>Thời gian</th>
              </tr>
            </thead>
            <tbody>
              {recentPayments.length === 0 ? (
                <tr><td colSpan="7" className="empty-state">Chưa có giao dịch nào.</td></tr>
              ) : (
                recentPayments.map((p) => (
                  <tr key={p.id}>
                    <td className="font-bold">{p.apartmentCode}</td>
                    <td>{p.ownerName}</td>
                    <td>{p.campaignName}</td>
                    <td>{p.payerName}</td>
                    <td>
                      <span className="badge badge-neutral">
                        {p.paymentMethod === 'BANK_TRANSFER' ? 'Chuyển khoản' : 'Tiền mặt'}
                      </span>
                    </td>
                    <td className="text-right font-bold">{formatMoney(p.amount)}</td>
                    <td>{formatDateTime(p.paymentDate)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
