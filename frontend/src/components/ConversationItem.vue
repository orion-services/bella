<template>
  <li class="conversation-item">
    <div class="conversation-main">
      <v-text-field
        v-if="editing"
        ref="titleField"
        v-model="newTitle"
        density="compact"
        variant="underlined"
        hide-details
        single-line
        autofocus
        :aria-label="$t('conversations.titleLabel')"
        :disabled="renaming"
        @click.stop
        @keydown.enter.prevent="submitRename"
        @keydown.esc.prevent="cancelRename"
        @blur="submitRename"
      />
      <button
        v-else
        type="button"
        class="conversation-open"
        @click="$emit('select', conversation.id)"
      >
        <span class="conversation-title">{{ conversation.title }}</span>
        <span class="conversation-dates">
          {{ $t('conversations.createdAt') }}: {{ formatDate(conversation.startedAt) }}
          <span v-if="conversation.lastActivity">
            | {{ $t('conversations.lastActivity') }}: {{ formatDate(conversation.lastActivity) }}
          </span>
        </span>
      </button>
    </div>
    <div class="conversation-actions">
      <v-btn
        ref="renameButton"
        icon
        variant="text"
        :aria-label="editing ? $t('conversations.saveTitle') : $t('conversations.rename')"
        :loading="renaming"
        @mousedown.prevent
        @click="editing ? submitRename() : openRename()"
      >
        <v-icon aria-hidden="true">{{ editing ? 'mdi-check' : 'mdi-pencil' }}</v-icon>
      </v-btn>
      <v-btn
        icon
        variant="text"
        :aria-label="$t('conversations.delete')"
        @click="confirmDelete"
      >
        <v-icon aria-hidden="true">mdi-delete</v-icon>
      </v-btn>
    </div>
  </li>
</template>

<script>
import { apiService } from '../services/api';
import { dateLocale } from '../i18n/locale';

export default {
  name: 'ConversationItem',
  props: {
    conversation: {
      type: Object,
      required: true
    }
  },
  emits: ['select', 'delete', 'renamed'],
  data() {
    return {
      editing: false,
      newTitle: '',
      renaming: false
    };
  },
  methods: {
    formatDate(dateString) {
      if (!dateString) return '';
      const date = new Date(dateString);
      if (Number.isNaN(date.getTime())) return '';
      return date.toLocaleString(dateLocale(this.$i18n.locale), {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
      });
    },

    openRename() {
      this.newTitle = this.conversation.title || '';
      this.editing = true;
      this.$nextTick(() => {
        this.$refs.titleField?.focus?.();
      });
    },

    cancelRename() {
      this.editing = false;
      this.newTitle = this.conversation.title || '';
      this.$nextTick(() => {
        this.$refs.renameButton?.$el?.focus?.();
      });
    },

    async submitRename() {
      if (!this.editing || this.renaming) {
        return;
      }
      const title = (this.newTitle || '').trim();
      if (!title || title === (this.conversation.title || '').trim()) {
        this.cancelRename();
        return;
      }
      this.renaming = true;
      try {
        await apiService.updateConversationTitle(this.conversation.id, title);
        this.editing = false;
        this.$emit('renamed');
      } catch (e) {
        console.error('Error renaming conversation:', e);
        alert(e.response?.data?.message || e.message || this.$t('conversations.renameError'));
      } finally {
        this.renaming = false;
      }
    },

    confirmDelete() {
      if (confirm(this.$t('conversations.deleteConfirm'))) {
        this.$emit('delete', this.conversation.id);
      }
    }
  }
};
</script>

<style scoped>
.conversation-item {
  display: flex;
  align-items: flex-start;
  gap: 0.5rem;
  padding: 0.75rem 0;
  border-bottom: 1px solid rgba(var(--v-theme-on-surface), 0.12);
}

.conversation-main {
  flex: 1 1 auto;
  min-width: 0;
}

.conversation-open {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  width: 100%;
  padding: 0;
  border: 0;
  background: transparent;
  color: inherit;
  text-align: start;
  cursor: pointer;
}

.conversation-title {
  font-weight: 500;
}

.conversation-dates {
  margin-top: 0.25rem;
  font-size: 0.875rem;
  white-space: normal;
}

.conversation-actions {
  display: flex;
  flex-shrink: 0;
}
</style>
