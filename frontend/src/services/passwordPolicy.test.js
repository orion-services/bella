import test from 'node:test';
import assert from 'node:assert/strict';

import { passwordRules } from './passwordPolicy.js';

const t = (key) => key;

test('accepts a password that matches the Orion Users policy', () => {
  const rules = passwordRules(t);
  const password = 'Abcdefg!';
  for (const rule of rules) {
    assert.equal(rule(password), true);
  }
});

test('does not require a digit', () => {
  const rules = passwordRules(t);
  assert.equal(rules.every((rule) => rule('Abcdefg!') === true), true);
});

test('rejects a password without a lowercase letter', () => {
  const rules = passwordRules(t);
  const results = rules.map((rule) => rule('ABCDEFG!'));
  assert.ok(results.includes('validation.passwordLower'));
});

test('rejects a short password', () => {
  const rules = passwordRules(t);
  const results = rules.map((rule) => rule('Ab!'));
  assert.ok(results.includes('validation.passwordMin'));
});
