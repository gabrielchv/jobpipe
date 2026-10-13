import { Client } from '@stomp/stompjs'
import type { Reminder } from '@/api/types'

export function connectReminders(onReminder: (reminder: Reminder) => void): { disconnect: () => void } {
  const proto = window.location.protocol === 'https:' ? 'wss' : 'ws'
  const token = localStorage.getItem('token')

  const client = new Client({
    brokerURL: `${proto}://${window.location.host}/ws`,
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 5000,
    onConnect: () => {
      client.subscribe('/user/queue/reminders', (message) => {
        onReminder(JSON.parse(message.body) as Reminder)
      })
    },
  })

  client.activate()

  return {
    disconnect: () => {
      void client.deactivate()
    },
  }
}
