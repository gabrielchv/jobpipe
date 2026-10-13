import { ref } from 'vue'
import { defineStore } from 'pinia'
import api from '@/api/client'
import type { Application, ApplicationPayload, ApplicationStatus, DashboardStats } from '@/api/types'

export const useApplicationsStore = defineStore('applications', () => {
  const applications = ref<Application[]>([])
  const stats = ref<DashboardStats | null>(null)
  const loading = ref(false)
  const error = ref('')

  async function load() {
    loading.value = true
    error.value = ''
    try {
      const { data } = await api.get<Application[]>('/applications')
      applications.value = data
    } catch (e) {
      error.value = 'Failed to load applications'
    } finally {
      loading.value = false
    }
  }

  async function loadStats() {
    try {
      const { data } = await api.get<DashboardStats>('/stats')
      stats.value = data
    } catch {
      // dashboard stats are best-effort
    }
  }

  async function create(payload: ApplicationPayload) {
    const { data } = await api.post<Application>('/applications', payload)
    applications.value = [data, ...applications.value]
    return data
  }

  async function updateStatus(id: number, status: ApplicationStatus) {
    const { data } = await api.patch<Application>(`/applications/${id}/status`, { status })
    const index = applications.value.findIndex((a) => a.id === id)
    if (index !== -1) applications.value[index] = data
    return data
  }

  async function touchContact(id: number) {
    const { data } = await api.post<Application>(`/applications/${id}/contact`)
    const index = applications.value.findIndex((a) => a.id === id)
    if (index !== -1) applications.value[index] = data
    return data
  }

  return { applications, stats, loading, error, load, loadStats, create, updateStatus, touchContact }
})
