import test from 'node:test';
import assert from 'node:assert/strict';

import { messages } from './messages.js';

function keysOf(value, prefix = '') {
  if (!value || typeof value !== 'object') {
    return [prefix];
  }
  return Object.entries(value).flatMap(([key, child]) => keysOf(child, prefix ? `${prefix}.${key}` : key));
}

test('ships the same interface strings in Portuguese, English, and Spanish', () => {
  const english = keysOf(messages.en).sort();
  assert.deepEqual(keysOf(messages.pt).sort(), english);
  assert.deepEqual(keysOf(messages.es).sort(), english);
});
