import { Link } from 'react-router-dom';
import { useResource } from '../../hooks/useResource';
import reportService from '../../services/reportService';
import { paymentMethodLabels } from '../../services/payments';
import { money, rate, period, dateTime, number, campaignRate } from '../../utils/display';
import { Button, Badge, PageHeader } from '../../components/ui/Controls';
import Icon from '../../components/ui/Icon';
import { LoadState } from '../../components/ui/Feedback';
import DataTable from '../../components/ui/DataTable';
import './dashboard.css';

function Meter({ value }) {
  return (
    <div className="meter" aria-hidden="true">
      <div style={{ width: Math.min(100, Math.max(0, Number(value) || 0)) + '%' }} />
    </div>
  );
}
function Metric({ name, icon, to, tone = '', value, children }) {
  return (
    <Link to={to} className={'card metric ' + tone}>
      <div className="row">
        <span className="tile">
          <Icon name={icon} size={20} />
        </span>
        {name}
      </div>
      <strong>{value}</strong>
      <div className="meta">{children}</div>
    </Link>
  );
}
function Summary({ data }) {
  const {
    apartments: a,
    residents: r,
    fees: f,
    collectionRate,
    occupancyRate,
    voluntaryContributions: v,
  } = data;
  return (
    <>
      <div className="stats">
        <Metric
          to="/housing/apartments"
          name="Căn hộ đang ở"
          value={
            <>
              {number(a.occupiedApartments)} <small>/ {number(a.totalApartments)} căn</small>
            </>
          }
          icon="building"
        >
          Lấp đầy {rate(occupancyRate)} · Trống {number(a.vacantApartments)}
          <Meter value={occupancyRate} />
        </Metric>
        <Metric
          to="/housing/residents"
          name="Tổng số cư dân"
          value={
            <>
              {number(r.totalResidents)} <small>· {number(r.totalHouseholds)} hộ</small>
            </>
          }
          icon="users"
          tone="violet"
        >
          Thường trú {number(r.thuongTruCount)}
          <br />
          Tạm trú {number(r.tamTruCount)} · Tạm vắng {number(r.tamVangCount)}
        </Metric>
        <Metric
          to="/fees/payments"
          name="Đã thu bắt buộc"
          value={money(f.totalAmountPaid)}
          icon="wallet"
          tone="success"
        >
          {rate(collectionRate)} / {money(f.totalAmountDue)}
          <Meter value={collectionRate} />
        </Metric>
        <Metric
          to="/fees/receivables"
          name="Công nợ còn lại"
          value={money(f.totalAmountRemaining)}
          icon="receipt"
          tone="warning"
        >
          Chưa nộp: {number(f.unpaidRecords)} phiếu
          <br />
          Nộp một phần: {number(f.partialRecords)} phiếu
        </Metric>
      </div>
      <div className="overview-panels">
        <section className="card stack">
          <div className="between">
            <h2>Tiến độ thu phí bắt buộc</h2>
            <Link to="/fees/receivables">
              Xem công nợ <Icon name="arrow" />
            </Link>
          </div>
          <div className="collection">
            <div
              className="donut"
              style={{ '--rate': Math.min(100, Math.max(0, +collectionRate || 0)) + '%' }}
            >
              <strong>{rate(collectionRate)}</strong>
            </div>
            <div className="legend">
              {[
                ['Phải thu', f.totalAmountDue],
                ['Đã thu', f.totalAmountPaid],
                ['Còn thiếu', f.totalAmountRemaining],
              ].map(([key, value]) => (
                <div key={key} className="between">
                  <span>{key}</span>
                  <b>{money(value)}</b>
                </div>
              ))}
            </div>
          </div>
        </section>
        <section className="card stack gifts">
          <div className="between">
            <h2>Đóng góp tự nguyện</h2>
            <span className="tile violet">
              <Icon name="heart" />
            </span>
          </div>
          <div>
            <strong>{money(v?.totalAmount)}</strong>
            <p>
              {number(v?.contributionCount)} lượt đóng
              {v?.completionRate != null && ` · Chiếm ${rate(v.completionRate)} tổng đã thu`}
            </p>
          </div>
          <div className="between">
            <small>Không bù trừ công nợ bắt buộc.</small>
            <Link to="/fees/voluntary">
              Chi tiết <Icon name="arrow" />
            </Link>
          </div>
        </section>
      </div>
    </>
  );
}
const campaigns = [
  [
    'Đợt thu',
    (r) => (
      <>
        {r.campaignName}
        <small>{period(r)}</small>
      </>
    ),
    'campaignName',
  ],
  ['Loại phí', (r) => <Badge status={r.category} />],
  ['Hộ đã nộp', (r) => number(r.paidHouseholds) + ' / ' + number(r.totalHouseholds)],
  ['Phải thu', (r) => money(r.totalDue), null, 'amount'],
  ['Đã thu', (r) => money(r.totalPaid), null, 'amount'],
  ['Còn thiếu', (r) => money(r.totalRemaining), null, 'amount'],
  [
    'Hoàn thành',
    (r) => {
      const value = campaignRate(r);
      return (
        <div>
          {rate(value)}
          {value != null && <Meter value={value} />}
        </div>
      );
    },
    campaignRate,
  ],
];
const payments = [
  ['Căn hộ', 'apartmentCode'],
  ['Chủ hộ', 'ownerName'],
  ['Khoản thu', 'campaignName'],
  ['Người nộp', 'payerName'],
  ['Phương thức', (p) => paymentMethodLabels[p.paymentMethod] || p.paymentMethod],
  ['Số tiền', (p) => money(p.amount), null, 'amount'],
  ['Thời gian', (p) => new Date(p.paymentDate).toLocaleString('vi-VN')],
];
export default function Dashboard() {
  const state = useResource(async () => (await reportService.getDashboardSummary()).data.data);
  const { data } = state;
  return (
    <div className="page">
      <PageHeader
        title="Tổng quan vận hành"
        subtitle={
          state.updated
            ? 'Cập nhật lúc ' + dateTime(state.updated)
            : 'Theo dõi cư dân và hoạt động thu phí.'
        }
      >
        <Button icon="refresh" onClick={state.retry} busy={state.loading}>
          Làm mới số liệu
        </Button>
        <Link className="btn primary" to="/fees/receivables">
          <Icon name="wallet" />
          Thu phí
        </Link>
      </PageHeader>
      <LoadState state={state} stats />
      {data && (
        <>
          <Summary data={data} />
          <DataTable
            title="Tiến độ theo đợt thu"
            rowKey="campaignId"
            columns={campaigns}
            rows={data.campaignSummaries || []}
          />
          <DataTable title="Giao dịch gần đây" columns={payments} rows={data.recentPayments || []}>
            <Link to="/fees/payments">
              Xem tất cả <Icon name="arrow" />
            </Link>
          </DataTable>
        </>
      )}
    </div>
  );
}
