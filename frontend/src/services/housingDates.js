const dateFields = { households: ['move_in_date'], residents: ['date_of_birth'] };

// Keep calendar dates as strings; converting through Date/UTC can change the day.
export const dateText = value => String(value ?? '').slice(0, 10);

export function normalizeHousingDates(resource, value) {
  const form = { ...value };
  for (const key of dateFields[resource] || []) {
    if (Object.hasOwn(form, key)) form[key] = dateText(form[key]);
  }
  return form;
}