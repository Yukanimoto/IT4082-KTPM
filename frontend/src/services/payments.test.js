import test from 'node:test';
import assert from 'node:assert/strict';
import { paymentPayload } from './payments.js';

const record = { id: 5, householdId: 10, ownerName: 'Trần Thị Bình', amountRemaining: '100.00' };
const members = [
  { id: 1, fullName: 'Trần Thị Bình', relationToOwner: 'Chủ hộ' },
  { id: 2, fullName: 'Nguyễn Văn An', relationToOwner: 'Con' },
];
const form = { amount: '40.50', paymentMethod: 'BANK_TRANSFER', payerResidentId: '2', payerName: record.ownerName, note: ' Nộp thay gia đình ' };

test('a family member pays the same household debt without sending the owner as payer', () => {
  assert.deepEqual(paymentPayload(record, form, members), {
    householdId: 10, amount: 40.5, paymentMethod: 'BANK_TRANSFER', payerResidentId: 2, note: 'Nộp thay gia đình',
  });
});

test('supports the head and full settlement with the same household accounting', () => {
  const payload = paymentPayload(record, { ...form, payerResidentId: '1', amount: '100', paymentMethod: 'CASH' }, members);
  assert.equal(payload.payerResidentId, 1);
  assert.equal(payload.householdId, 10);
  assert.equal(payload.amount, 100);
  assert.equal(payload.paymentMethod, 'CASH');
});

test('rejects a selected resident who is not in this household list', () => {
  assert.throws(() => paymentPayload(record, { ...form, payerResidentId: '999' }, members), /thuộc hộ gia đình/);
});

test('retains explicit payer-name entry for another person or a household without residents', () => {
  const payload = paymentPayload(record, { ...form, payerResidentId: '', payerName: '  Lê Thị Mai  ' }, []);
  assert.equal(payload.payerName, 'Lê Thị Mai');
  assert.equal(payload.householdId, 10);
  assert.equal(Object.hasOwn(payload, 'payerResidentId'), false);
});

test('rejects blank and oversized manual payer names', () => {
  for (const payerName of ['', '   ', 'A'.repeat(101)]) {
    assert.throws(() => paymentPayload(record, { ...form, payerResidentId: '', payerName }, members), /1 đến 100/);
  }
});

test('rejects nonpositive, invalid and excessive amounts', () => {
  for (const amount of ['', '0', '-1', '101', 'NaN', 'Infinity']) {
    assert.throws(() => paymentPayload(record, { ...form, amount }, members), /không vượt quá/);
  }
});

test('validates payment method and note size', () => {
  assert.throws(() => paymentPayload(record, { ...form, paymentMethod: '' }, members), /phương thức/);
  assert.throws(() => paymentPayload(record, { ...form, note: 'A'.repeat(256) }, members), /255/);
});

test('does not mutate the selected record, form or member data', () => {
  const before = structuredClone({ record, form, members });
  paymentPayload(record, form, members);
  assert.deepEqual({ record, form, members }, before);
});