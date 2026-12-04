import assert from 'node:assert/strict';
import test from 'node:test';
import { formatINR } from '../src/services/currency.ts';

test('formats rupees using Indian digit grouping and paise', () => {
  assert.equal(formatINR(1234567.89), '₹12,34,567.89');
  assert.equal(formatINR(-42.5), '-₹42.50');
  assert.equal(formatINR(0), '₹0.00');
});
