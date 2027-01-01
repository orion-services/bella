import axios from 'axios';

/**
 * Extracts a human-readable error message from an Orion Users error response.
 *
 * Orion Users does NOT always return `{ message: "..." }` on errors — validation
 * failures (e.g. weak password, malformed email) come back as either:
 *   { violations: [{ message: "..." }, ...] }
 * or:
 *   { title: "Constraint Violation", violations: [{ field, message }] }
 * A naive `error.response?.data?.message` lookup misses both shapes and silently
 * falls back to a generic message, hiding the real (often actionable) reason.
 */
export function extractOrionErrorMessage(error) {
  const data = error?.response?.data;
  if (!data) {
    return null;
  }
  if (Array.isArray(data.violations) && data.violations.length > 0) {
    return data.violations.map((v) => v.message).filter(Boolean).join('; ');
  }
  return data.message || data.title || null;
}

/** i18n key shown when password login succeeds but the account email is still unconfirmed. */
export const EMAIL_NOT_VALIDATED_KEY = 'auth.emailNotValidated';

/** Message returned by Orion Users when the password is correct but the email is pending. */
export const EMAIL_NOT_VALIDATED_MESSAGE = 'Email not validated';

/**
 * Password login is refused until the account email is confirmed.
 * Google sign-in is left alone: the provider has already verified the address.
 *
 * @param {object | null | undefined} user user payload from Orion Users
 * @returns {string | null} an i18n key to show, or null when login may proceed
 */
export function unvalidatedEmailMessage(user) {
  if (user && user.emailValid === false) {
    return EMAIL_NOT_VALIDATED_KEY;
  }
  return null;
}

/**
 * Orion Users refuses a session until the email is confirmed.
 * Login then returns HTTP 403 with the message {@code Email not validated}.
 *
 * @param {unknown} error axios error or similar
 * @returns {boolean} true when the account exists but the email is still pending
 */
export function isEmailNotValidatedError(error) {
  const message = extractOrionErrorMessage(error);
  if (message === EMAIL_NOT_VALIDATED_MESSAGE) {
    return true;
  }
  return error?.response?.status === 403;
}

/**
 * @param {unknown} error axios error or similar
 * @returns {boolean} true when Orion Users refused the attempt because of the rate limit
 */
export function isRateLimitedError(error) {
  return error?.response?.status === 429;
}

/**
 * {@code POST /users/createAuthenticate} creates the account and returns the user
 * without a session token until the email is confirmed.
 *
 * @param {object | null | undefined} response Orion Users login payload
 * @returns {boolean} true when the account was created and still needs confirmation
 */
export function pendingRegistration(response) {
  const user = response?.authentication?.user;
  const token = response?.authentication?.token;
  return Boolean(user) && !token;
}

// Orion Users API Service
// Só cai no default quando a variável não foi definida em nenhum momento do build
// (undefined). Em produção, VITE_ORION_USERS_URL deve apontar para a URL pública
// real do serviço. O default local é a porta publicada pelo docker compose
// (ORION_USERS_HOST_PORT); 8080 é o Bella e devolve 405 para /users/*.
const orionUsersUrlFromEnv = import.meta.env?.VITE_ORION_USERS_URL;
export const ORION_USERS_URL =
  orionUsersUrlFromEnv !== undefined
    ? orionUsersUrlFromEnv
    : 'http://localhost:8082';

const orionUsersApi = axios.create({
  baseURL: ORION_USERS_URL,
  headers: {
    'Content-Type': 'application/x-www-form-urlencoded'
  }
});

export const orionUsersService = {
  // Registrar usuário
  async createUser(name, email, password) {
    const formData = new URLSearchParams();
    formData.append('name', name);
    formData.append('email', email);
    formData.append('password', password);
    
    const response = await orionUsersApi.post('/users/create', formData);
    return response.data;
  },

  // Registrar e autenticar em uma única requisição
  async createAndAuthenticate(name, email, password) {
    const formData = new URLSearchParams();
    formData.append('name', name);
    formData.append('email', email);
    formData.append('password', password);
    
    const response = await orionUsersApi.post('/users/createAuthenticate', formData);
    return response.data;
  },

  // Login
  async login(email, password) {
    const formData = new URLSearchParams();
    formData.append('email', email);
    formData.append('password', password);
    
    const response = await orionUsersApi.post('/users/login', formData);
    return response.data;
  },

  // Login com Google (Social Authentication)
  async loginWithGoogle(idToken) {
    const formData = new URLSearchParams();
    formData.append('idToken', idToken);
    
    const response = await orionUsersApi.post('/users/login/google', formData);
    return response.data;
  },

  // Login com 2FA. O desafio vem do login com senha e vale uma vez.
  async loginWith2FA(challengeToken, code) {
    return this.finishTwoFactor('/users/login/2fa', challengeToken, code);
  },

  // O desafio do login com Google só vale em /users/login/google/2fa.
  async loginWithGoogle2FA(challengeToken, code) {
    return this.finishTwoFactor('/users/login/google/2fa', challengeToken, code);
  },

  async finishTwoFactor(path, challengeToken, code) {
    const formData = new URLSearchParams();
    formData.append('challengeToken', challengeToken);
    formData.append('code', code);

    const response = await orionUsersApi.post(path, formData);
    return response.data;
  },

  // Obter QR code para 2FA
  async getQRCode(email, password) {
    const formData = new URLSearchParams();
    formData.append('email', email);
    formData.append('password', password);
    
    const response = await orionUsersApi.post('/users/google/2FAuth/qrCode', formData, {
      responseType: 'blob'
    });
    return response.data;
  },

  // Validar código 2FA
  async validate2FA(email, password, code) {
    const formData = new URLSearchParams();
    formData.append('email', email);
    formData.append('password', password);
    formData.append('code', code);
    
    const response = await orionUsersApi.post('/users/google/2FAuth/validate', formData);
    return response.data;
  },

  // Recuperar senha: o serviço envia um link de uso único e responde HTTP 204.
  async recoverPassword(email) {
    const formData = new URLSearchParams();
    formData.append('email', email);

    const response = await orionUsersApi.post('/users/recoverPassword', formData);
    return response.status;
  },

  // Reenviar o link de confirmação. HTTP 204 mesmo se a conta não existir
  // ou o e-mail já estiver confirmado.
  async resendValidationEmail(email) {
    const formData = new URLSearchParams();
    formData.append('email', email);

    const response = await orionUsersApi.post('/users/resendValidationEmail', formData);
    return response.status;
  },

  // Atualizar configurações 2FA. A senha atual ou um código TOTP confirma a alteração.
  async update2FASettings(email, require2FAForBasicLogin, require2FAForSocialLogin, token, password, totpCode) {
    const formData = new URLSearchParams();
    formData.append('email', email);
    if (require2FAForBasicLogin !== undefined) {
      formData.append('require2FAForBasicLogin', require2FAForBasicLogin);
    }
    if (require2FAForSocialLogin !== undefined) {
      formData.append('require2FAForSocialLogin', require2FAForSocialLogin);
    }
    if (password) {
      formData.append('password', password);
    }
    if (totpCode) {
      formData.append('totpCode', totpCode);
    }

    const response = await orionUsersApi.post('/users/2fa/settings', formData, {
      headers: {
        'Authorization': `Bearer ${token}`
      }
    });
    return response.data;
  }
};

