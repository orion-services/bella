<template>
  <v-container class="fill-height" fluid>
    <v-row align="center" justify="center">
      <v-col cols="12" sm="8" md="6">
        <v-card>
          <v-card-text class="text-center pa-6">
            <h1 class="text-h5 mb-3">{{ $t('notFound.title') }}</h1>
            <p class="mb-6">{{ $t('notFound.body') }}</p>
            <v-btn color="primary" :to="homeTo">{{ $t('notFound.back') }}</v-btn>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>

<script>
import { useAuthStore } from '../stores/auth';

export default {
  name: 'NotFound',
  computed: {
    homeTo() {
      const authStore = useAuthStore();
      return authStore.isAuthenticated ? '/conversations' : '/';
    }
  }
};
</script>
