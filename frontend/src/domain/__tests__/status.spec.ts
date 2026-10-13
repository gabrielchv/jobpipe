import { describe, expect, it } from 'vitest'
import {
  ACTIVE_STATUSES,
  TRANSITIONS,
  canTransition,
  isTerminal,
  STATUS_ORDER,
} from '@/domain/status'

describe('status state machine', () => {
  it('mirrors the backend transition table', () => {
    expect(TRANSITIONS).toEqual({
      APPLIED: ['SCREENING', 'REJECTED', 'WITHDRAWN'],
      SCREENING: ['INTERVIEW', 'REJECTED', 'WITHDRAWN'],
      INTERVIEW: ['OFFER', 'REJECTED', 'WITHDRAWN'],
      OFFER: ['REJECTED', 'WITHDRAWN'],
      REJECTED: [],
      WITHDRAWN: [],
    })
  })

  it('allows the happy path applied -> screening -> interview -> offer', () => {
    expect(canTransition('APPLIED', 'SCREENING')).toBe(true)
    expect(canTransition('SCREENING', 'INTERVIEW')).toBe(true)
    expect(canTransition('INTERVIEW', 'OFFER')).toBe(true)
  })

  it('rejects skipping stages', () => {
    expect(canTransition('APPLIED', 'INTERVIEW')).toBe(false)
    expect(canTransition('APPLIED', 'OFFER')).toBe(false)
    expect(canTransition('SCREENING', 'OFFER')).toBe(false)
  })

  it('marks rejected and withdrawn as terminal', () => {
    expect(isTerminal('REJECTED')).toBe(true)
    expect(isTerminal('WITHDRAWN')).toBe(true)
    expect(isTerminal('APPLIED')).toBe(false)
  })

  it('excludes terminal statuses from the active set', () => {
    expect(ACTIVE_STATUSES).not.toContain('REJECTED')
    expect(ACTIVE_STATUSES).not.toContain('WITHDRAWN')
    expect(ACTIVE_STATUSES).toContain('APPLIED')
    expect(ACTIVE_STATUSES).toContain('OFFER')
  })

  it('has a deterministic display order', () => {
    expect(STATUS_ORDER).toEqual([
      'APPLIED',
      'SCREENING',
      'INTERVIEW',
      'OFFER',
      'REJECTED',
      'WITHDRAWN',
    ])
  })
})
