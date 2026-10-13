<script setup lang="ts">
import { computed } from 'vue'
import { STATUS_LABEL } from '@/domain/status'
import type { ApplicationStatus } from '@/api/types'

const props = defineProps<{ status: ApplicationStatus }>()

const label = computed(() => STATUS_LABEL[props.status])
</script>

<template>
  <span class="badge" :class="status.toLowerCase()">{{ label }}</span>
</template>
