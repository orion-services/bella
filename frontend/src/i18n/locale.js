export const SUPPORTED_LOCALES = ['pt', 'en', 'es'];

/**
 * Maps the browser language to one of the locales the interface ships.
 * Portuguese (pt, pt-BR, pt-PT) uses Portuguese. Spanish (es, es-ES, es-MX)
 * uses Spanish. Every other language uses English.
 *
 * @param {string | null | undefined} language BCP 47 tag, usually navigator.language
 * @returns {'pt' | 'en' | 'es'}
 */
export function browserLocale(language) {
  const tag = (language || 'en').toLowerCase();
  if (tag.startsWith('pt')) {
    return 'pt';
  }
  if (tag.startsWith('es')) {
    return 'es';
  }
  return 'en';
}

/**
 * @param {string | null | undefined} locale
 * @returns {locale is 'pt' | 'en' | 'es'}
 */
export function isSupportedLocale(locale) {
  return SUPPORTED_LOCALES.includes(locale);
}

/**
 * Value for the document lang attribute.
 *
 * @param {'pt' | 'en' | 'es'} locale
 * @returns {'pt-BR' | 'en' | 'es'}
 */
export function htmlLang(locale) {
  if (locale === 'pt') {
    return 'pt-BR';
  }
  if (locale === 'es') {
    return 'es';
  }
  return 'en';
}

/**
 * Locale used by Intl date formatting.
 *
 * @param {'pt' | 'en' | 'es'} locale
 * @returns {'pt-BR' | 'en-US' | 'es'}
 */
export function dateLocale(locale) {
  if (locale === 'pt') {
    return 'pt-BR';
  }
  if (locale === 'es') {
    return 'es';
  }
  return 'en-US';
}
