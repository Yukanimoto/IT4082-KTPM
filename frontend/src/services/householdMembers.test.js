import test from 'node:test';
import assert from 'node:assert/strict';
import { getHouseholdMembers, groupHouseholdMembers } from './householdMembers.js';

const residents = [
  { id: 1, household_id: 10, full_name: 'Nguyễn Văn An', relation_to_owner: 'Con' },
  { id: 2, household_id: 20, full_name: 'Nguyễn Văn An', relation_to_owner: 'Chủ hộ' },
  { id: 3, household_id: 10, full_name: 'Trần Thị Bình', relation_to_owner: 'Chủ hộ' },
];

test('groups by household ID, not by duplicate owner or resident names', () => {
  const households = [{ id: 10, owner_name: 'Trần Thị Bình' }, { id: 20, owner_name: 'Nguyễn Văn An' }];
  const groups = groupHouseholdMembers(households, residents);
  assert.equal(groups.length, 2);
  assert.deepEqual(groups[0].members.map(member => member.id), [3, 1]);
  assert.deepEqual(groups[1].members.map(member => member.id), [2]);
});

test('keeps households without registered residents visible', () => {
  assert.deepEqual(groupHouseholdMembers([{ id: 30, owner_name: 'Lê Văn Cường' }], residents), [
    { id: 30, owner_name: 'Lê Văn Cường', members: [] },
  ]);
});

test('accepts IDs from selects and does not mutate resident data', () => {
  const before = structuredClone(residents);
  assert.deepEqual(getHouseholdMembers(residents, '10').map(member => member.id), [3, 1]);
  assert.deepEqual(residents, before);
  assert.deepEqual(getHouseholdMembers(residents, null), []);
  assert.deepEqual(getHouseholdMembers(residents, ''), []);
});

test('reflects the new owner and keeps other families unchanged after reloading', () => {
  const updated = residents.map(member => member.household_id === 10
    ? { ...member, relation_to_owner: member.id === 1 ? 'Chủ hộ' : 'Khác' }
    : member);
  assert.deepEqual(getHouseholdMembers(updated, 10).map(member => member.id), [1, 3]);
  assert.deepEqual(getHouseholdMembers(updated, 20), [residents[1]]);
});