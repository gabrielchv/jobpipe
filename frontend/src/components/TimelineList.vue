<script setup lang="ts">
import type { ActivityEvent } from '@/api/types'

defineProps<{ events: ActivityEvent[] }>()

function fmt(iso: string): string {
  return new Date(iso).toLocaleString()
}
</script>

<template>
  <ul class="timeline">
    <li v-for="event in events" :key="event.id" class="item">
      <span class="badge" :class="event.type.toLowerCase()">{{ event.type }}</span>
      <span class="message">{{ event.message }}</span>
      <span class="when">{{ fmt(event.createdAt) }}</span>
    </li>
  </ul>
</template>

<style scoped>
.timeline {
  list-style: none;
  margin: 0;
  padding: 0;
}

.item {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0.5rem 0;
  border-bottom: 1px solid var(--border);
}

.item:last-child {
  border-bottom: none;
}

.badge.note {
  background: #f3f4f6;
  color: var(--muted);
}

.badge.reminder {
  background: #fefce8;
  color: var(--warning);
}

.badge.created {
  background: #eef2ff;
  color: var(--primary);
}

.badge.status_changed {
  background: #ecfeff;
  color: #0891b2;
}

.message {
  flex: 1;
}

.when {
  color: var(--muted);
  font-size: 0.8rem;
  white-space: nowrap;
}
</style>
