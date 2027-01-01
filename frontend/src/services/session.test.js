import test from 'node:test';
import assert from 'node:assert/strict';

import { expiryFromJwt } from './session.js';

function jwtWithExp(exp) {
  const payload = Buffer.from(JSON.stringify({ exp })).toString('base64url');
  return `header.${payload}.sig`;
}

test('reads the expiry from an access token', () => {
  assert.equal(expiryFromJwt(jwtWithExp(1_800_000_000)), 1_800_000_000_000);
});

test('ignores a token without an expiry', () => {
  assert.equal(expiryFromJwt('not-a-jwt'), null);
  assert.equal(expiryFromJwt(jwtWithExp('soon')), null);
});
