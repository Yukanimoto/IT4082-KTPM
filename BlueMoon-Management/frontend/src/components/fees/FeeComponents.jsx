import { useEffect, useRef } from 'react';
import { Link } from 'react-router-dom';
import useFeeOptions from '../../hooks/useFeeOptions';
import { money, statusLabels, groupLabel, statisticsDefaults } from './feeFormat';
export function Pagination({ data, onPage, loading = false }) {
  if (!data) return null;
  const { page, size, totalElements, totalPages } = data;
  return <nav className="pagination" aria-label="Phân trang kết quả">
    <span>{totalElements} kết quả · Trang {totalPages ? page + 1 : 0}/{totalPages}</span>
    <button type="button" className="btn btn-secondary" disabled={loading || page === 0} onClick={() => onPage(0)}>Đầu</button>
    <button type="button" className="btn btn-secondary" disabled={loading || page === 0} onClick={() => onPage(page - 1)}>Trước</button>
    <button type="button" className="btn btn-secondary" disabled={loading || page + 1 >= totalPages} onClick={() => onPage(page + 1)}>Tiếp</button>
    <button type="button" className="btn btn-secondary" disabled={loading || page + 1 >= totalPages} onClick={() => onPage(totalPages - 1)}>Cuối</button>
    <label>Số dòng mỗi trang <select aria-label="Số dòng mỗi trang" value={size} disabled={loading} onChange={event => onPage(0, Number(event.target.value))}>
      {[25, 50, 100].map(value => <option key={value} value={value}>{value}</option>)}
    </select></label>
  </nav>;
}
export function Status({ row }) {
  const status = row.displayStatus || row.status;
  return <span className={`badge ${status === 'PAID' ? 'badge-success' : status === 'PARTIAL' ? 'badge-warning' : 'badge-danger'}`}>
    {statusLabels[status] || status}{row.overdue ? ` (${statusLabels[row.status]})` : ''}
  </span>;
}
export function Modal({ title, onClose, children }) {
  const ref = useRef(null);
  useEffect(() => { ref.current.showModal(); }, []);
  return <dialog ref={ref} className="detail-dialog" onCancel={onClose} aria-label={title}>
    <div className="dialog-heading"><h3>{title}</h3><button type="button" className="btn btn-secondary" onClick={onClose}>Đóng</button></div>
    {children}
  </dialog>;
}
export function FeeFilters({ filters, setFilters, onSubmit, loading, statistics = false }) {
  const { options, error } = useFeeOptions();
  const field = (name, label, input) => <div className="filter-item" key={name}><label htmlFor={`filter-${name}`}>{label}</label>{input}</div>;
  const change = e => setFilters(prev => ({ ...prev, [e.target.name]: e.target.value }));
  const select = (name, label, rows) => field(name, label, <select id={`filter-${name}`} name={name} value={filters[name] || ''} onChange={change}>
    <option value="">Tất cả</option>{rows.map(row => <option key={row.id} value={row.id}>{row.code ? `${row.code} - ` : ''}{row.name}</option>)}
  </select>);
  return <><form className="filter-bar" onSubmit={onSubmit}>
    {select('householdId', 'Hộ gia đình', options.households)}
    {select('campaignId', 'Đợt thu', options.campaigns)}
    {select('feeTypeId', 'Khoản thu', options.feeTypes)}
    {field('category', 'Nhóm khoản thu', <select id="filter-category" name="category" value={filters.category || 'ALL'} onChange={change}>
      <option value="ALL">Tất cả</option><option value="MANDATORY">Bắt buộc</option><option value="VOLUNTARY">Tự nguyện</option>
    </select>)}
    {field('status', 'Tình trạng', <select id="filter-status" name="status" value={filters.status || 'ALL'} onChange={change}>
      <option value="ALL">Tất cả</option>{Object.entries(statusLabels).map(([v, label]) => <option key={v} value={v}>{label}</option>)}
    </select>)}
    {['fromDate', 'toDate'].map((name, i) => field(name, i ? 'Đến ngày (kỳ thu)' : 'Từ ngày (kỳ thu)', <input id={`filter-${name}`} name={name} type="date" required={statistics} min="1900-01-01" max="9998-12-31" value={filters[name] || ''} onChange={change} />))}
    {field('keyword', 'Từ khóa', <input id="filter-keyword" name="keyword" maxLength="100" value={filters.keyword || ''} onChange={change} placeholder="Mã hộ, căn hộ, tên chủ hộ..." />)}
    {statistics && field('groupBy', 'Tiêu chí thống kê', <select id="filter-groupBy" name="groupBy" value={filters.groupBy || 'FEE'} onChange={change}>
      <option value="FEE">Theo loại phí</option><option value="TIME">Theo thời gian</option><option value="STATUS">Theo trạng thái</option>
    </select>)}
    <button className="btn btn-primary" disabled={loading}>{loading ? 'Đang tải...' : statistics ? 'Thống kê' : 'Lọc danh sách'}</button>
    <button className="btn btn-secondary" type="button" onClick={() => { const defaults = statistics ? statisticsDefaults() : {}; setFilters(defaults); onSubmit(null, defaults); }} disabled={loading}>Đặt lại</button>
  </form>{error && <p role="alert" className="alert alert-error">{error}</p>}
    <p className="helper-text">Khoảng ngày chọn các kỳ thu theo tháng nằm trong khoảng; số tiền đã thu là lũy kế của các kỳ đó. Khoản tự nguyện chưa đóng không phải công nợ.</p>
  </>;
}
export function Summary({ data = {} }) {
  const cards = [
    ['Phải thu bắt buộc', money(data.totalDue)], ['Đã thu bắt buộc', money(data.totalPaid)],
    ['Công nợ bắt buộc', money(data.mandatoryRemaining)], ['Đã thu tự nguyện', money(data.voluntaryPaid)],
  ];
  return <><div className="stats-grid">{cards.map(([label, value]) => <div className="stat-card" key={label}><div className="stat-label">{label}</div><div className="stat-value">{value}</div></div>)}</div>
    <p className="helper-text">Tỷ lệ thu phí bắt buộc: {data.completionRate || 0}% · Đã đủ: {data.paidCount || 0} · Một phần: {data.partialCount || 0} · Chưa đóng: {data.unpaidCount || 0}. Trong đó quá hạn: {data.overdueCount || 0} khoản.</p>
  </>;
}
export function FeeTable({ rows, onDetail }) {
  return <div className="table-wrapper"><table className="data-table"><thead><tr>
    <th>Căn hộ / Hộ</th><th>Khoản thu / Kỳ</th><th>Nhóm</th><th>Phải đóng / Mục tiêu</th><th>Đã đóng</th><th>Còn lại</th><th>Hạn đóng</th><th>Trạng thái</th><th>Chi tiết</th>
  </tr></thead><tbody>{rows.length === 0 ? <tr><td colSpan="9" className="empty-state">Không có khoản phải thu phù hợp.</td></tr> : rows.map(row => <tr key={row.id}>
    <td>{row.apartmentCode} / {row.householdCode}<small>{row.ownerName}</small></td>
    <td>{row.campaignName}<small>{row.billingMonth}/{row.billingYear}</small></td>
    <td>{row.category === 'MANDATORY' ? 'Bắt buộc' : 'Tự nguyện'}</td>
    <td className="text-right">{money(row.amountDue)}</td><td className="text-right">{money(row.amountPaid)}</td>
    <td className="text-right">{row.category === 'VOLUNTARY' ? 'Không tính nợ' : money(row.amountRemaining)}</td>
    <td>{row.dueDate}</td><td><Status row={row} /></td><td><button className="btn btn-secondary" onClick={() => onDetail(row.id)}>Xem</button></td>
  </tr>)}</tbody></table></div>;
}
export function PaymentTable({ rows, onDetail }) {
  return <div className="table-wrapper"><table className="data-table"><thead><tr><th>Mã GD</th><th>Hộ / Căn hộ</th><th>Khoản thu</th><th>Số tiền</th><th>Ngày thanh toán</th><th>Phương thức</th><th>Chi tiết</th></tr></thead>
    <tbody>{!rows.length ? <tr><td colSpan="7" className="empty-state">Không có giao dịch phù hợp.</td></tr> : rows.map(p => <tr key={p.id}>
      <td>GD{p.id}</td><td>{p.householdCode || p.ownerName} / {p.apartmentCode}</td><td>{p.campaignName}</td><td className="text-right">{money(p.amount)}</td>
      <td>{String(p.paymentDate).replace('T', ' ').slice(0, 19)}</td><td>{p.paymentMethod === 'BANK_TRANSFER' ? 'Chuyển khoản' : 'Tiền mặt'}</td>
      <td>{onDetail ? <button className="btn btn-secondary" onClick={() => onDetail(p.id)}>Xem</button> : <Link to={`/payments?paymentId=${p.id}`}>Xem giao dịch</Link>}</td>
    </tr>)}</tbody></table></div>;
}
export function PaymentInfo({ data }) {
  return <dl className="detail-grid">{[
    ['Mã giao dịch', `GD${data.id}`], ['Hộ gia đình', `${data.householdCode} - ${data.ownerName}`],
    ['Căn hộ', data.apartmentCode], ['Khoản thu', data.campaignName], ['Số tiền', money(data.amount)],
    ['Ngày thanh toán', String(data.paymentDate).replace('T', ' ')], ['Phương thức', data.paymentMethod === 'CASH' ? 'Tiền mặt' : 'Chuyển khoản'],
    ['Người nộp', data.payerName], ['Người ghi nhận', data.collectorName], ['Ghi chú', data.note],
  ].map(([key, value]) => <div key={key}><dt>{key}</dt><dd>{value || 'Chưa cung cấp'}</dd></div>)}</dl>;
}
export function CollectionChart({ groups }) {
  const max = Math.max(1, ...groups.map(g => Number(g.totalDue) + Number(g.voluntaryPaid)));
  return <div className="collection-chart" aria-label="Biểu đồ số tiền thu theo nhóm">{groups.map(g => <div className="chart-row" key={g.key}>
    <div>{groupLabel(g.label)}</div>
    <div className="chart-track" title={`Đã thu bắt buộc: ${money(g.totalPaid)}; tự nguyện: ${money(g.voluntaryPaid)}`}>
      <span className="chart-paid" style={{ width: `${100 * Number(g.totalPaid) / max}%` }} /><span className="chart-voluntary" style={{ width: `${100 * Number(g.voluntaryPaid) / max}%` }} />
    </div><span>{money(Number(g.totalPaid) + Number(g.voluntaryPaid))}</span>
  </div>)}<p className="helper-text">Xanh dương: đã thu bắt buộc. Xanh lá: đã thu tự nguyện.</p></div>;
}
