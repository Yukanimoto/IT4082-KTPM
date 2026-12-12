import { Fragment, useEffect, useRef, useState } from 'react';
import reportService from '../../services/reportService';

const formatMoney = (val) => new Intl.NumberFormat('vi-VN').format(Number(val || 0)) + ' đ';

export default function Statistics() {
  const [filters, setFilters] = useState({
    month: '',
    year: '2026',
    category: 'ALL',
    status: 'ALL',
  });
  const latestRequest = useRef(0);
  const [result, setResult] = useState(null);
  const data = result?.data;
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [exportOpen, setExportOpen] = useState(false);
  const [exportLoading, setExportLoading] = useState(false);
  const [exportOptionsLoading, setExportOptionsLoading] = useState(false);
  const [exportMessage, setExportMessage] = useState('');
  const [exportCampaigns, setExportCampaigns] = useState([]);
  const [selectedCampaignIds, setSelectedCampaignIds] = useState([]);
  const [exportPeriod, setExportPeriod] = useState('ALL');

  const fetchStatistics = async (currentFilters = filters) => {
    const requestId = ++latestRequest.current;
    setLoading(true);
    setError('');
    try {
      const params = {
        category: currentFilters.category,
        status: currentFilters.status,
      };
      if (currentFilters.month) params.month = Number(currentFilters.month);
      if (currentFilters.year) params.year = Number(currentFilters.year);

      const res = await reportService.getFeeStatistics(params);
      if (requestId === latestRequest.current) {
        setResult({ id: requestId, data: res.data.data });
      }
    } catch (err) {
      if (requestId !== latestRequest.current) return;
      setError(err.response?.data?.message || 'Không thể tải dữ liệu thống kê.');
    } finally {
      if (requestId === latestRequest.current) setLoading(false);
    }
  };

  useEffect(() => {
    fetchStatistics();
  }, []);

  const handleChange = (e) => {
    setFilters({ ...filters, [e.target.name]: e.target.value });
  };

  const handleFilterSubmit = (e) => {
    e.preventDefault();
    fetchStatistics(filters);
  };

  const handleReset = () => {
    const defaultFilters = { month: '', year: '', category: 'ALL', status: 'ALL' };
    setFilters(defaultFilters);
    fetchStatistics(defaultFilters);
  };

  const openExport = async () => {
    setExportOpen(true); setExportMessage(''); setExportOptionsLoading(true);
    try {
      const [, campaignsResponse] = await reportService.feeExportOptions();
      setExportCampaigns(campaignsResponse.data.data || []);
      setSelectedCampaignIds([]);
    } catch (err) {
      setExportMessage(err.response?.data?.message || 'Không thể tải danh sách khoản phí.');
    } finally { setExportOptionsLoading(false); }
  };

  const visibleExportCampaigns = exportCampaigns.filter(item => exportPeriod === 'ALL' || `${item.billing_month || item.billingMonth}/${item.billing_year || item.billingYear}` === exportPeriod);
  const toggleCampaign = id => setSelectedCampaignIds(current => current.includes(id) ? current.filter(value => value !== id) : [...current, id]);
  const selectAllCampaigns = () => setSelectedCampaignIds(visibleExportCampaigns.map(item => item.id));
  const clearCampaigns = () => setSelectedCampaignIds([]);

  const exportFile = async event => {
    event.preventDefault(); setExportMessage('');
    if (selectedCampaignIds.length === 0) { setExportMessage('Vui lòng chọn ít nhất một khoản phí.'); return; }
    setExportLoading(true);
    try {
      const selected = exportPeriod === 'ALL' ? {} : (() => { const [billingMonth, billingYear] = exportPeriod.split('/'); return { billingMonth: Number(billingMonth), billingYear: Number(billingYear) }; })();
      const response = await reportService.exportFeeStatistics({ campaignIds: selectedCampaignIds, ...selected });
      const blob = new Blob([response.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' });
      const url = window.URL.createObjectURL(blob); const link = document.createElement('a');
      link.href = url; link.download = 'thong-ke-khoan-thu.xlsx'; document.body.appendChild(link); link.click(); link.remove(); window.URL.revokeObjectURL(url);
      setExportMessage('Xuất Excel thành công.'); setExportOpen(false);
    } catch (err) {
      let message = 'Không thể xuất Excel. Vui lòng thử lại.';
      if (err.response?.data instanceof Blob) { try { const body = JSON.parse(await err.response.data.text()); message = body.message || message; } catch { /* keep fallback */ } }
      else message = err.response?.data?.message || message;
      setExportMessage(message);
    } finally { setExportLoading(false); }
  };

  const summary = data?.summary || {};
  const campaigns = data?.campaigns || [];
  const details = data?.details || [];

  return (
    <div className="page-container" lang="vi" translate="no">
      <div className="page-header">
        <div>
          <h2>Thống kê các khoản thu</h2>
        </div>
        <button type="button" className="btn btn-primary" onClick={openExport} disabled={exportLoading}>Xuất Excel</button>
      </div>

      {exportMessage && <div className={`alert ${exportMessage.includes('thành công') ? 'alert-success' : 'alert-error'}`}>{exportMessage}</div>}

      {exportOpen && <div className="modal-backdrop" onMouseDown={event => event.target === event.currentTarget && !exportLoading && setExportOpen(false)}>
        <form className="modal" role="dialog" aria-modal="true" onSubmit={exportFile}>
          <div className="modal-title-row"><h3>Chọn dữ liệu xuất Excel</h3><button type="button" className="modal-close" onClick={() => !exportLoading && setExportOpen(false)} aria-label="Đóng">×</button></div>
          {exportOptionsLoading ? <div className="empty-state">Đang tải danh sách khoản phí...</div> : exportCampaigns.length === 0 ? <div className="empty-state">Chưa có khoản phí để xuất.</div> : <>
            <p className="form-hint">File giữ nguyên tổng khoản phải thu và có thêm sheet “Giao dich” ghi rõ người thực tế nộp/chuyển tiền.</p>
            <div className="filter-item export-period"><label>Tháng cần xuất</label><select value={exportPeriod} onChange={event => { setExportPeriod(event.target.value); setSelectedCampaignIds([]); }}><option value="ALL">Tất cả tháng</option>{[...new Set(exportCampaigns.map(item => `${item.billing_month || item.billingMonth}/${item.billing_year || item.billingYear}`))].map(period => <option key={period} value={period}>Tháng {period}</option>)}</select></div>
            <div className="export-selection-header"><strong>Khoản phí cần xuất</strong><span><button type="button" className="link-button" onClick={selectAllCampaigns}>Chọn tất cả</button><button type="button" className="link-button" onClick={clearCampaigns}>Bỏ chọn tất cả</button></span></div>
            <div className="export-campaign-list">{visibleExportCampaigns.map(item => <label className="export-campaign-option" key={item.id}><input type="checkbox" checked={selectedCampaignIds.includes(item.id)} onChange={() => toggleCampaign(item.id)} /><span>{item.feeName || item.fee_name} · {item.billing_month || item.billingMonth}/{item.billing_year || item.billingYear}</span></label>)}</div>
            {visibleExportCampaigns.length === 0 && <div className="empty-state">Không có khoản phí trong tháng đã chọn.</div>}
          </>}
          {exportMessage && <div className="alert alert-error">{exportMessage}</div>}
          <div className="modal-actions"><button type="button" className="btn btn-secondary" onClick={() => !exportLoading && setExportOpen(false)}>Hủy</button><button type="submit" className="btn btn-primary" disabled={exportLoading || exportOptionsLoading || selectedCampaignIds.length === 0}>{exportLoading ? 'Đang tạo file Excel...' : 'Xuất'}</button></div>
        </form>
      </div>}

      {/* BO LOC THONG KE */}
      <form className="filter-bar" onSubmit={handleFilterSubmit}>
        <div className="filter-item">
          <label>Tháng</label>
          <select name="month" value={filters.month} onChange={handleChange}>
            <option value="">Tất cả các tháng</option>
            {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12].map((m) => (
              <option key={m} value={m}>Tháng {m}</option>
            ))}
          </select>
        </div>

        <div className="filter-item">
          <label>Năm</label>
          <select name="year" value={filters.year} onChange={handleChange}>
            <option value="">Tất cả các năm</option>
            <option value="2026">2026</option>
            <option value="2025">2025</option>
            <option value="2024">2024</option>
          </select>
        </div>

        <div className="filter-item">
          <label>Loại khoản thu</label>
          <select name="category" value={filters.category} onChange={handleChange}>
            <option value="ALL">Tất cả loại phí</option>
            <option value="MANDATORY">Phí bắt buộc</option>
            <option value="VOLUNTARY">Đóng góp tự nguyện</option>
          </select>
        </div>

        <div className="filter-item">
          <label>Trạng thái nộp</label>
          <select name="status" value={filters.status} onChange={handleChange}>
            <option value="ALL">Tất cả trạng thái</option>
            <option value="PAID">Đã nộp đủ</option>
            <option value="PARTIAL">Nộp một phần</option>
            <option value="UNPAID">Chưa nộp</option>
          </select>
        </div>

        <button type="submit" className="btn btn-primary" disabled={loading}>
          {loading ? 'Đang lọc...' : 'Thống kê'}
        </button>
        <button type="button" className="btn btn-secondary" onClick={handleReset}>
          Xem tất cả
        </button>
      </form>

      {error && <div className="alert alert-error">{error}</div>}

      {data && (
        <Fragment key={result.id}>
          {/* 4 THE TONG HOP SO LIEU */}
          <div className="stats-grid">
            <div className="stat-card">
              <div className="stat-label">Tổng số tiền phải thu</div>
              <div className="stat-value">{formatMoney(summary.totalDue)}</div>
              <div className="stat-sub">Tổng cộng {details.length} phiếu thu theo bộ lọc</div>
            </div>

            <div className="stat-card green">
              <div className="stat-label">Tổng số tiền đã thu</div>
              <div className="stat-value">{formatMoney(summary.totalPaid)}</div>
              <div className="stat-sub">Tỷ lệ thu đạt <strong>{summary.completionRate}%</strong></div>
            </div>

            <div className="stat-card red">
              <div className="stat-label">Công nợ phí bắt buộc</div>
              <div className="stat-value">{formatMoney(summary.mandatoryRemaining)}</div>
              <div className="stat-sub">Tự nguyện chưa đóng: {formatMoney(summary.voluntaryRemaining)}</div>
            </div>

            <div className="stat-card amber">
              <div className="stat-label">Phân loại phiếu thu</div>
              <div className="stat-value">{summary.paidCount} đã nộp đủ</div>
              <div className="stat-sub">
                Nộp một phần: <strong>{summary.partialCount}</strong> • Chưa nộp: <strong>{summary.unpaidCount}</strong>
              </div>
            </div>
          </div>

          {/* BANG 1: TONG HOP THEO DOT THU */}
          <div className="section-card">
            <div className="section-title">Tổng hợp theo đợt thu ({campaigns.length} đợt)</div>
            <div className="table-wrapper">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Tên đợt thu</th>
                    <th>Danh mục</th>
                    <th className="text-center">Kỳ thu</th>
                    <th className="text-center">Hạn nộp</th>
                    <th className="text-center">Đủ / Một phần / Chưa</th>
                    <th className="text-right">Phải thu</th>
                    <th className="text-right">Đã thu</th>
                    <th className="text-right">Còn thiếu</th>
                    <th className="text-center">Tỷ lệ thu</th>
                  </tr>
                </thead>
                <tbody>
                  {campaigns.length === 0 ? (
                    <tr><td colSpan="9" className="empty-state">Không có đợt thu nào trong kỳ đã chọn.</td></tr>
                  ) : (
                    campaigns.map((c) => (
                      <tr key={c.campaignId}>
                        <td className="font-bold">{c.campaignName}</td>
                        <td>{c.category === 'MANDATORY' ? 'Bắt buộc' : 'Tự nguyện'}</td>
                        <td className="text-center">T{c.billingMonth}/{c.billingYear}</td>
                        <td className="text-center">{c.dueDate ? new Date(c.dueDate).toLocaleDateString('vi-VN', { timeZone: 'Asia/Ho_Chi_Minh' }) : '—'}</td>
                        <td className="text-center">
                          <span className="badge badge-success">{c.paidHouseholds}</span>{' '}
                          <span className="badge badge-warning">{c.partialHouseholds}</span>{' '}
                          <span className="badge badge-danger">{c.unpaidHouseholds}</span>
                        </td>
                        <td className="text-right">{formatMoney(c.totalDue)}</td>
                        <td className="text-right font-bold">{formatMoney(c.totalPaid)}</td>
                        <td className="text-right">{formatMoney(c.totalRemaining)}</td>
                        <td className="text-center">
                          <div className="campaign-rate">
                            <span>{Number(c.completionRate).toLocaleString('vi-VN')}%</span>
                            <div className="campaign-rate-track" aria-hidden="true">
                              <i style={{ width: Math.min(100, Math.max(0, c.completionRate)) + '%' }} />
                            </div>
                          </div>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {/* BANG 2: CHI TIET CONG NO TUNG HO */}
          <div className="section-card">
            <div className="section-title">Chi tiết khoản thu theo từng hộ gia đình ({details.length} bản ghi)</div>
            <div className="table-wrapper">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Căn hộ</th>
                    <th>Mã hộ</th>
                    <th>Chủ hộ</th>
                    <th>SĐT</th>
                    <th>Khoản thu</th>
                    <th className="text-center">Kỳ</th>
                    <th className="text-right">Phải thu</th>
                    <th className="text-right">Đã nộp</th>
                    <th className="text-right">Còn thiếu</th>
                    <th className="text-center">Trạng thái</th>
                  </tr>
                </thead>
                <tbody>
                  {details.length === 0 ? (
                    <tr><td colSpan="10" className="empty-state">Không có dữ liệu chi tiết phù hợp.</td></tr>
                  ) : (
                    details.map((d) => (
                      <tr key={d.id}>
                        <td className="font-bold">{d.apartmentCode}</td>
                        <td>{d.householdCode}</td>
                        <td>{d.ownerName}</td>
                        <td>{d.phone || '-'}</td>
                        <td>{d.campaignName}</td>
                        <td className="text-center">T{d.billingMonth}/{d.billingYear}</td>
                        <td className="text-right">{formatMoney(d.amountDue)}</td>
                        <td className="text-right">{formatMoney(d.amountPaid)}</td>
                        <td className="text-right font-bold">{formatMoney(d.amountRemaining)}</td>
                        <td className="text-center">
                          <span className={`badge ${d.status === 'PAID' ? 'badge-success' : d.status === 'PARTIAL' ? 'badge-warning' : 'badge-danger'}`}>
                            {d.status === 'PAID' ? 'Đã nộp đủ' : d.status === 'PARTIAL' ? 'Nộp một phần' : 'Chưa nộp'}
                          </span>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        </Fragment>
      )}
    </div>
  );
}