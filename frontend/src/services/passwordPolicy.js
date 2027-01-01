/**
 * Password rules shared by sign-in and registration.
 * Keep in sync with Orion Users: at least 8 characters, including an uppercase
 * letter, a lowercase letter and a special character. A digit is not required.
 *
 * @param {(key: string) => string} t vue-i18n translator
 * @returns {Array<(value: string) => true | string>}
 */
export function passwordRules(t) {
  return [
    (v) => !!v || t('validation.passwordRequired'),
    (v) => !v || v.length >= 8 || t('validation.passwordMin'),
    (v) => !v || /[A-Z]/.test(v) || t('validation.passwordUpper'),
    (v) => !v || /[a-z]/.test(v) || t('validation.passwordLower'),
    (v) => !v || /[^A-Za-z0-9]/.test(v) || t('validation.passwordSpecial')
  ];
}
