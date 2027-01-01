import test from 'node:test';
import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { createPkcePair, userFromAccessToken } = require('../out/pkce.js');

test('creates an S256 challenge from the verifier', () => {
  const pair = createPkcePair();
  assert.ok(pair.verifier.length >= 43);
  const expected = createHash('sha256').update(pair.verifier).digest('base64url');
  assert.equal(pair.challenge, expected);
});

test('reads the user hash and email from the access token', () => {
  const payload = Buffer.from(JSON.stringify({
    email: 'ana@example.com',
    c_hash: 'hash-1',
    emailValid: true
  })).toString('base64url');
  const user = userFromAccessToken(`header.${payload}.sig`);
  assert.equal(user.id, 'hash-1');
  assert.equal(user.email, 'ana@example.com');
  assert.equal(user.emailValid, true);
});
