<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useApplicationsStore } from '@/stores/applications'
import { connectReminders } from '@/composables/useReminders'
import { STATUS_LABEL, STATUS_ORDER } from '@/domain/status'
import StatCard from '@/components/StatCard.vue'
import type { Reminder } from '@/api/types'

const store = useApplicationsStore()

const reminders = ref<Reminder[]>([])
let disconnect = () => {}

onMounted(() => {
  store.loadStats()
  const conn = connectReminders((reminder) => {
    reminders.value.unshift(reminder)
    store.loadStats()
    setTimeout(() => {
      reminders.value = reminders.value.filter((r) => r !== reminder)
    }, 8000)
  })
  disconnect = conn.disconnect
})

onBeforeUnmount(disconnect)

const active = computed(() =>
  STATUS_ORDER.filter((s) => s !== 'REJECTED' && s !== 'WITHDRAWN').reduce(
    (sum, s) => sum + (store.stats?.byStatus[s] ?? 0),
    0,
  ),
)

function pct(status: string): number {
  const total = store.stats?.total ?? 0
  const count = store.stats?.byStatus[status as keyof typeof store.stats.byStatus] ?? 0
  return total === 0 ? 0 : Math.round((count / total) * 100)
}
</script>

<template>
  <div>
    <div class="page-head">
      <h1>Dashboard</h1>
      <RouterLink to="/applications/new"><button>New application</button></RouterLink>
    </div>

    <div v-if="reminders.length" class="toasts">
      <div v-for="r in reminders" :key="r.applicationId + r.sentAt" class="toast card">
        <strong>Follow up:</strong> {{ r.message }}
      </div>
    </div>

    <div class="stats">
      <StatCard label="Total" :value="store.stats?.total ?? 0" />
      <StatCard label="Active" :value="active" />
      <StatCard label="Needs follow-up" :value="store.stats?.needsFollowUp ?? 0" />
    </div>

    <div class="card pipeline">
      <h2>Pipeline</h2>
      <div v-for="status in STATUS_ORDER" :key="status" class="row">
        <span class="row-label">{{ STATUS_LABEL[status] }}</span>
        <div class="track">
          <div class="fill" :style="{ width: pct(status) + '%' }"></div>
        </div>
        <span class="row-count">{{ store.stats?.byStatus[status] ?? 0 }}</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.toasts {
  display: flex;
  flex-direction: column;
  gap: 0.5rem;
  margin-bottom: 1.25rem;
}

.toast {
  border-left: 3px solid var(--warning);
}

.stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
  gap: 1rem;
  margin-bottom: 1.5rem;
}

.pipeline h2 {
  margin-top: 0;
  font-size: 1.1rem;
}

.row {
  display: flex;
  align-items: center;
  gap: 1rem;
  padding: 0.4rem 0;
}

.row-label {
  width: 90px;
  font-size: 0.85rem;
}

.track {
  flex: 1;
  height: 14px;
  background: var(--border);
  border-radius: 999px;
  overflow: hidden;
}

.fill {
  height: 100%;
  background: var(--primary);
  border-radius: 999px;
  transition: width 0.3s ease;
}

.row-count {
  width: 28px;
  text-align: right;
  color: var(--muted);
}
</style>
