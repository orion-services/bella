import { createI18n } from 'vue-i18n';
import { browserLocale, isSupportedLocale } from './locale';
import { messages } from './messages';

const STORAGE_KEY = 'bella-locale';

function storedLocale() {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (isSupportedLocale(saved)) {
      return saved;
    }
  } catch {
    // Private mode can block localStorage.
  }
  return browserLocale(typeof navigator !== 'undefined' ? navigator.language : 'en');
}

const locale = storedLocale();

export const i18n = createI18n({
  legacy: true,
  locale,
  fallbackLocale: 'en',
  messages
});

/**
 * Switches the interface language and remembers the choice.
 *
 * @param {'pt' | 'en' | 'es'} next
 */
export function setLocale(next) {
  if (!isSupportedLocale(next)) {
    return;
  }
  i18n.global.locale = next;
  try {
    localStorage.setItem(STORAGE_KEY, next);
  } catch {
    // Ignore storage failures.
  }
}
