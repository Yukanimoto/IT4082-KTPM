import { useEffect, useState } from 'react';
import reportService from '../../services/reportService';

const formatMoney = (val) => new Intl.NumberFormat('vi-VN').format(Number(val || 0)) + ' đ';

const STATUS_OPTIONS = {
  ALL: [{ value: 'ALL', label: 'Tất cả trạng thái' }],
  APARTMENT: [
    { value: 'ALL', label: 'Tất cả trạng thái' },
    { value: 'OCCUPIED', label: 'Đang ở' },
    { value: 'VACANT', label: 'Còn trống' },
    { value: 'MAINTENANCE', label: 'Đang bảo trì' },
  ],
  HOUSEHOLD: [
    { value: 'ALL', label: 'Tất cả trạng thái' },
    { value: 'ACTIVE', label: 'Đang sinh sống' },
    { value: 'MOVED_OUT', label: 'Đã chuyển đi' },
  ],
  RESIDENT: [
    { value: 'ALL', label: 'Tất cả tình trạng cư trú' },
    { value: 'THUONG_TRU', label: 'Thường trú' },
    { value: 'TAM_TRU', label: 'Tạm trú' },
    { value: 'TAM_VANG', label: 'Tạm vắng' },
  ],
  FEE: [
    { value: 'ALL', label: 'Tất cả trạng thái nộp' },
    { value: 'PAID', label: 'Đã nộp đủ' },
    { value: 'PARTIAL', label: 'Nộp một phần' },
    { value: 'UNPAID', label: 'Chưa nộp' },
  ],
};

export default function SearchPage() {
  const [type, setType] = useState('ALL');
  const [keyword, setKeyword] = useState('');
  const [status, setStatus] = useState('ALL');
  const [results, setResults] = useState({});
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const executeSearch = async (searchType = type, searchKw = keyword, searchSt = status) => {
    setLoading(true);
    setError('');
    try {
      const res = await reportService.search({
        type: searchType,
        keyword: searchKw,
        status: searchSt,
      });
      setResults(res.data.data || {});
    } catch (err) {
      setError(err.response?.data?.message || 'Lỗi khi tra cứu thông tin.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    executeSearch('ALL', '', 'ALL');
  }, []);

  const handleTypeChange = (newType) => {
    setType(newType);
    setStatus('ALL');
    executeSearch(newType, keyword, 'ALL');
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    executeSearch(type, keyword, status);
  };

  const handleReset = () => {
    setType('ALL');
    setKeyword('');
    setStatus('ALL');
    executeSearch('ALL', '', 'ALL');
  };

  const apartments = results.apartments || [];
  const households = results.households || [];
  const residents = results.residents || [];
  const feeRecords = results.feeRecords || [];
  const totalFound = apartments.length + households.length + residents.length + feeRecords.length;

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h2>Tra cứu, tìm kiếm thông tin</h2>
          <p>Tìm kiếm nhanh căn hộ, hộ gia đình, cư dân và lịch sử công nợ khoản thu</p>
        </div>
      </div>

      {/* THANH TIM KIEM & LOC */}
      <form className="filter-bar" onSubmit={handleSubmit}>
        <div className="filter-item">
          <label>Đối tượng tra cứu</label>
          <select value={type} onChange={(e) => handleTypeChange(e.target.value)}>
            <option value="ALL">Tất cả đối tượng</option>
            <option value="APARTMENT">Căn hộ</option>
            <option value="HOUSEHOLD">Hộ gia đình</option>
            <option value="RESIDENT">Cư dân (Nhân khẩu)</option>
            <option value="FEE">Khoản thu / Công nợ</option>
          </select>
        </div>

        <div className="filter-item grow">
          <label>Từ khóa tìm kiếm</label>
          <input
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Nhập mã căn hộ (P101), tên chủ hộ, tên cư dân, CCCD, SĐT..."
          />
        </div>

        <div className="filter-item">
          <label>Trạng thái</label>
          <select value={status} onChange={(e) => setStatus(e.target.value)}>
            {(STATUS_OPTIONS[type] || STATUS_OPTIONS.ALL).map((opt) => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
        </div>

        <button type="submit" className="btn btn-primary" disabled={loading}>
          {loading ? 'Đang tìm...' : 'Tìm kiếm'}
        </button>
        <button type="button" className="btn btn-secondary" onClick={handleReset}>
          Đặt lại
        </button>
      </form>

      {error && <div className="alert alert-error">{error}</div>}

      {!loading && totalFound === 0 && (
        <div className="section-card empty-state">
          Không tìm thấy dữ liệu phù hợp với điều kiện tìm kiếm.
        </div>
      )}

      {/* 1. KET QUA CAN HO */}
      {apartments.length > 0 && (
        <div className="section-card">
          <div className="section-title">Danh sách Căn hộ ({apartments.length})</div>
          <div className="table-wrapper">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Mã căn hộ</th>
                  <th className="text-center">Tầng</th>
                  <th className="text-right">Diện tích</th>
                  <th className="text-center">Loại phòng</th>
                  <th>Mã hộ</th>
                  <th>Chủ hộ hiện tại</th>
                  <th>SĐT liên hệ</th>
                  <th className="text-center">Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {apartments.map((a) => (
                  <tr key={a.id}>
                    <td className="font-bold">{a.apartmentCode}</td>
                    <td className="text-center">{a.floor}</td>
                    <td className="text-right">{a.area} m²</td>
                    <td className="text-center">{a.roomType}</td>
                    <td>{a.householdCode || '-'}</td>
                    <td>{a.ownerName || '-'}</td>
                    <td>{a.ownerPhone || '-'}</td>
                    <td className="text-center">
                      <span className={`badge ${a.status === 'OCCUPIED' ? 'badge-success' : a.status === 'VACANT' ? 'badge-neutral' : 'badge-warning'}`}>
                        {a.status === 'OCCUPIED' ? 'Đang ở' : a.status === 'VACANT' ? 'Còn trống' : 'Bảo trì'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* 2. KET QUA HO GIA DINH */}
      {households.length > 0 && (
        <div className="section-card">
          <div className="section-title">Danh sách Hộ gia đình ({households.length})</div>
          <div className="table-wrapper">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Mã hộ</th>
                  <th>Căn hộ</th>
                  <th>Chủ hộ</th>
                  <th>Số điện thoại</th>
                  <th className="text-center">Ngày chuyển đến</th>
                  <th className="text-center">Nhân khẩu</th>
                  <th className="text-center">Phương tiện</th>
                  <th className="text-center">Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {households.map((h) => (
                  <tr key={h.id}>
                    <td className="font-bold">{h.householdCode}</td>
                    <td className="font-bold">{h.apartmentCode}</td>
                    <td>{h.ownerName}</td>
                    <td>{h.phone || '-'}</td>
                    <td className="text-center">{h.moveInDate}</td>
                    <td className="text-center">{h.memberCount} người</td>
                    <td className="text-center">{h.vehicleCount} xe</td>
                    <td className="text-center">
                      <span className={`badge ${h.status === 'ACTIVE' ? 'badge-success' : 'badge-neutral'}`}>
                        {h.status === 'ACTIVE' ? 'Đang sinh sống' : 'Đã chuyển đi'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* 3. KET QUA CU DAN */}
      {residents.length > 0 && (
        <div className="section-card">
          <div className="section-title">Danh sách Cư dân ({residents.length})</div>
          <div className="table-wrapper">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Họ và tên</th>
                  <th>Căn hộ</th>
                  <th>Mã hộ</th>
                  <th>Quan hệ chủ hộ</th>
                  <th className="text-center">Ngày sinh</th>
                  <th>CCCD</th>
                  <th>SĐT</th>
                  <th className="text-center">Cư trú</th>
                </tr>
              </thead>
              <tbody>
                {residents.map((r) => (
                  <tr key={r.id}>
                    <td className="font-bold">{r.fullName}</td>
                    <td className="font-bold">{r.apartmentCode}</td>
                    <td>{r.householdCode}</td>
                    <td>{r.relationToOwner}</td>
                    <td className="text-center">{r.dateOfBirth}</td>
                    <td>{r.cccd || '-'}</td>
                    <td>{r.phone || '-'}</td>
                    <td className="text-center">
                      <span className={`badge ${r.residenceStatus === 'THUONG_TRU' ? 'badge-success' : r.residenceStatus === 'TAM_TRU' ? 'badge-info' : 'badge-warning'}`}>
                        {r.residenceStatus === 'THUONG_TRU' ? 'Thường trú' : r.residenceStatus === 'TAM_TRU' ? 'Tạm trú' : 'Tạm vắng'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* 4. KET QUA KHOAN THU */}
      {feeRecords.length > 0 && (
        <div className="section-card">
          <div className="section-title">Danh sách Khoản thu & Công nợ ({feeRecords.length})</div>
          <div className="table-wrapper">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Căn hộ</th>
                  <th>Chủ hộ</th>
                  <th>Đợt thu</th>
                  <th className="text-center">Kỳ</th>
                  <th className="text-right">Phải thu</th>
                  <th className="text-right">Đã nộp</th>
                  <th className="text-right">Còn thiếu</th>
                  <th className="text-center">Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {feeRecords.map((f) => (
                  <tr key={f.id}>
                    <td className="font-bold">{f.apartmentCode}</td>
                    <td>{f.ownerName}</td>
                    <td>{f.campaignName}</td>
                    <td className="text-center">T{f.billingMonth}/{f.billingYear}</td>
                    <td className="text-right">{formatMoney(f.amountDue)}</td>
                    <td className="text-right">{formatMoney(f.amountPaid)}</td>
                    <td className="text-right font-bold">{formatMoney(f.amountRemaining)}</td>
                    <td className="text-center">
                      <span className={`badge ${f.status === 'PAID' ? 'badge-success' : f.status === 'PARTIAL' ? 'badge-warning' : 'badge-danger'}`}>
                        {f.status === 'PAID' ? 'Đã nộp đủ' : f.status === 'PARTIAL' ? 'Nộp một phần' : 'Chưa nộp'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}