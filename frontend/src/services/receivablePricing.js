export const unitNames = { m2: 'm²', ho: 'hộ', xe: 'xe', xe_may: 'xe máy', o_to: 'ô tô' };

// The full campaign response includes tariff data even on servers whose
// mandatory-campaigns endpoint returns only the name and billing period.
export function openReceivableCampaigns(rows) {
  return rows.filter(row => row.status === 'OPEN' && row.category === 'MANDATORY').map(row => ({
    id: row.id,
    campaignName: row.campaign_name ?? row.campaignName,
    feeName: row.feeName ?? row.fee_name,
    billingMonth: row.billing_month ?? row.billingMonth,
    billingYear: row.billing_year ?? row.billingYear,
    unit: String(row.rate_unit ?? row.unit ?? '').trim().toLowerCase(),
    unitPrice: Number(row.rate_price ?? row.unitPrice ?? row.unit_price),
  }));
}

export function normalizedQuantity(value) {
  return String(value).trim().replace(',', '.');
}

export function suggestedQuantity(unit, household) {
  if (!household) return '';
  const fields = { m2: 'area', xe: 'vehicleCount', xe_may: 'motorbikeCount', o_to: 'carCount' };
  if (unit === 'ho') return '1';
  const value = household[fields[unit]];
  return Number(value) > 0 ? String(value) : '';
}

export function amountPreview(campaign, quantity) {
  if (!campaign || !Object.hasOwn(unitNames, campaign.unit)) return null;
  const units = normalizedQuantity(quantity);
  if (!/^\d+(?:\.\d{1,2})?$/.test(units) || Number(units) > 9999999999.99) return null;
  if (campaign.unit !== 'm2' && !Number.isInteger(Number(units))) return null;
  // Multiply hundredths first, then round half up just like the backend.
  const product = Math.round(Number(campaign.unitPrice) * 100) * Math.round(Number(units) * 100);
  const cents = Math.round(product / 100);
  return cents > 0 && cents <= 999999999999 ? cents / 100 : null;
}