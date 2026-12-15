import { useState } from 'react';
import feeService from '../../services/feeService';
import { downloadFile } from '../../services/exportExcel';
import { paymentMethodLabels } from '../../services/payments';

import { money, number, userMessage } from '../../utils/display';
import { useResource } from '../../hooks/useResource';
import { Button, PageHeader, Field, Options, Form, Details } from '../../components/ui/Controls';
import { Modal } from '../../components/ui/Dialog';
import { LoadState, Alert } from '../../components/ui/Feedback';
import DataTable from '../../components/ui/DataTable';
import './fees.css';
const initialFilters = {
  keyword: '',
  fromDate: '',
  toDate: '',
  paymentMethod: 'ALL',
  campaignId: '',
  householdId: '',
};
const parameters = (filters) =>
  Object.fromEntries(Object.entries(filters).filter(([, value]) => value !== ''));

const method = (r) => paymentMethodLabels[r.paymentMethod] || r.paymentMethod;
const payer = (r) => (r.payerName?.trim() ? r.payerName : 'Chưa ghi nhận');
const timestamp = (r) => new Date(r.paymentDate).toLocaleString('vi-VN');
export default function PaymentHistory() {
  const [filters, setFilters] = useState(initialFilters);
  const [exporting, setExporting] = useState(false);
  const [error, setError] = useState('');
  const [item, show] = useState(null);
  const state = useResource(
    async (query) =>
      (await feeService.paymentHistory(parameters(query))).data.data || {
        items: [],
        summary: {},
        limit: 1000,
      },
    initialFilters,
  );
  const { appliedFilters, data, loading } = state;
  function reset() {
    setFilters(initialFilters);
    state.load(initialFilters);
    setError('');
  }
  const bind = (name) => ({
    name,
    value: filters[name],
    onChange: (e) => setFilters({ ...filters, [name]: e.target.value }),
  });
  const exportHistory = async () => {
    setExporting(true);
    setError('');
    try {
      const response = await feeService.exportPayments(parameters(appliedFilters));
      downloadFile('lich-su-giao-dich.xlsx', response.data);
    } catch (err) {
      let message = 'Không thể xuất Excel giao dịch. Vui lòng thử lại.';
      if (err.response?.data instanceof Blob) {
        try {
          message = JSON.parse(await err.response.data.text()).message || message;
        } catch {
          /* Keep the fallback for non-JSON responses. */
        }
      } else message = err.response?.data?.message || message;
      setError(
        userMessage(
          { response: { data: { message } } },
          'Không thể xuất Excel giao dịch. Vui lòng thử lại.',
        ),
      );
    } finally {
      setExporting(false);
    }
  };

  const columns = [
    [
      'Mã GD',
      (r) => (
        <Button
          className="compact"
          variant="soft"
          label={'Chi tiết giao dịch ' + r.paymentId}
          onClick={() => show(r)}
        >
          #{r.paymentId}
        </Button>
      ),
      (r) => +r.paymentId,
    ],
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
    ['Chủ hộ hiện tại', 'ownerName'],
    ['Người nộp', payer],
    ['Đợt thu', 'campaignName'],
    ['Số tiền', (r) => money(r.paymentAmount), (r) => +r.paymentAmount, 'amount'],
    ['Phương thức', method],
    ['Ngày giờ', timestamp, 'paymentDate'],
  ];
  return (
    <div className="page ledger">
      <PageHeader
        title="Lịch sử giao dịch"
        subtitle="Người nộp được lưu tại thời điểm giao dịch, độc lập với chủ hộ hiện tại."
      >
        <Button
          icon="download"
          variant="primary"
          busy={exporting}
          disabled={loading || !data}
          onClick={exportHistory}
        >
          Xuất Excel
        </Button>
      </PageHeader>
      <Form
        className="card stack"
        onSubmit={() => {
          setError('');
          state.load(filters);
        }}
      >
        <div className="filters">
          <Field
            id="history-keyword"
            type="search"
            icon="search"
            label="Từ khóa"
            placeholder="Hộ, căn hộ, chủ hộ, người nộp, đợt thu…"
            {...bind('keyword')}
          />
          <Field label="Từ ngày" type="date" id="history-from" {...bind('fromDate')} />
          <Field label="Đến ngày" type="date" id="history-to" {...bind('toDate')} />
        </div>
        <div className="filters history-filters">
          <Field label="Phương thức" id="history-method" {...bind('paymentMethod')}>
            <option value="ALL">Tất cả</option>
            <Options items={paymentMethodLabels} />
          </Field>
          <Field label="Mã đợt thu" id="history-campaign" type="number" min="1" {...bind('campaignId')} />
          <Field label="Mã hộ" id="history-household" type="number" min="1" {...bind('householdId')} />
          <div className="actions">
            <Button icon="filter" variant="primary" type="submit" busy={loading} disabled={exporting}>
              Lọc
            </Button>
            <Button disabled={exporting} onClick={reset}>
              Đặt lại
            </Button>
          </div>
        </div>
        <small>
          Excel gồm toàn bộ giao dịch theo bộ lọc đã áp dụng.{' '}
          {JSON.stringify(filters) !== JSON.stringify(appliedFilters) &&
            'Bạn có thay đổi bộ lọc chưa áp dụng.'}
        </small>
      </Form>
      <Alert>{error}</Alert>
      <LoadState state={state} />
      {data && (
        <>
          <div className="between">
            <h2>
              {number(data.summary.transactionCount || 0)} giao dịch · {money(data.summary.totalAmount)}
            </h2>
            <small>Chọn mã giao dịch để xem người ghi nhận và ghi chú.</small>
          </div>
          {Number(data.summary.transactionCount) > data.items.length && (
            <Alert tone="info">
              Đang hiển thị {data.items.length} giao dịch gần nhất. Xuất Excel để xem đầy đủ.
            </Alert>
          )}
          <DataTable
            key={JSON.stringify(appliedFilters)}
            title="Danh sách giao dịch"
            columns={columns}
            rowKey="paymentId"
            rows={data.items}
            reset={appliedFilters !== initialFilters ? reset : null}
          />
        </>
      )}
      {item && (
        <Modal title={'Giao dịch #' + item.paymentId} onClose={() => show(null)}>
          <Details
            items={{
              'Ngày giờ': timestamp(item),
              'Đợt thu': item.campaignName,
              'Hộ / Căn hộ': item.householdCode + ' / ' + item.apartmentCode,
              'Chủ hộ hiện tại': item.ownerName,
              'Người nộp / chuyển tiền': payer(item),
              'Số tiền': money(item.paymentAmount),
              'Phương thức': method(item),
              'Người ghi nhận': item.createdByUsername || 'N/A',
              'Ghi chú': item.note,
            }}
          />
        </Modal>
      )}
    </div>
  );
}
