<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import api, { apiErrorMessage } from '@/api/client'
import StatusBadge from '@/components/StatusBadge.vue'
import TimelineList from '@/components/TimelineList.vue'
import type { ActivityEvent, Application, ApplicationStatus } from '@/api/types'

const route = useRoute()
const id = Number(route.params.id)

const application = ref<Application | null>(null)

// Rows created before the server started validating the scheme may still hold a
// `javascript:` URL, and the value is bound straight into an <a href>. Only an
// http(s) URL is rendered as a link; anything else is shown as inert text.
function isWebUrl(value: string | undefined | null): boolean {
  if (!value) return false
  try {
    const parsed = new URL(value)
    return parsed.protocol === 'http:' || parsed.protocol === 'https:'
  } catch {
    return false
  }
}
const timeline = ref<ActivityEvent[]>([])
const error = ref('')
const note = ref('')

async function load() {
  error.value = ''
  try {
    const [app, events] = await Promise.all([
      api.get<Application>(`/applications/${id}`),
      api.get<ActivityEvent[]>(`/applications/${id}/timeline`),
    ])
    application.value = app.data
    timeline.value = events.data
  } catch (e) {
    error.value = apiErrorMessage(e)
  }
}

function transitions(status: ApplicationStatus): ApplicationStatus[] {
  if (status === 'APPLIED') return ['SCREENING', 'REJECTED', 'WITHDRAWN']
  if (status === 'SCREENING') return ['INTERVIEW', 'REJECTED', 'WITHDRAWN']
  if (status === 'INTERVIEW') return ['OFFER', 'REJECTED', 'WITHDRAWN']
  if (status === 'OFFER') return ['REJECTED', 'WITHDRAWN']
  return []
}

async function advance(status: ApplicationStatus) {
  error.value = ''
  try {
    const { data } = await api.patch<Application>(`/applications/${id}/status`, { status })
    application.value = data
    await load()
  } catch (e) {
    error.value = apiErrorMessage(e)
  }
}

async function followUp() {
  error.value = ''
  try {
    const { data } = await api.post<Application>(`/applications/${id}/contact`)
    application.value = data
    await load()
  } catch (e) {
    error.value = apiErrorMessage(e)
  }
}

async function addNote() {
  error.value = ''
  try {
    await api.post(`/applications/${id}/notes`, { message: note.value })
    note.value = ''
    await load()
  } catch (e) {
    error.value = apiErrorMessage(e)
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-head">
      <RouterLink to="/applications">← Back</RouterLink>
      <div v-if="application" class="actions">
        <button v-for="s in transitions(application.status)" :key="s" @click="advance(s)">
          {{ s.toLowerCase() }}
        </button>
        <button class="secondary" @click="followUp">Followed up</button>
      </div>
    </div>

    <p v-if="error" class="error">{{ error }}</p>

    <div v-if="application" class="card details">
      <div class="title">
        <h1>{{ application.role }}</h1>
        <StatusBadge :status="application.status" />
      </div>
      <p class="company">{{ application.company }}</p>
      <dl>
        <dt>Location</dt>
        <dd>{{ application.location ?? '—' }}</dd>
        <dt>Salary</dt>
        <dd>{{ application.salary ?? '—' }}</dd>
        <dt>Applied</dt>
        <dd>{{ new Date(application.appliedAt).toLocaleDateString() }}</dd>
        <dt>Last contact</dt>
        <dd>{{ application.lastContactAt ? new Date(application.lastContactAt).toLocaleDateString() : '—' }}</dd>
      </dl>
      <p v-if="application.url">
        <a v-if="isWebUrl(application.url)" :href="application.url" target="_blank" rel="noopener">
          Open job posting
        </a>
        <span v-else class="muted">{{ application.url }}</span>
      </p>
      <p v-if="application.notes" class="notes">{{ application.notes }}</p>
    </div>

    <div class="card">
      <h2>Add note</h2>
      <form class="note-form" @submit.prevent="addNote">
        <input v-model="note" placeholder="What happened?" required />
        <button type="submit" :disabled="!note">Add</button>
      </form>
    </div>

    <div class="card">
      <h2>Timeline</h2>
      <TimelineList :events="timeline" />
    </div>
  </div>
</template>

<style scoped>
.actions {
  display: flex;
  gap: 0.5rem;
}

.title {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}

.title h1 {
  margin: 0;
}

.company {
  color: var(--muted);
  margin-top: 0.25rem;
}

dl {
  display: grid;
  grid-template-columns: 120px 1fr;
  gap: 0.4rem 1rem;
  margin: 1rem 0;
}

dt {
  color: var(--muted);
  font-size: 0.85rem;
}

dd {
  margin: 0;
}

.notes {
  white-space: pre-wrap;
}

.note-form {
  display: flex;
  gap: 0.5rem;
}

h2 {
  font-size: 1.05rem;
}
</style>
