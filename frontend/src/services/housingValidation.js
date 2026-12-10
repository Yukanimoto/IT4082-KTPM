export function filterHousing(items, keyword) {
  const query = keyword.trim().toLocaleLowerCase('vi');
  return items.filter(row => Object.values(row).some(value => String(value ?? '').toLocaleLowerCase('vi').includes(query)));
}