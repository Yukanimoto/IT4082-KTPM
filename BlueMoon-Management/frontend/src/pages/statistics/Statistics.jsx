import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import reportService from '../../services/reportService';
import useFeeReport from '../../hooks/useFeeReport';
import { CollectionChart, FeeFilters, FeeTable, Pagination, Summary } from '../../components/fees/FeeComponents';
import { money, groupLabel, statisticsDefaults } from '../../components/fees/feeFormat';

export default function Statistics() {
  const navigate = useNavigate();
  const report = useFeeReport(reportService.getFeeStatistics, statisticsDefaults());
  const [selected, setSelected] = useState(null);
  const load = (event, values) => { setSelected(null); report.load(event, values); };
  const groups = report.data?.groups || [];
  const submit = (event, values = report.filters) => load(event, values);
  const selectGroup = group => { setSelected(group); report.drillDown(group?.key); };
  const rows = report.data?.details || [];
  return <div className="page-container"><div className="page-header"><div><h2>Thống kê các khoản thu</h2><p>Tổng hợp theo kỳ thu, loại phí hoặc tình trạng thanh toán.</p></div></div>
    <FeeFilters {...report} statistics onSubmit={submit} />
    {report.error && <p role="alert" className="alert alert-error">{report.error}</p>}
    {report.loading && <p role="status" className="empty-state">Đang tổng hợp số liệu...</p>}
    {report.data && <><Summary data={report.data.summary} />
      <section className="section-card"><h3 className="section-title">Kết quả theo nhóm</h3><CollectionChart groups={groups} />
        <div className="table-wrapper"><table className="data-table"><thead><tr><th>Nhóm thống kê</th><th>Phải thu bắt buộc</th><th>Đã thu bắt buộc</th><th>Công nợ</th><th>Đã thu tự nguyện</th><th>Tỷ lệ bắt buộc</th><th>Chi tiết</th></tr></thead>
          <tbody>{!groups.length ? <tr><td colSpan="7" className="empty-state">Không tìm thấy dữ liệu phù hợp.</td></tr> : groups.map(g => <tr key={g.key}>
            <td>{groupLabel(g.label)}</td><td>{money(g.totalDue)}</td><td>{money(g.totalPaid)}</td><td>{money(g.mandatoryRemaining)}</td><td>{money(g.voluntaryPaid)}</td><td>{g.completionRate}%</td><td><button className="btn btn-secondary" onClick={() => selectGroup(g)}>Xem các khoản thu</button></td>
          </tr>)}</tbody></table></div></section>
      <section className="section-card"><h3 className="section-title">Chi tiết khoản thu {selected && `- ${groupLabel(selected.label)}`}</h3>
        {selected && <button className="btn btn-secondary" onClick={() => selectGroup(null)}>Hiện tất cả kết quả</button>}
        <FeeTable rows={rows} onDetail={id => navigate(`/fees?recordId=${id}`)} />
        <Pagination data={report.data.pagination} onPage={report.pageTo} loading={report.loading} />
        <Link to="/fees">Mở chức năng quản lý thu phí</Link>
      </section></>}
  </div>;
}
