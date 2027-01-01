<template>
  <v-card class="mt-4">
    <v-card-title class="text-h6">
      {{ $t('twoFactor.title') }}
    </v-card-title>
    <v-card-text>
      <p>{{ $t('twoFactor.prompt') }}</p>
      <v-text-field
        v-model="code"
        :label="$t('twoFactor.code')"
        required
        prepend-inner-icon="mdi-shield-lock"
        maxlength="6"
        autocomplete="one-time-code"
        inputmode="numeric"
        @keyup.enter="validate"
      ></v-text-field>

      <v-alert v-if="error" type="error" class="mt-4">
        {{ error }}
      </v-alert>

      <v-btn
        :disabled="!code || code.length !== 6 || loading"
        :loading="loading"
        color="primary"
        block
        class="mt-4"
        @click="validate"
      >
        {{ $t('twoFactor.validate') }}
      </v-btn>
      <v-btn
        text
        block
        class="mt-2"
        @click="$emit('cancel')"
      >
        {{ $t('twoFactor.cancel') }}
      </v-btn>
    </v-card-text>
  </v-card>
</template>

<script>
import { orionUsersService, extractOrionErrorMessage, isEmailNotValidatedError, isRateLimitedError } from '../services/orionUsers';

export default {
  name: 'TwoFactorAuth',
  props: {
    challengeToken: {
      type: String,
      required: true
    },
    social: {
      type: Boolean,
      default: false
    }
  },
  emits: ['authenticated', 'cancel', 'pending-email'],
  data() {
    return {
      code: '',
      loading: false,
      error: null
    };
  },
  methods: {
    async validate() {
      if (this.code.length !== 6) {
        this.error = this.$t('twoFactor.digits');
        return;
      }

      this.loading = true;
      this.error = null;

      try {
        const response = this.social
          ? await orionUsersService.loginWithGoogle2FA(this.challengeToken, this.code)
          : await orionUsersService.loginWith2FA(this.challengeToken, this.code);

        if (response.authentication && response.authentication.token) {
          this.$emit('authenticated', response.authentication);
        } else {
          this.error = this.$t('twoFactor.invalidCode');
        }
      } catch (error) {
        console.error('Erro ao validar 2FA:', error);
        if (isEmailNotValidatedError(error)) {
          this.$emit('pending-email');
          return;
        }
        if (isRateLimitedError(error)) {
          this.error = this.$t('auth.tooManyAttempts');
          return;
        }
        this.error = extractOrionErrorMessage(error) || this.$t('twoFactor.invalidCode');
      } finally {
        this.loading = false;
      }
    }
  }
};
</script>

