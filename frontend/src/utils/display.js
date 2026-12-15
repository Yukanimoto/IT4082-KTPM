const numberFormat = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 20 });
export const number = (value) =>
  value == null || value === '' || !Number.isFinite(Number(value)) ? '—' : numberFormat.format(value);
export const money = (value) => (number(value) === '—' ? '—' : `${number(value)} đ`);
export const rate = (value) => (number(value) === '—' ? '—' : `${number(value)}%`);
export const period = (row) =>
  row.billingMonth && row.billingYear ? `Tháng ${row.billingMonth}/${row.billingYear}` : '—';
export function date(value) {
  const iso = String(value ?? '').slice(0, 10);
  return /^\d{4}-\d{2}-\d{2}$/.test(iso) ? iso.split('-').reverse().join('/') : value || '—';
}
const stamp = new Intl.DateTimeFormat('vi-VN', {
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
});
export function dateTime(value) {
  if (!value || /^\d{4}-\d\d-\d\d$/.test(value)) return date(value);
  const time = new Date(value);
  if (!Number.isFinite(time.getTime())) return '—';
  const parts = Object.fromEntries(stamp.formatToParts(time).map((p) => [p.type, p.value]));
  return `${parts.hour}:${parts.minute} ${parts.day}/${parts.month}/${parts.year}`;
}
// Work in integer hundredths and decline incomplete data.
function cents(value) {
  const match = /^(\d+)(?:\.(\d{1,2})0*)?$/.exec(value);
  if (!match) return null;
  return BigInt(match[1]) * 100n + BigInt((match[2] ?? '').padEnd(2, '0'));
}
// Dashboard summaries may omit the percentage. Match ReportService's one-decimal HALF_UP.
export function campaignRate({ completionRate, totalDue, totalPaid }) {
  if (completionRate != null) return Number(completionRate);
  const due = cents(totalDue);
  const paid = cents(totalPaid);
  if (due == null || paid == null) return null;
  return due === 0n ? 0 : Number((paid * 1000n + due / 2n) / due) / 10;
}
export function sumMoney(rows, key) {
  let total = 0n;
  for (const row of rows) {
    const amount = cents(row[key]);
    if (amount == null) return null;
    total += amount;
  }
  return `${total / 100n}.${String(total % 100n).padStart(2, '0')}`;
}
export const fold = (text) =>
  String(text ?? '')
    .trim()
    .toLocaleLowerCase('vi')
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .replaceAll('đ', 'd');
const collator = new Intl.Collator('vi', { numeric: true });
export function sorted(rows, getValue, descending) {
  if (!getValue) return rows;
  return [...rows].sort((a, b) => {
    const x = getValue(a),
      y = getValue(b);
    return (
      (descending ? -1 : 1) *
      (typeof x === 'number' && typeof y === 'number' ? x - y : collator.compare(x ?? '', y ?? ''))
    );
  });
}
export function userMessage(err, fallback = 'Không thể lưu thay đổi. Vui lòng thử lại.') {
  const message = err?.response?.data?.message;
  if (err?.isAxiosError && !err.response) return 'Không thể kết nối đến hệ thống. Vui lòng thử lại sau.';
  return typeof message === 'string' &&
    message.length < 320 &&
    !/exception|stack trace|endpoint|backend|cors|<html|\bSQL|java\.|\bat \w+\.|jdbc|internal server error/i.test(
      message,
    )
    ? message || fallback
    : fallback;
}
export const statuses = {
  THUONG_TRU: 'Thường trú',
  TAM_TRU: 'Tạm trú',
  TAM_VANG: 'Tạm vắng',
  OCCUPIED: 'Đang sử dụng',
  VACANT: 'Còn trống',
  MAINTENANCE: 'Bảo trì',
  ACTIVE: 'Đang cư trú',
  MOVED_OUT: 'Đã chuyển đi',
  PAID: 'Đã nộp đủ',
  PARTIAL: 'Nộp một phần',
  UNPAID: 'Chưa nộp',
  MANDATORY: 'Bắt buộc',
  VOLUNTARY: 'Tự nguyện',
  OPEN: 'Đang mở',
  CLOSED: 'Đã đóng',
};
export const optionsFor = (keys) => Object.fromEntries(keys.map((k) => [k, statuses[k]]));
