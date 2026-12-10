import { useEffect, useState } from 'react';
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

  if (loading) return <div className="page-container"><div className="page-header"><div><div className="eyebrow">TỔNG QUAN</div><h2>Tổng quan vận hành</h2><p>Theo dõi tình trạng cư dân và hoạt động thu phí</p></div></div><div className="stats-grid">{[1, 2, 3, 4].map((item) => <div className="stat-card skeleton-card" key={item}><div className="skeleton skeleton-label" /><div className="skeleton skeleton-value" /><div className="skeleton skeleton-line" /></div>)}</div></div>;
  if (error) return <div className="page-container"><div className="state-panel error-state"><strong>Không thể tải dữ liệu tổng quan</strong><span>{error}</span><button className="btn btn-primary" onClick={fetchDashboard}>Thử lại</button></div></div>;
  if (!data) return null;

  const { apartments, occupancyRate, residents, fees, collectionRate, campaignSummaries, recentPayments } = data;

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <div className="eyebrow">TỔNG QUAN</div><h2>Tổng quan vận hành</h2><p>Theo dõi tình trạng cư dân và hoạt động thu phí</p>
        </div>
        <button className="btn btn-primary" onClick={fetchDashboard}>Làm mới số liệu</button>
      </div>

      {/* 4 THE CHI SO TONG QUAN */}
      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-heading"><span className="stat-icon blue">▦</span><div className="stat-label">Tổng số căn hộ</div></div>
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
          <div className="stat-heading"><span className="stat-icon green">♙</span><div className="stat-label">Tổng số cư dân</div></div>
          <div className="stat-value">{residents.totalResidents} nhân khẩu</div>
          <div className="stat-sub">
            {residents.totalHouseholds} hộ • Thường trú: {residents.thuongTruCount} • Tạm trú: {residents.tamTruCount} • Tạm vắng: {residents.tamVangCount}
          </div>
        </div>

        <div className="stat-card amber">
          <div className="stat-heading"><span className="stat-icon amber">₫</span><div className="stat-label">Tổng tiền đã thu</div></div>
          <div className="stat-value">{formatMoney(fees.totalAmountPaid)}</div>
          <div className="stat-sub">
            Đạt <strong>{collectionRate}%</strong> / {formatMoney(fees.totalAmountDue)}
          </div>
          <div className="progress-bar">
            <div className="progress-fill green" style={{ width: `${collectionRate}%` }} />
          </div>
        </div>

        <div className="stat-card red">
          <div className="stat-heading"><span className="stat-icon red">!</span><div className="stat-label">Công nợ còn lại</div></div>
          <div className="stat-value">{formatMoney(fees.totalAmountRemaining)}</div>
          <div className="stat-sub">
            Chưa nộp: <strong>{fees.unpaidRecords}</strong> phiếu • Nộp một phần: <strong>{fees.partialRecords}</strong> phiếu
          </div>
        </div>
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
              {campaignSummaries.map((c) => (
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
                      {c.completionRate}%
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