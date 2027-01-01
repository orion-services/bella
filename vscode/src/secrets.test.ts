import test from 'node:test';
import assert from 'node:assert/strict';

import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { isGitIgnored, isSecretPath } = require('../out/secrets.js');

test('blocks common secret files', () => {
  assert.equal(isSecretPath('.env'), true);
  assert.equal(isSecretPath('app/.env.local'), true);
  assert.equal(isSecretPath('certs/server.key'), true);
  assert.equal(isSecretPath('id_rsa'), true);
  assert.equal(isSecretPath('src/App.vue'), false);
});

test('honors simple gitignore entries', () => {
  const ignore = '# comment\n.env\nsecrets/\n*.pem\n';
  assert.equal(isGitIgnored('.env', ignore), true);
  assert.equal(isGitIgnored('secrets/token.txt', ignore), true);
  assert.equal(isGitIgnored('keys/prod.pem', ignore), true);
  assert.equal(isGitIgnored('src/main.js', ignore), false);
});
