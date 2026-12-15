import test from 'node:test';
import assert from 'node:assert/strict';
import { filterHousing } from './housingValidation.js';
test('search finds Vietnamese names ignoring case and surrounding spaces', () => {
  const rows = [{ id: 1, full_name: 'Nguyễn Văn An' }, { id: 2, full_name: 'Lê Bình' }];
  assert.deepEqual(filterHousing(rows, ' NGUYỄN '), [rows[0]]);
});
test('empty search returns all rows and handles null', () => {
  const rows = [{ id: 1, phone: null }];
  assert.deepEqual(filterHousing(rows, ''), rows);
  assert.deepEqual(filterHousing(rows, '090'), []);
});