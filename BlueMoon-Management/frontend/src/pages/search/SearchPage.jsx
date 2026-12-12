import { useRef, useState } from 'react';
import { useSearchParams, Link } from 'react-router-dom';
import reportService from '../../services/reportService';
import useFeeReport from '../../hooks/useFeeReport';
import { Modal, Pagination } from '../../components/fees/FeeComponents';
import { money } from '../../components/fees/feeFormat';

const types = { APARTMENT: 'Căn hộ', HOUSEHOLD: 'Hộ gia đình', RESIDENT: 'Cư dân', FEE: 'Khoản thu' };
const statuses = {
  APARTMENT: { OCCUPIED: 'Đang ở', VACANT: 'Còn trống', MAINTENANCE: 'Bảo trì' },
  HOUSEHOLD: { ACTIVE: 'Đang sinh sống', MOVED_OUT: 'Đã chuyển đi' },
  RESIDENT: { THUONG_TRU: 'Thường trú', TAM_TRU: 'Tạm trú', TAM_VANG: 'Tạm vắng' },
  FEE: { PAID: 'Đã đóng đủ', PARTIAL: 'Đóng một phần', UNPAID: 'Chưa đóng' },
};
const columns = {
  APARTMENT: [['apartmentCode', 'Mã căn hộ'], ['floor', 'Tầng'], ['area', 'Diện tích (m²)'], ['roomType', 'Loại phòng'], ['ownerName', 'Chủ hộ']],
  HOUSEHOLD: [['householdCode', 'Mã hộ'], ['apartmentCode', 'Căn hộ'], ['ownerName', 'Chủ hộ'], ['phone', 'Điện thoại'], ['memberCount', 'Nhân khẩu']],
  RESIDENT: [['fullName', 'Họ tên'], ['apartmentCode', 'Căn hộ'], ['householdCode', 'Mã hộ'], ['cccd', 'CCCD'], ['dateOfBirth', 'Ngày sinh'], ['relationToOwner', 'Quan hệ chủ hộ']],
  FEE: [['householdCode', 'Mã hộ'], ['apartmentCode', 'Căn hộ'], ['campaignName', 'Đợt thu'], ['amountDue', 'Phải đóng / Mục tiêu'], ['amountPaid', 'Đã đóng']],
};
const extraFields = {
  APARTMENT: [['ownerPhone', 'Điện thoại chủ hộ'], ['householdCode', 'Mã hộ']],
  HOUSEHOLD: [['moveInDate', 'Ngày chuyển đến'], ['vehicleCount', 'Số phương tiện']],
  RESIDENT: [['phone', 'Điện thoại'], ['gender', 'Giới tính']],
  FEE: [['feeName', 'Loại phí'], ['billingMonth', 'Tháng'], ['billingYear', 'Năm'], ['amountRemaining', 'Còn lại (tham khảo với khoản tự nguyện)']],
};
const render = (key, value) => key.startsWith('amount') ? money(value) : value ?? 'Chưa cung cấp';

export default function SearchPage() {
  const [params] = useSearchParams();
  const initial = { type: 'ALL', keyword: '', status: 'ALL', ...Object.fromEntries(params) };
  const report = useFeeReport(reportService.search, initial);
  const [detail, setDetail] = useState(null);
  const [error, setError] = useState('');
  const latest = useRef(0);
  const change = e => report.setFilters(prev => ({ ...prev, [e.target.name]: e.target.value, ...(e.target.name === 'type' ? { status: 'ALL' } : {}) }));
  const show = async (type, id) => {
    const request = ++latest.current; setError('');
    try { const res = await reportService.searchDetail(type, id); if (request === latest.current) setDetail({ type, row: res.data.data }); }
    catch (err) { if (request === latest.current) setError(err.response?.data?.message || 'Không thể tải chi tiết.'); }
  };
  const keys = { APARTMENT: 'apartments', HOUSEHOLD: 'households', RESIDENT: 'residents', FEE: 'feeRecords' };
  const count = report.data?.pagination.totalElements || 0;
  return <div className="page-container"><div className="page-header"><div><h2>Tra cứu, tìm kiếm thông tin</h2><p>Chọn nhóm, nhập mã căn hộ, mã hộ, tên cư dân, CCCD hoặc tên khoản thu.</p></div></div>
    <form className="filter-bar" onSubmit={report.load}>
      <div className="filter-item"><label htmlFor="search-type">Loại thông tin</label><select id="search-type" name="type" value={report.filters.type} onChange={change}><option value="ALL">Tất cả</option>{Object.entries(types).map(([v, label]) => <option key={v} value={v}>{label}</option>)}</select></div>
      <div className="filter-item grow"><label htmlFor="search-keyword">Từ khóa</label><input id="search-keyword" name="keyword" maxLength="100" value={report.filters.keyword} onChange={change} /></div>
      <div className="filter-item"><label htmlFor="search-status">Trạng thái</label><select id="search-status" name="status" value={report.filters.status} onChange={change}><option value="ALL">Tất cả</option>{Object.entries(statuses[report.filters.type] || {}).map(([v, label]) => <option key={v} value={v}>{label}</option>)}</select></div>
      <button className="btn btn-primary" disabled={report.loading}>Tìm kiếm</button><button type="button" className="btn btn-secondary" onClick={() => { report.setFilters({ type: 'ALL', keyword: '', status: 'ALL' }); report.load(null, { type: 'ALL', keyword: '', status: 'ALL' }); }}>Đặt lại</button>
    </form>
    {(error || report.error) && <p role="alert" className="alert alert-error">{error || report.error}</p>}
    {report.loading && <p role="status">Đang tìm kiếm...</p>}
    {report.data && <p className="helper-text">Tìm thấy {count} kết quả.{count === 0 ? ' Không có thông tin phù hợp.' : ''}</p>}
    {Object.entries(types).map(([type, label]) => {
      const rows = report.data?.[keys[type]];
      if (!rows) return null;
      const total = report.data.pagination.categories[keys[type]].totalElements;
      return <section className="section-card" key={type}><h3 className="section-title">{label} ({total})</h3>{!rows.length && <p>Không có kết quả trong trang này.</p>}<div className="table-wrapper"><table className="data-table"><thead><tr>{columns[type].map(([key, title]) => <th key={key}>{title}</th>)}<th>Trạng thái</th><th>Chi tiết</th></tr></thead><tbody>{rows.map(row => <tr key={row.id}>
        {columns[type].map(([key]) => <td key={key}>{render(key, row[key])}</td>)}<td>{statuses[type][row.status || row.residenceStatus]}</td><td><button className="btn btn-secondary" onClick={() => show(type, row.id)}>Xem</button></td>
      </tr>)}</tbody></table></div></section>;
    })}
    <Pagination data={report.data?.pagination} onPage={report.pageTo} loading={report.loading} />
    {detail && <Modal title={`Chi tiết ${types[detail.type].toLowerCase()}`} onClose={() => { latest.current++; setDetail(null); }}>
      <dl className="detail-grid">{[...columns[detail.type], ...extraFields[detail.type]].map(([key, label]) => <div key={key}><dt>{label}</dt><dd>{render(key, detail.row[key])}</dd></div>)}<div><dt>Trạng thái</dt><dd>{statuses[detail.type][detail.row.status || detail.row.residenceStatus]}</dd></div></dl>
      {detail.type === 'FEE' && <Link to={`/fees?recordId=${detail.row.id}`}>Theo dõi và ghi nhận thanh toán</Link>}
    </Modal>}
  </div>;
}
