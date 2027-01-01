import test from 'node:test';
import assert from 'node:assert/strict';

import {
  canConfirmTwoFactorSettings,
  isTwoFactorEnabled,
  twoFactorSettingsFromUser,
  withoutTwoFactorSecrets
} from './twoFactor.js';

test('reads 2FA status from either Orion Users field name', () => {
  assert.equal(isTwoFactorEnabled({ using2FA: true }), true);
  assert.equal(isTwoFactorEnabled({ isUsing2FA: true }), true);
  assert.equal(isTwoFactorEnabled({ using2FA: false }), false);
  assert.equal(isTwoFactorEnabled(null), false);
});

test('loads the saved login requirements from the account', () => {
  assert.deepEqual(
    twoFactorSettingsFromUser({
      using2FA: true,
      require2FAForBasicLogin: true,
      require2FAForSocialLogin: false
    }),
    {
      enabled: true,
      require2FAForBasicLogin: true,
      require2FAForSocialLogin: false
    }
  );
});

test('drops the password hash and the TOTP secret before storing the account', () => {
  assert.deepEqual(
    withoutTwoFactorSecrets({
      email: 'ana@example.com',
      password: 'hash',
      secret2FA: 'SECRET',
      using2FA: true
    }),
    {
      email: 'ana@example.com',
      using2FA: true
    }
  );
});

test('accepts a current password or a 6-digit authenticator code', () => {
  assert.equal(canConfirmTwoFactorSettings('secret', ''), true);
  assert.equal(canConfirmTwoFactorSettings('', '123456'), true);
  assert.equal(canConfirmTwoFactorSettings('', '12345'), false);
  assert.equal(canConfirmTwoFactorSettings('  ', ''), false);
});
