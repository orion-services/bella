import { t } from './i18n';

export class UnauthorizedError extends Error {
  constructor(message = t('error.invalidToken')) {
    super(message);
    this.name = 'UnauthorizedError';
  }
}

export class HttpError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'HttpError';
    this.status = status;
  }
}
