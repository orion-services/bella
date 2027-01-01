<template>
  <v-container class="landing py-8">
    <v-row justify="center">
      <v-col cols="12" md="8" lg="7">
        <h1 class="text-h4 mb-4">{{ $t('landing.title') }}</h1>
        <p class="text-body-1 mb-4">{{ $t('landing.intro') }}</p>
        <p class="text-body-1 mb-6">{{ $t('landing.how') }}</p>
        <div class="d-flex flex-wrap ga-3 mb-6">
          <v-btn color="primary" to="/register">{{ $t('landing.createAccount') }}</v-btn>
          <v-btn variant="outlined" to="/login">{{ $t('landing.signIn') }}</v-btn>
          <v-btn variant="text" href="/docs/" target="_blank" rel="noopener noreferrer">
            {{ $t('landing.docs') }}
          </v-btn>
        </div>
        <h2 class="text-h6 mb-2">{{ $t('landing.whoTitle') }}</h2>
        <p class="text-body-2">{{ $t('landing.who') }}</p>
      </v-col>
    </v-row>
  </v-container>
</template>

<script>
export default {
  name: 'Landing'
};
</script>

<style scoped>
.landing {
  overflow-y: auto;
  height: 100%;
}
</style>
