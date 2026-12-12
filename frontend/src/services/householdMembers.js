export function getHouseholdMembers(residents, householdId) {
  if (householdId == null || householdId === '') return [];
  return residents
    .filter(resident => String(resident.household_id) === String(householdId))
    .sort((left, right) => {
      const ownerOrder = Number(right.relation_to_owner === 'Chủ hộ') - Number(left.relation_to_owner === 'Chủ hộ');
      return ownerOrder || (left.full_name || '').localeCompare(right.full_name || '', 'vi');
    });
}

export function groupHouseholdMembers(households, residents) {
  return households.map(household => ({ ...household, members: getHouseholdMembers(residents, household.id) }));
}