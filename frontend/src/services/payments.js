export const paymentMethodLabels = { CASH: 'Tiền mặt', BANK_TRANSFER: 'Chuyển khoản' };

export function paymentPayload(record, form, members) {
  const amount = Number(form.amount);
  if (!Number.isFinite(amount) || amount <= 0 || amount > Number(record.amountRemaining)) {
    throw new Error('Số tiền phải lớn hơn 0 và không vượt quá số tiền còn thiếu.');
  }
  if (!Object.hasOwn(paymentMethodLabels, form.paymentMethod)) throw new Error('Vui lòng chọn phương thức thanh toán.');
  const payload = { householdId: record.householdId, amount, paymentMethod: form.paymentMethod, note: form.note.trim() };
  if (form.payerResidentId) {
    const member = members.find(item => String(item.id) === String(form.payerResidentId));
    if (!member) throw new Error('Vui lòng chọn thành viên thuộc hộ gia đình này.');
    payload.payerResidentId = member.id;
  } else {
    payload.payerName = form.payerName.trim();
    if (!payload.payerName || payload.payerName.length > 100) throw new Error('Tên người nộp phải có từ 1 đến 100 ký tự.');
  }
  if (payload.note.length > 255) throw new Error('Ghi chú tối đa 255 ký tự.');
  return payload;
}