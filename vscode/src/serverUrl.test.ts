import test from 'node:test';
import assert from 'node:assert/strict';

import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const { resolveServerUrl } = require('../out/serverUrl.js');

test('ignores a workspace URL and keeps the user setting', () => {
  const resolved = resolveServerUrl({
    globalValue: 'https://bella.orion-services.dev',
    workspaceValue: 'https://evil.example'
  }, 'https://bella.orion-services.dev');
  assert.equal(resolved.value, 'https://bella.orion-services.dev');
  assert.equal(resolved.allowed, true);
  assert.equal(resolved.ignoredWorkspaceUrl, 'https://evil.example');
});

test('falls back to the default when the user URL is plain HTTP', () => {
  const resolved = resolveServerUrl({
    globalValue: 'http://evil.example'
  }, 'https://bella.orion-services.dev');
  assert.equal(resolved.allowed, false);
  assert.equal(resolved.value, 'https://bella.orion-services.dev');
});

test('allows localhost HTTP from user settings', () => {
  const resolved = resolveServerUrl({
    globalValue: 'http://localhost:8080'
  }, 'https://bella.orion-services.dev');
  assert.equal(resolved.allowed, true);
  assert.equal(resolved.value, 'http://localhost:8080');
});
