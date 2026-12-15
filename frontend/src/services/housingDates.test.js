import test from 'node:test';
import assert from 'node:assert/strict';
import { dateText, normalizeHousingDates } from './housingDates.js';

test('editing only a household phone submits an unchanged date in YYYY-MM-DD format', () => {
  const household = { id: 1, owner_name: 'Nguyễn Văn An', phone: '0901234561', move_in_date: '2024-01-15T00:00:00.000Z', status: 'ACTIVE' };
  const form = normalizeHousingDates('households', household);
  form.phone = '0901234562';
  const payload = normalizeHousingDates('households', form);

  assert.deepEqual(payload, { ...household, phone: '0901234562', move_in_date: '2024-01-15' });
  assert.equal(household.move_in_date, '2024-01-15T00:00:00.000Z');
  assert.equal(household.phone, '0901234561');
});

test('normalizes a household date at submission even if the date input was never changed', () => {
  const form = { household_code: 'HK001', move_in_date: '2024-01-15T00:00:00+07:00', status: 'MOVED_OUT' };
  assert.deepEqual(normalizeHousingDates('households', form), { ...form, move_in_date: '2024-01-15' });
});

test('editing resident details also normalizes an untouched birth date', () => {
  const resident = { full_name: 'Nguyễn Văn An', date_of_birth: '1990-02-28T00:00:00.000Z', phone: '0901234562' };
  assert.deepEqual(normalizeHousingDates('residents', resident), { ...resident, date_of_birth: '1990-02-28' });
});

test('preserves date-only values, leap days and dates chosen by the user', () => {
  for (const moveInDate of ['2024-01-15', '2024-02-29', '2026-12-12']) {
    const form = { move_in_date: moveInDate };
    assert.deepEqual(normalizeHousingDates('households', form), form);
  }
});

test('does not shift calendar dates through UTC conversion', () => {
  assert.equal(dateText('2024-01-15T00:00:00+07:00'), '2024-01-15');
  assert.equal(dateText('2024-01-15T23:00:00-05:00'), '2024-01-15');
});

test('missing dates stay empty rather than becoming today or a fabricated valid date', () => {
  for (const moveInDate of ['', null, undefined]) {
    assert.equal(normalizeHousingDates('households', { move_in_date: moveInDate }).move_in_date, '');
  }
  assert.equal(dateText(null), '');
  assert.equal(dateText(undefined), '');
});

test('does not add date fields or change other resources and metadata', () => {
  const apartment = { apartment_code: 'P101', created_at: '2026-12-12T10:30:00Z', floor: 1 };
  assert.deepEqual(normalizeHousingDates('apartments', apartment), apartment);
  assert.deepEqual(normalizeHousingDates('households', { phone: '0901234561' }), { phone: '0901234561' });
});