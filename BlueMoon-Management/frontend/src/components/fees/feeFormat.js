export const money = value => `${new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 2 }).format(Number(value || 0))} đ`;
export const statusLabels = { PAID: 'Đã thanh toán', PARTIAL: 'Thanh toán một phần', UNPAID: 'Chưa thanh toán', OVERDUE: 'Quá hạn' };
export const localToday = () => new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Ho_Chi_Minh' }).format(new Date());
export const statisticsDefaults = () => {
  const year = localToday().slice(0, 4);
  return { fromDate: `${year}-01-01`, toDate: `${year}-12-31`, groupBy: 'FEE' };
};
export const cleanParams = filters => Object.fromEntries(Object.entries(filters).filter(([, value]) => value !== '' && value != null));
export const groupLabel = label => label.replace('MANDATORY', 'Bắt buộc').replace('VOLUNTARY', 'Tự nguyện').replace(/UNPAID|PARTIAL|PAID|OVERDUE/g, value => statusLabels[value]);
