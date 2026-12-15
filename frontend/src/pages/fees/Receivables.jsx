import { useState } from 'react';
import feeService from '../../services/feeService';
import PaymentForm from './PaymentForm';
import ReceivableEditor from './ReceivableEditor';
import { money, optionsFor, sumMoney } from '../../utils/display';
import { useResource } from '../../hooks/useResource';
import { Badge, Button, Field, Form, Options, PageHeader } from '../../components/ui/Controls';
import { LoadState } from '../../components/ui/Feedback';
import DataTable from '../../components/ui/DataTable';
import './fees.css';
const all = { keyword: '', status: 'ALL' };
const totals = [
  ['Phải thu', 'amountDue'],
  ['Đã nộp', 'amountPaid'],
  ['Còn thiếu', 'amountRemaining'],
];
export default function Receivables() {
  const [filters, setFilters] = useState(all);
  const [selected, select] = useState(null);
  const state = useResource(async (query) => (await feeService.receivables(query)).data.data || [], all);
  const blocked = state.loading || !!state.error;
  function reset(notice) {
    setFilters(all);
    state.load(all, notice);
  }
  const close = () => select(null);
  const columns = [
    [
      'Hộ / Căn hộ',
      (r) => (
        <>
          {r.householdCode}
          <small>{r.apartmentCode}</small>
        </>
      ),
      'householdCode',
    ],
    ['Chủ hộ', 'ownerName', 'ownerName'],
    ['Đợt thu', 'campaignName', 'campaignName'],
    ...totals.map(([label, key]) => [label, (r) => money(r[key]), (r) => +r[key], 'amount']),
    ['Trạng thái', (r) => <Badge status={r.status} />],
    [
      'Thao tác',
      (r) =>
        +r.amountRemaining > 0 ? (
          <Button className="compact" variant="soft" disabled={blocked} onClick={() => select(r)}>
            Thanh toán
          </Button>
        ) : null,
      null,
      'tight',
    ],
  ];
  return (
    <div className="page ledger">
      <PageHeader
        title="Công nợ và thanh toán"
        subtitle="Số tiền tổng hợp theo danh sách đã lọc, gồm tất cả các trang."
      >
        <Button icon="plus" variant="primary" disabled={blocked} onClick={() => select('new')}>
          Tạo khoản thu
        </Button>
      </PageHeader>
      <Form className="card filters" onSubmit={() => state.load(filters)}>
        <Field
          label="Từ khóa"
          type="search"
          icon="search"
          value={filters.keyword}
          onChange={(e) => setFilters({ ...filters, keyword: e.target.value })}
          placeholder="Mã hộ, căn hộ, chủ hộ…"
        />
        <Field
          label="Trạng thái"
          value={filters.status}
          onChange={(e) => setFilters({ ...filters, status: e.target.value })}
        >
          <option value="ALL">Tất cả</option>
          <Options items={optionsFor(['UNPAID', 'PARTIAL', 'PAID'])} />
        </Field>
        <div className="actions">
          <Button type="submit" variant="primary" icon="filter" busy={state.loading}>
            Lọc
          </Button>
          <Button onClick={() => reset()}>Đặt lại</Button>
        </div>
      </Form>
      <LoadState state={state} />
      {state.data && (
        <>
          <dl className="card balance-strip">
            {totals.map(([label, key]) => (
              <div key={key} className={key === 'amountRemaining' ? 'outstanding' : ''}>
                <dt>{label}</dt>
                <dd>{money(sumMoney(state.data, key))}</dd>
              </div>
            ))}
          </dl>
          <DataTable
            title="Danh sách công nợ"
            columns={columns}
            rows={state.data}
            key={JSON.stringify(state.appliedFilters)}
            reset={state.appliedFilters !== all ? () => reset() : null}
          />
        </>
      )}
      {selected === 'new' ? (
        <ReceivableEditor
          onClose={close}
          onCreated={(notice) => {
            close();
            reset(notice);
          }}
        />
      ) : (
        selected && (
          <PaymentForm
            record={selected}
            onCancel={close}
            onPaid={(notice) => {
              close();
              state.refresh(notice);
            }}
          />
        )
      )}
    </div>
  );
}
