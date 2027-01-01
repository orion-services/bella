<template>
  <v-container class="conversation-page">
    <v-row>
      <v-col cols="12">
        <v-card>
          <v-card-title class="conversation-toolbar">
            <h1 class="text-h5">{{ $t('conversations.title') }}</h1>
            <v-btn 
              type="button"
              color="primary" 
              @click.stop.prevent="createNewConversation"
              :loading="creatingConversation"
              :disabled="creatingConversation"
            >
              <v-icon start>mdi-plus</v-icon>
              {{ $t('conversations.new') }}
            </v-btn>
          </v-card-title>
          <v-card-text>
            <v-text-field
              v-model="search"
              :label="$t('conversations.search')"
              prepend-inner-icon="mdi-magnify"
              clearable
              class="mb-4"
            ></v-text-field>

            <ul v-if="filteredConversations.length > 0" class="conversation-list">
              <ConversationItem
                v-for="conversation in filteredConversations"
                :key="conversation.id"
                :conversation="conversation"
                @delete="handleDelete"
                @select="handleSelect"
                @renamed="loadConversations"
              />
            </ul>

            <v-alert v-else-if="!loading && conversations.length > 0" type="info">
              {{ $t('conversations.noResults') }}
            </v-alert>

            <v-alert v-else-if="!loading" type="info">
              {{ $t('conversations.empty') }}
            </v-alert>

            <div v-if="loading" class="text-center mt-4">
              <v-progress-circular indeterminate color="primary" :aria-label="$t('conversations.loading')" role="status"></v-progress-circular>
            </div>
          </v-card-text>
        </v-card>
        
        <!-- Snackbar for errors -->
        <v-snackbar
          v-model="showError"
          color="error"
          :timeout="5000"
          top
        >
          {{ errorMessage }}
          <template v-slot:action="{ attrs }">
            <v-btn
              text
              v-bind="attrs"
              @click="showError = false"
            >
              {{ $t('conversations.close') }}
            </v-btn>
          </template>
        </v-snackbar>
      </v-col>
    </v-row>
  </v-container>
</template>

<script>
import { apiService } from '../services/api';
import { authService } from '../services/auth';
import ConversationItem from './ConversationItem.vue';

export default {
  name: 'ConversationList',
  components: {
    ConversationItem
  },
  data() {
    return {
      conversations: [],
      loading: false,
      search: '',
      creatingConversation: false,
      showError: false,
      errorMessage: ''
    };
  },
  computed: {
    filteredConversations() {
      if (!this.search) {
        return this.conversations;
      }
      const searchLower = this.search.toLowerCase();
      return this.conversations.filter(conv =>
        conv.title.toLowerCase().includes(searchLower)
      );
    }
  },
  async mounted() {
    await this.loadConversations();
  },
  methods: {
    async loadConversations() {
      const user = authService.getUser();
      if (!user || !user.id) {
        this.$router.push('/login');
        return;
      }

      this.loading = true;
      try {
        this.conversations = await apiService.getUserConversations(user.id);
      } catch (error) {
        console.error('Error loading conversations:', error);
      } finally {
        this.loading = false;
      }
    },

    async createNewConversation(event) {
      // Prevent default behavior (navigation, submit, etc)
      if (event) {
        event.preventDefault();
        event.stopPropagation();
        event.stopImmediatePropagation();
      }

      const user = authService.getUser();
      if (!user || !user.id) {
        this.$router.push('/login');
        return;
      }

      this.creatingConversation = true;
      this.showError = false;
      this.errorMessage = '';

      try {
        console.log('Creating new conversation for user:', user.id);
        // Create conversation in database before navigating
        const conversation = await apiService.createConversation(user.id, this.$t('conversations.new'));
        console.log('Conversation created successfully:', conversation);
        console.log('Response type:', typeof conversation);
        console.log('Conversation ID:', conversation?.id);
        
        // Validate response
        if (!conversation) {
          throw new Error(this.$t('conversations.emptyResponse'));
        }
        
        if (!conversation.id) {
          console.error('Response without ID:', conversation);
          throw new Error(this.$t('conversations.missingId'));
        }
        
        // Navigate to chat screen with the created conversation ID
        const chatRoute = `/chat/${conversation.id}`;
        console.log('Navigating to:', chatRoute);
        await this.$router.push(chatRoute);
        console.log('Navigation completed');
      } catch (error) {
        console.error('Error creating new conversation:', error);
        console.error('Stack trace:', error.stack);
        const errorMsg = error.message || error.response?.data?.message || this.$t('conversations.createError');
        this.errorMessage = errorMsg;
        this.showError = true;
        // Do not navigate on error - leave user on conversations page
      } finally {
        this.creatingConversation = false;
      }
    },

    handleSelect(conversationId) {
      this.$router.push(`/chat/${conversationId}`);
    },

    async handleDelete(conversationId) {
      const user = authService.getUser();
      if (!user || !user.id) {
        return;
      }

      try {
        await apiService.deleteConversation(conversationId, user.id);
        await this.loadConversations();
      } catch (error) {
        console.error('Error deleting conversation:', error);
      }
    }
  }
};
</script>

<style scoped>
.conversation-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0.75rem;
}

.conversation-toolbar h1 {
  flex: 1 1 12rem;
  margin: 0;
}

.conversation-page {
  overflow-x: hidden;
  max-width: 100%;
}

.conversation-list {
  list-style: none;
  margin: 0;
  padding: 0;
}
</style>

