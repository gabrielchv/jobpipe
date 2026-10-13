<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { apiErrorMessage } from '@/api/client'

const auth = useAuthStore()
const router = useRouter()

const fullName = ref('')
const email = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)

async function submit() {
  error.value = ''
  loading.value = true
  try {
    await auth.signup({ fullName: fullName.value, email: email.value, password: password.value })
    router.push('/')
  } catch (e) {
    error.value = apiErrorMessage(e)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-card card">
    <h1>Create account</h1>
    <form class="form" @submit.prevent="submit">
      <div class="field">
        <label for="fullName">Name</label>
        <input id="fullName" v-model="fullName" autocomplete="name" required />
      </div>
      <div class="field">
        <label for="email">Email</label>
        <input id="email" v-model="email" type="email" autocomplete="email" required />
      </div>
      <div class="field">
        <label for="password">Password</label>
        <input id="password" v-model="password" type="password" autocomplete="new-password" minlength="8" required />
      </div>
      <p v-if="error" class="error">{{ error }}</p>
      <button type="submit" :disabled="loading">{{ loading ? 'Creating…' : 'Create account' }}</button>
    </form>
    <p class="muted">Already registered? <RouterLink to="/login">Sign in</RouterLink></p>
  </div>
</template>

<style scoped>
.auth-card {
  max-width: 440px;
  margin: 4rem auto;
}

h1 {
  margin-top: 0;
}
</style>
