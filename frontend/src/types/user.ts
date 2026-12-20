/** Same values as the backend User.role field. */
export type Role = 'ATTENDEE' | 'ORGANISER' | 'ADMIN'

export interface AuthUser {
  id: string
  name: string
  email: string
  role: Role
}

/** POST /api/auth/register */
export interface RegisterRequest {
  name: string
  email: string
  password: string
}

/** POST /api/auth/login */
export interface LoginRequest {
  email: string
  password: string
  /** The role the user logs in as. The backend rejects it with WRONG_ROLE if the account has a different role. */
  role: Role
}

/** Admin > Users list */
export interface UserSummary extends AuthUser {
  createdAt: string
  /** false = deactivated by an admin; the user cannot log in. */
  active: boolean
}
