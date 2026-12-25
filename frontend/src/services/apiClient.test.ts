import { AxiosError, AxiosHeaders, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { afterEach, describe, expect, it, vi } from 'vitest'
import apiClient from './apiClient.ts'
import { readSession, SESSION_EXPIRED_EVENT, writeSession } from './session.ts'
import { getToken, setToken } from './tokenStorage.ts'

/** Fake backend: 401 for any request that sends a token (or needs one), 200 for public requests without a token. */
function rejectTokens() {
  const calls: (string | undefined)[] = []
  apiClient.defaults.adapter = async (config: InternalAxiosRequestConfig): Promise<AxiosResponse> => {
    const auth = config.headers.get('Authorization') as string | undefined
    calls.push(auth)
    const status = auth || !config.url?.startsWith('/events') ? 401 : 200
    const response: AxiosResponse = { data: [], status, statusText: '', headers: new AxiosHeaders(), config }
    if (status === 401) throw new AxiosError('Unauthorized', 'ERR', config, null, response)
    return response
  }
  return calls
}

const originalAdapter = apiClient.defaults.adapter

function logIn() {
  setToken('expired')
  writeSession({ id: '1', name: 'Org', email: 'org1@eventzone.com', role: 'ORGANISER' })
}

describe('apiClient when the login has expired', () => {
  afterEach(() => {
    apiClient.defaults.adapter = originalAdapter
  })

  it('clears the login and tells the app', async () => {
    rejectTokens()
    logIn()
    const onExpired = vi.fn()
    window.addEventListener(SESSION_EXPIRED_EVENT, onExpired, { once: true })
    await expect(apiClient.get('/organiser/events')).rejects.toThrow()
    expect(getToken()).toBeNull()
    expect(readSession()).toBeNull()
    expect(onExpired).toHaveBeenCalledOnce()
  })

  it('still loads public pages, without the old token', async () => {
    const calls = rejectTokens()
    logIn()
    await expect(apiClient.get('/events')).resolves.toMatchObject({ status: 200 })
    expect(calls).toHaveLength(2)
    expect(calls[0]).toBe('Bearer expired')
    expect(calls[1]).toBeFalsy()
  })

  it('does not treat a wrong password as an expired login', async () => {
    rejectTokens()
    logIn()
    await expect(apiClient.post('/auth/login', {})).rejects.toThrow()
    expect(getToken()).toBe('expired')
  })
})
