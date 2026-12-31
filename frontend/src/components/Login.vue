<template>
  <v-container class="fill-height" fluid>
    <v-row align="center" justify="center">
      <v-col cols="12" sm="8" md="6" lg="4">
        <v-card>
          <v-card-title class="text-h5 text-center pa-4">
            {{ $t('auth.loginTitle') }}
          </v-card-title>
          <v-card-text>
            <v-form ref="form" v-model="valid" lazy-validation @submit.prevent="login">
              <v-text-field
                v-model="email"
                :rules="emailRules"
                :label="$t('auth.email')"
                required
                prepend-inner-icon="mdi-email"
                type="email"
              ></v-text-field>

              <v-text-field
                v-model="password"
                :rules="passwordRules"
                :label="$t('auth.password')"
                required
                prepend-inner-icon="mdi-lock"
                :type="showPassword ? 'text' : 'password'"
                hide-details="auto"
                @keydown.enter.prevent="login"
              >
                <template #append-inner>
                  <v-btn
                    icon
                    variant="text"
                    size="small"
                    :aria-label="showPassword ? $t('auth.hidePassword') : $t('auth.showPassword')"
                    @click="showPassword = !showPassword"
                  >
                    <v-icon aria-hidden="true">{{ showPassword ? 'mdi-eye' : 'mdi-eye-off' }}</v-icon>
                  </v-btn>
                </template>
              </v-text-field>

              <div class="d-flex justify-end mt-1">
                <v-btn text to="/recover-password" class="px-0" density="compact">
                  {{ $t('auth.forgotPassword') }}
                </v-btn>
              </div>

              <div class="text-caption text-medium-emphasis px-1">
                {{ $t('auth.passwordHintLogin') }}
              </div>

              <v-alert v-if="error" type="error" class="mt-4">
                {{ error }}
              </v-alert>
              <v-btn
                v-if="pendingEmail"
                color="primary"
                variant="tonal"
                block
                class="mt-2"
                :to="{ path: '/confirm-email', query: { email } }"
              >
                {{ $t('auth.resendConfirmation') }}
              </v-btn>

              <v-btn
                type="submit"
                :disabled="!valid || loading"
                :loading="loading"
                color="primary"
                block
                class="mt-4"
              >
                {{ $t('auth.signIn') }}
              </v-btn>

              <template v-if="isGoogleEnabled">
                <v-divider class="my-4">{{ $t('auth.or') }}</v-divider>

                <v-btn
                  :disabled="loading || loadingGoogle"
                  :loading="loadingGoogle"
                  color="white"
                  variant="outlined"
                  block
                  @click="loginWithGoogle"
                >
                  <v-icon left>mdi-google</v-icon>
                  {{ $t('auth.signInWithGoogle') }}
                </v-btn>
                
                <!-- Debug message (remove in production) -->
                <v-alert v-if="!googleInitialized && isGoogleEnabled" type="info" density="compact" class="mt-2" variant="tonal">
                  <small>{{ $t('auth.googleInitializing', { status: googleScriptLoaded ? $t('auth.googleScriptLoaded') : $t('auth.googleWaitingScript') }) }}</small>
                </v-alert>
              </template>
            </v-form>
          </v-card-text>
          <v-card-actions>
            <v-spacer></v-spacer>
            <v-btn text to="/register">
              {{ $t('auth.noAccount') }}
            </v-btn>
          </v-card-actions>
        </v-card>

        <!-- Componente 2FA se necessário -->
        <TwoFactorAuth
          v-if="requires2FA"
          :email="email"
          @authenticated="handle2FAAuthenticated"
          @pending-email="handlePendingEmail"
          @cancel="requires2FA = false"
        />
      </v-col>
    </v-row>
  </v-container>
</template>

<script>
import { orionUsersService, extractOrionErrorMessage, unvalidatedEmailMessage, isEmailNotValidatedError } from '../services/orionUsers';
import { authService } from '../services/auth';
import { useAuthStore } from '../stores/auth';
import TwoFactorAuth from './TwoFactorAuth.vue';

export default {
  name: 'Login',
  components: {
    TwoFactorAuth
  },
  data() {
    // Debug: verify if environment variable is being loaded
    const rawClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID;
    const trimmedClientId = (rawClientId || '').trim();
    
    console.log('🔍 Debug Login Component:');
    console.log('  import.meta.env.VITE_GOOGLE_CLIENT_ID (raw):', rawClientId);
    console.log('  import.meta.env.VITE_GOOGLE_CLIENT_ID (trimmed):', trimmedClientId);
    console.log('  Type:', typeof rawClientId);
    console.log('  Length:', trimmedClientId.length);
    console.log('  All VITE_* variables:', Object.keys(import.meta.env).filter(k => k.startsWith('VITE_')));
    
    return {
      valid: false,
      email: '',
      password: '',
      showPassword: false,
      loading: false,
      loadingGoogle: false,
      error: null,
      pendingEmail: false,
      requires2FA: false,
      googleClientId: trimmedClientId,
      googleScriptLoaded: false,
      googleInitialized: false
    };
  },
  computed: {
    emailRules() {
      return [
        v => !!v || this.$t('validation.emailRequired'),
        v => /.+@.+\..+/.test(v) || this.$t('validation.emailInvalid')
      ];
    },
    passwordRules() {
      return [
        v => !!v || this.$t('validation.passwordRequired'),
        v => !v || (v && v.length >= 8) || this.$t('validation.passwordMin'),
        v => !v || (v && /[A-Z]/.test(v)) || this.$t('validation.passwordUpper'),
        v => !v || (v && /[0-9]/.test(v)) || this.$t('validation.passwordNumber'),
        v => !v || (v && /[^A-Za-z0-9]/.test(v)) || this.$t('validation.passwordSpecial')
      ];
    },
    isGoogleEnabled() {
      const enabled = !!this.googleClientId && this.googleClientId.length > 0;
      console.log('🔍 isGoogleEnabled:', enabled, '| googleClientId:', this.googleClientId ? `"${this.googleClientId.substring(0, 20)}..."` : '(vazio)');
      return enabled;
    }
  },
  mounted() {
    if (this.isGoogleEnabled) {
      this.waitForGoogleScript();
    } else {
      console.warn('Google Client ID not configured. Google Sign In disabled.');
    }
  },
  methods: {
    async login() {
      if (this.loading) {
        return;
      }
      if (!this.$refs.form.validate()) {
        return;
      }

      this.loading = true;
      this.error = null;
      this.pendingEmail = false;

      try {
        const response = await orionUsersService.login(this.email, this.password);

        // Check if 2FA is required
        if (response.requires2FA) {
          this.requires2FA = true;
          this.loading = false;
          return;
        }

        // Login bem-sucedido
        if (response.authentication && response.authentication.token) {
          const token = response.authentication.token;
          const user = response.authentication.user; // User is inside authentication

          const emailValidationError = unvalidatedEmailMessage(user);
          if (emailValidationError) {
            this.error = this.$t(emailValidationError);
            this.pendingEmail = true;
            return;
          }
          
          // Create user object with id based on hash
          const userData = user ? {
            ...user,
            id: user.hash || user.email // Usar hash como id, ou email como fallback
          } : null;
          
          console.log('Login successful. Token:', token ? 'received' : 'not received');
          console.log('User:', userData);
          
          // Update authService (localStorage)
          authService.setToken(token);
          if (userData) {
            authService.setUser(userData);
          }
          
          // Update authStore (Pinia) to sync with navigation guard
          const authStore = useAuthStore();
          authStore.setToken(token);
          if (userData) {
            authStore.setUser(userData);
          }
          
          // Wait a bit to ensure store was updated
          await this.$nextTick();
          
          // Redirect to conversations
          this.$router.push('/conversations');
        } else {
          this.error = this.$t('auth.signInError');
        }
      } catch (error) {
        console.error('Error signing in:', error);
        if (isEmailNotValidatedError(error)) {
          this.error = this.$t('auth.emailNotValidated');
          this.pendingEmail = true;
        } else {
          this.error = extractOrionErrorMessage(error) || this.$t('auth.signInCredentialsError');
        }
      } finally {
        this.loading = false;
      }
    },

    handlePendingEmail() {
      this.requires2FA = false;
      this.error = this.$t('auth.emailNotValidated');
      this.pendingEmail = true;
    },

    async handle2FAAuthenticated(token, user) {
      const emailValidationError = unvalidatedEmailMessage(user);
      if (emailValidationError) {
        this.handlePendingEmail();
        return;
      }

      // Create user object with id based on hash
      const userData = user ? {
        ...user,
        id: user.hash || user.email // Usar hash como id, ou email como fallback
      } : null;
      
      console.log('2FA authenticated. Token:', token ? 'received' : 'not received');
      console.log('User:', userData);
      
      // Atualizar authService (localStorage)
      authService.setToken(token);
      if (userData) {
        authService.setUser(userData);
      }
      
      // Atualizar authStore (Pinia) para sincronizar com o guard de navegação
      const authStore = useAuthStore();
      authStore.setToken(token);
      if (userData) {
        authStore.setUser(userData);
      }
      
      // Aguardar um pouco para garantir que o store foi atualizado
      await this.$nextTick();
      
      // Stay on the conversation list. /chat without an id creates a new conversation.
      this.$router.push('/conversations');
    },

    waitForGoogleScript() {
      // Check if script is already loaded
      if (typeof window.google !== 'undefined' && window.google.accounts) {
        this.googleScriptLoaded = true;
        this.initializeGoogleSignIn();
        return;
      }

      // Wait for script to load (max 10 seconds)
      let attempts = 0;
      const maxAttempts = 50; // 50 tentativas x 200ms = 10 segundos
      
      const checkInterval = setInterval(() => {
        attempts++;
        
        if (typeof window.google !== 'undefined' && window.google.accounts) {
          this.googleScriptLoaded = true;
          clearInterval(checkInterval);
          this.initializeGoogleSignIn();
        } else if (attempts >= maxAttempts) {
          clearInterval(checkInterval);
          console.error('Google Identity Services did not load after 10 seconds');
          this.error = this.$t('auth.googleLoadError');
        }
      }, 200);
    },

    initializeGoogleSignIn() {
      if (!this.isGoogleEnabled) {
        console.warn('Google Client ID not configured');
        return;
      }

      if (typeof window.google === 'undefined' || !window.google.accounts) {
        console.error('Google Identity Services not available');
        return;
      }

      try {
        window.google.accounts.id.initialize({
          client_id: this.googleClientId,
          callback: this.handleGoogleCredentialResponse,
          auto_select: false,
          cancel_on_tap_outside: true
        });
        this.googleInitialized = true;
        console.log('Google Sign In initialized successfully');
      } catch (error) {
        console.error('Error initializing Google Sign In:', error);
        this.error = this.$t('auth.googleInitError');
      }
    },

    async loginWithGoogle() {
      if (!this.isGoogleEnabled) {
        this.error = this.$t('auth.googleClientMissing');
        return;
      }

      // If not initialized, try to initialize first
      if (!this.googleInitialized) {
        console.log('Google Sign In not initialized. Attempting to initialize...');
        if (typeof window.google === 'undefined' || !window.google.accounts) {
          // Script has not loaded yet, wait
          this.error = this.$t('auth.googleWaiting');
          this.waitForGoogleScript();
          // Try again after a delay
          setTimeout(() => {
            if (typeof window.google !== 'undefined' && window.google.accounts) {
              this.initializeGoogleSignIn();
              // Try login again after initialization
              setTimeout(() => this.loginWithGoogle(), 500);
            }
          }, 2000);
          return;
        } else {
          // Script loaded but not initialized, initialize now
          this.initializeGoogleSignIn();
          // Wait a bit and try again
          setTimeout(() => this.loginWithGoogle(), 500);
          return;
        }
      }

      if (!this.googleScriptLoaded || typeof window.google === 'undefined' || !window.google.accounts) {
        this.error = this.$t('auth.googleNotLoaded');
        // Tentar recarregar
        this.waitForGoogleScript();
        return;
      }

      this.loadingGoogle = true;
      this.error = null;

      try {
        // Try Google One Tap first (returns idToken directly)
        window.google.accounts.id.prompt((notification) => {
          if (notification.isNotDisplayed()) {
            // One Tap not available, use rendered button
            this.renderGoogleButton();
          } else if (notification.isSkippedMoment() || notification.isDismissedMoment()) {
            // User dismissed One Tap, use rendered button
            this.renderGoogleButton();
          }
        });
      } catch (error) {
        console.error('Error trying Google One Tap:', error);
        // Fallback to rendered button
        this.renderGoogleButton();
      }
    },

    renderGoogleButton() {
      // Create container for Google button
      const buttonContainer = document.createElement('div');
      buttonContainer.id = 'google-signin-button';
      buttonContainer.style.position = 'fixed';
      buttonContainer.style.top = '50%';
      buttonContainer.style.left = '50%';
      buttonContainer.style.transform = 'translate(-50%, -50%)';
      buttonContainer.style.zIndex = '9999';
      document.body.appendChild(buttonContainer);

      try {
        window.google.accounts.id.renderButton(
          buttonContainer,
          {
            type: 'standard',
            theme: 'outline',
            size: 'large',
            text: 'signin_with',
            shape: 'rectangular',
            logo_alignment: 'left',
            width: '300'
          }
        );

        // The handleGoogleCredentialResponse callback will be called automatically
        // when the user clicks the button and authenticates
      } catch (error) {
        console.error('Error rendering Google button:', error);
        this.error = this.$t('auth.googleButtonError');
        this.loadingGoogle = false;
        if (buttonContainer.parentNode) {
          buttonContainer.parentNode.removeChild(buttonContainer);
        }
      }
    },

    async handleGoogleCredentialResponse(response) {
      // Remove Google button if it exists
      const buttonContainer = document.getElementById('google-signin-button');
      if (buttonContainer && buttonContainer.parentNode) {
        buttonContainer.parentNode.removeChild(buttonContainer);
      }

      if (response.credential) {
        await this.processGoogleLogin(response.credential);
      } else if (response.error) {
        this.error = this.$t('auth.googleAuthError', { error: response.error });
        this.loadingGoogle = false;
      }
    },

    async processGoogleLogin(token) {
      // Remove Google button if it exists
      const buttonContainer = document.getElementById('google-signin-button');
      if (buttonContainer && buttonContainer.parentNode) {
        buttonContainer.parentNode.removeChild(buttonContainer);
      }

      try {
        const response = await orionUsersService.loginWithGoogle(token);

        // Check if 2FA is required
        if (response.requires2FA) {
          this.requires2FA = true;
          this.loadingGoogle = false;
          return;
        }

        // Login bem-sucedido
        if (response.authentication && response.authentication.token) {
          const jwtToken = response.authentication.token;
          const user = response.authentication.user; // User is inside authentication
          
          // Create user object with id based on hash
          const userData = user ? {
            ...user,
            id: user.hash || user.email
          } : null;
          
          console.log('Google login successful. Token:', jwtToken ? 'received' : 'not received');
          console.log('User:', userData);
          
          // Atualizar authService (localStorage)
          authService.setToken(jwtToken);
          if (userData) {
            authService.setUser(userData);
          }
          
          // Atualizar authStore (Pinia)
          const authStore = useAuthStore();
          authStore.setToken(jwtToken);
          if (userData) {
            authStore.setUser(userData);
          }
          
          await this.$nextTick();
          
          // Redirect to conversations
          this.$router.push('/conversations');
        } else {
          this.error = this.$t('auth.googleSignInError');
        }
      } catch (error) {
        console.error('Error signing in with Google:', error);
        this.error = extractOrionErrorMessage(error) || this.$t('auth.googleSignInError');
      } finally {
        this.loadingGoogle = false;
      }
    }
  }
};
</script>

