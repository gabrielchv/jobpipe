<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useApplicationsStore } from '@/stores/applications'
import { apiErrorMessage } from '@/api/client'
import StatusBadge from '@/components/StatusBadge.vue'
import type { ApplicationStatus } from '@/api/types'

const store = useApplicationsStore()
const router = useRouter()

const filter = ref<'ALL' | ApplicationStatus>('ALL')
const showForm = ref(false)
const company = ref('')
const role = ref('')
const url = ref('')
const location = ref('')
const error = ref('')

const filtered = computed(() =>
  filter.value === 'ALL' ? store.applications : store.applications.filter((a) => a.status === filter.value),
)

onMounted(() => {
  store.load()
})

function fmt(iso: string): string {
  return new Date(iso).toLocaleDateString()
}

async function create() {
  error.value = ''
  try {
    await store.create({
      company: company.value,
      role: role.value,
      url: url.value || undefined,
      location: location.value || undefined,
    })
    company.value = ''
    role.value = ''
    url.value = ''
    location.value = ''
    showForm.value = false
  } catch (e) {
    error.value = apiErrorMessage(e)
  }
}

async function advance(a: { id: number; status: ApplicationStatus }, status: ApplicationStatus) {
  error.value = ''
  try {
    await store.updateStatus(a.id, status)
  } catch (e) {
    error.value = apiErrorMessage(e)
  }
}

function next(a: { status: ApplicationStatus }): ApplicationStatus[] {
  if (a.status === 'APPLIED') return ['SCREENING', 'REJECTED', 'WITHDRAWN']
  if (a.status === 'SCREENING') return ['INTERVIEW', 'REJECTED', 'WITHDRAWN']
  if (a.status === 'INTERVIEW') return ['OFFER', 'REJECTED', 'WITHDRAWN']
  if (a.status === 'OFFER') return ['REJECTED', 'WITHDRAWN']
  return []
}

function open(id: number) {
  router.push(`/applications/${id}`)
}
</script>

<template>
  <div>
    <div class="page-head">
      <h1>Applications</h1>
      <button @click="showForm = !showForm">{{ showForm ? 'Close' : 'New application' }}</button>
    </div>

    <div v-if="showForm" class="card new-form">
      <form class="form" @submit.prevent="create">
        <div class="field">
          <label for="company">Company</label>
          <input id="company" v-model="company" required />
        </div>
        <div class="field">
          <label for="role">Role</label>
          <input id="role" v-model="role" required />
        </div>
        <div class="field">
          <label for="url">Job URL</label>
          <input id="url" v-model="url" type="url" />
        </div>
        <div class="field">
          <label for="location">Location</label>
          <input id="location" v-model="location" />
        </div>
        <button type="submit">Add application</button>
      </form>
    </div>

    <p v-if="error" class="error">{{ error }}</p>

    <div class="filters">
      <button :class="filter === 'ALL' ? '' : 'secondary'" @click="filter = 'ALL'">All</button>
      <button
        v-for="s in (['APPLIED', 'SCREENING', 'INTERVIEW', 'OFFER', 'REJECTED', 'WITHDRAWN'] as ApplicationStatus[])"
        :key="s"
        :class="filter === s ? '' : 'secondary'"
        @click="filter = s"
      >
        {{ s }}
      </button>
    </div>

    <div class="card">
      <p v-if="store.loading">Loading…</p>
      <p v-else-if="filtered.length === 0">No applications here yet.</p>
      <table v-else>
        <thead>
          <tr>
            <th>Company</th>
            <th>Role</th>
            <th>Location</th>
            <th>Applied</th>
            <th>Status</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="a in filtered" :key="a.id">
            <td><a href="#" @click.prevent="open(a.id)">{{ a.company }}</a></td>
            <td>{{ a.role }}</td>
            <td>{{ a.location ?? '—' }}</td>
            <td>{{ fmt(a.appliedAt) }}</td>
            <td><StatusBadge :status="a.status" /></td>
            <td class="actions">
              <button v-for="s in next(a)" :key="s" class="secondary" @click="advance(a, s)">
                {{ s.toLowerCase() }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.new-form {
  margin-bottom: 1rem;
}

.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 1rem;
}

.actions {
  display: flex;
  gap: 0.35rem;
  white-space: nowrap;
}

.actions button {
  padding: 0.25rem 0.5rem;
  font-size: 0.75rem;
}
</style>
