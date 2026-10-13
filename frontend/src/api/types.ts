export type ApplicationStatus =
  | 'APPLIED'
  | 'SCREENING'
  | 'INTERVIEW'
  | 'OFFER'
  | 'REJECTED'
  | 'WITHDRAWN'

export type ActivityType = 'CREATED' | 'STATUS_CHANGED' | 'NOTE' | 'REMINDER'

export interface AuthUser {
  id: number
  fullName: string
  email: string
}

export interface AuthResponse extends AuthUser {
  token: string
  refreshToken: string
}

export interface SignupPayload {
  fullName: string
  email: string
  password: string
}

export interface LoginPayload {
  email: string
  password: string
}

export interface Application {
  id: number
  company: string
  role: string
  url: string | null
  location: string | null
  salary: string | null
  notes: string | null
  status: ApplicationStatus
  appliedAt: string
  lastContactAt: string | null
}

export interface ApplicationPayload {
  company: string
  role: string
  url?: string
  location?: string
  salary?: string
  notes?: string
  appliedAt?: string
}

export interface DashboardStats {
  total: number
  needsFollowUp: number
  byStatus: Record<ApplicationStatus, number>
}

export interface ActivityEvent {
  id: number
  applicationId: number
  type: ActivityType
  message: string
  createdAt: string
}

export interface Reminder {
  applicationId: number
  company: string
  role: string
  message: string
  sentAt: string
}
