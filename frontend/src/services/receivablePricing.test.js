import test from 'node:test';
import assert from 'node:assert/strict';
import { amountPreview, normalizedQuantity, openReceivableCampaigns, suggestedQuantity } from './receivablePricing.js';

test('full campaign rows supply the tariff and exclude voluntary and closed campaigns', () => {
  const row = { id: 2, status: 'OPEN', category: 'MANDATORY', campaign_name: 'Phí tháng 11', feeName: 'Dịch vụ', billing_month: 11, billing_year: 2026, unitPrice: '7000.00', unit: 'm2' };
  const choices = openReceivableCampaigns([row, { ...row, status: 'CLOSED' }, { ...row, category: 'VOLUNTARY' }]);
  assert.deepEqual(choices, [{ id: 2, campaignName: 'Phí tháng 11', feeName: 'Dịch vụ', billingMonth: 11, billingYear: 2026, unitPrice: 7000, unit: 'm2' }]);
  assert.equal(amountPreview(choices[0], '75,5'), 528500);
  assert.equal(normalizedQuantity('75,50'), '75.50');
});

test('honours saved rates and falls back to catalogue pricing for legacy campaigns', () => {
  const row = { id: 1, status: 'OPEN', category: 'MANDATORY', unit_price: '1000.00', unit: 'ho', rate_price: null, rate_unit: null };
  const [legacy, saved] = openReceivableCampaigns([row, { ...row, id: 2, rate_price: '70000.00', rate_unit: 'xe_may' }]);
  assert.equal(amountPreview(legacy, '3'), 3000);
  assert.equal(amountPreview(saved, '2'), 140000);
  assert.equal(amountPreview(saved, '1,5'), null);
  assert.equal(amountPreview(saved, '1,2.3'), null);
});

test('suggests only the selected unit for the household', () => {
  const household = { area: '75.50', vehicleCount: 3, motorbikeCount: 2, carCount: 1 };
  assert.equal(suggestedQuantity('m2', household), '75.50');
  assert.equal(suggestedQuantity('xe_may', household), '2');
  assert.equal(suggestedQuantity('o_to', household), '1');
  assert.equal(suggestedQuantity('xe', household), '3');
  assert.equal(suggestedQuantity('ho', household), '1');
  assert.equal(suggestedQuantity('ho', null), '');
  assert.equal(suggestedQuantity('hoa_don', household), '');
  assert.equal(suggestedQuantity('xe', { vehicleCount: 0 }), '');
});

test('uses unit price times entered quantity and rounds half up', () => {
  assert.equal(amountPreview({ unit: 'm2', unitPrice: '7000.00' }, '75.50'), 528500);
  assert.equal(amountPreview({ unit: 'm2', unitPrice: '2.01' }, '0.50'), 1.01);
  assert.equal(amountPreview({ unit: 'xe_may', unitPrice: 70000 }, '2'), 140000);
  assert.equal(amountPreview({ unit: 'ho', unitPrice: 1000 }, '1'), 1000);
});

test('no misleading preview for invoices, invalid or overflowing input', () => {
  for (const input of ['', '0', '-1', '1.5', '1.001', 'abc', '99999999']) {
    assert.equal(amountPreview({ unit: 'o_to', unitPrice: 1200000 }, input), null);
  }
  assert.equal(amountPreview({ unit: 'hoa_don', unitPrice: 0 }, '1'), null);
  assert.equal(amountPreview({ unit: 'm2', unitPrice: 7000 }, '1.123'), null);
  assert.equal(amountPreview(null, '1'), null);
});