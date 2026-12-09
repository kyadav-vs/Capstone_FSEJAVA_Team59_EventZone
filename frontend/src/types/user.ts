/** Same values as the backend User.role field. */
export type Role = 'ATTENDEE' | 'ORGANISER' | 'ADMIN'

export interface AuthUser {
  id: string
  name: string
  email: string
  role: Role
}
