import test from 'node:test';
import assert from 'node:assert/strict';

import { browserLocale, dateLocale, htmlLang, isSupportedLocale } from './locale.js';

test('uses Portuguese when the browser language is Portuguese', () => {
  assert.equal(browserLocale('pt-BR'), 'pt');
  assert.equal(browserLocale('pt-PT'), 'pt');
  assert.equal(browserLocale('PT'), 'pt');
});

test('uses Spanish when the browser language is Spanish', () => {
  assert.equal(browserLocale('es-ES'), 'es');
  assert.equal(browserLocale('es-MX'), 'es');
  assert.equal(browserLocale('ES'), 'es');
});

test('uses English for every other browser language', () => {
  assert.equal(browserLocale('en-US'), 'en');
  assert.equal(browserLocale('fr-FR'), 'en');
  assert.equal(browserLocale(''), 'en');
  assert.equal(browserLocale(undefined), 'en');
});

test('accepts only the locales the interface ships', () => {
  assert.equal(isSupportedLocale('pt'), true);
  assert.equal(isSupportedLocale('en'), true);
  assert.equal(isSupportedLocale('es'), true);
  assert.equal(isSupportedLocale('fr'), false);
});

test('maps the interface locale to the document language and date locale', () => {
  assert.equal(htmlLang('pt'), 'pt-BR');
  assert.equal(htmlLang('en'), 'en');
  assert.equal(htmlLang('es'), 'es');
  assert.equal(dateLocale('pt'), 'pt-BR');
  assert.equal(dateLocale('en'), 'en-US');
  assert.equal(dateLocale('es'), 'es');
});
