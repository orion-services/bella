<template>
  <v-container>
    <v-row>
      <v-col cols="12">
        <v-card>
          <v-card-title>
            <h1 class="text-h5">{{ $t('settings.title') }}</h1>
          </v-card-title>
          <v-card-text>
            <v-list>
              <v-list-item to="/settings/2fa" prepend-icon="mdi-shield-lock">
                <v-list-item-title>{{ $t('settings.twoFactorTitle') }}</v-list-item-title>
                <v-list-item-subtitle>{{ $t('settings.twoFactorSubtitle') }}</v-list-item-subtitle>
              </v-list-item>
              <v-list-item href="/docs/" prepend-icon="mdi-book-open-variant">
                <v-list-item-title>{{ $t('settings.docsTitle') }}</v-list-item-title>
                <v-list-item-subtitle>{{ $t('settings.docsSubtitle') }}</v-list-item-subtitle>
              </v-list-item>
            </v-list>
          </v-card-text>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>

<script>
export default {
  name: 'Settings'
};
</script>

