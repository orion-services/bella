import test from 'node:test';
import assert from 'node:assert/strict';

import {
  unvalidatedEmailMessage,
  EMAIL_NOT_VALIDATED_KEY,
  isEmailNotValidatedError,
  pendingRegistration,
  isRateLimitedError
} from './orionUsers.js';

test('asks the user to validate the email when the account is still unconfirmed', () => {
  assert.equal(
    unvalidatedEmailMessage({ email: 'ana@example.com', emailValid: false }),
    EMAIL_NOT_VALIDATED_KEY
  );
});

test('allows login when the email is already validated', () => {
  assert.equal(unvalidatedEmailMessage({ emailValid: true }), null);
});

test('allows login when the payload does not say whether the email was validated', () => {
  assert.equal(unvalidatedEmailMessage({ email: 'ana@example.com' }), null);
  assert.equal(unvalidatedEmailMessage(null), null);
});

test('treats HTTP 403 from login as a pending email confirmation', () => {
  assert.equal(
    isEmailNotValidatedError({
      response: {
        status: 403,
        data: { violations: [{ message: 'Email not validated' }] }
      }
    }),
    true
  );
});

test('treats the Orion Users pending-email message as a pending confirmation', () => {
  assert.equal(
    isEmailNotValidatedError({
      response: {
        status: 400,
        data: { message: 'Email not validated' }
      }
    }),
    true
  );
});

test('does not treat a credentials error as a pending email confirmation', () => {
  assert.equal(
    isEmailNotValidatedError({
      response: {
        status: 401,
        data: { violations: [{ message: 'Invalid credentials' }] }
      }
    }),
    false
  );
  assert.equal(isEmailNotValidatedError(null), false);
});

test('treats createAuthenticate without a token as a pending registration', () => {
  assert.equal(
    pendingRegistration({
      authentication: {
        user: { email: 'ana@example.com', emailValid: false },
        token: null
      },
      message: 'Email not validated'
    }),
    true
  );
});

test('treats HTTP 429 as a rate-limited login attempt', () => {
  assert.equal(isRateLimitedError({ response: { status: 429 } }), true);
  assert.equal(isRateLimitedError({ response: { status: 401 } }), false);
});

test('does not treat a completed login as a pending registration', () => {
  assert.equal(
    pendingRegistration({
      authentication: {
        user: { email: 'ana@example.com', emailValid: true },
        token: 'jwt'
      }
    }),
    false
  );
  assert.equal(pendingRegistration(null), false);
});
