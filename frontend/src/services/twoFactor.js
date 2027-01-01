/**
 * Reads whether the stored Orion Users account already has 2FA enabled.
 * The API may send either `using2FA` or `isUsing2FA`.
 *
 * @param {object | null | undefined} user stored account payload
 * @returns {boolean}
 */
export function isTwoFactorEnabled(user) {
  return user?.using2FA === true || user?.isUsing2FA === true;
}

/**
 * Current login requirements stored on the account.
 *
 * @param {object | null | undefined} user stored account payload
 * @returns {{ enabled: boolean, require2FAForBasicLogin: boolean, require2FAForSocialLogin: boolean }}
 */
export function twoFactorSettingsFromUser(user) {
  return {
    enabled: isTwoFactorEnabled(user),
    require2FAForBasicLogin: user?.require2FAForBasicLogin === true,
    require2FAForSocialLogin: user?.require2FAForSocialLogin === true
  };
}

/**
 * Drops secrets that must not stay in localStorage.
 *
 * @param {object | null | undefined} user account payload from Orion Users
 * @returns {object | null | undefined}
 */
export function withoutTwoFactorSecrets(user) {
  if (!user || typeof user !== 'object') {
    return user;
  }
  const { password, secret2FA, ...safe } = user;
  return safe;
}

/**
 * True when the settings form has a current password or a 6-digit TOTP code.
 *
 * @param {string | null | undefined} password
 * @param {string | null | undefined} totpCode
 * @returns {boolean}
 */
export function canConfirmTwoFactorSettings(password, totpCode) {
  const hasPassword = Boolean(password && String(password).trim());
  const hasTotp = Boolean(totpCode && String(totpCode).trim().length === 6);
  return hasPassword || hasTotp;
}
