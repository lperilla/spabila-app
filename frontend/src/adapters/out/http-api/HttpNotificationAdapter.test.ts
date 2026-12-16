import { describe, expect, it, vi } from 'vitest'
import { HttpNotificationAdapter } from './HttpNotificationAdapter'

const prefs = { notifyOwnActions: true, notifyBookings: false, attachInvite: true, notifyAdminAlerts: false }
const settings = { emailsEnabled: true, bookingsEnabled: false, adminAlertsEnabled: true }

describe('HttpNotificationAdapter: contrato con la API', () => {
  it('getPreferences: GET /api/profile/notifications y mapea campo a campo', async () => {
    const h = vi.fn().mockResolvedValue({ ...prefs, extra: 'no debe pasar' })
    expect(await new HttpNotificationAdapter(h as never).getPreferences()).toEqual(prefs)
    expect(h).toHaveBeenCalledWith('/api/profile/notifications')
  })

  it('updatePreferences: PUT /api/profile/notifications con las cuatro preferencias', async () => {
    const h = vi.fn().mockResolvedValue(prefs)
    expect(await new HttpNotificationAdapter(h as never).updatePreferences(prefs)).toEqual(prefs)
    expect(h).toHaveBeenCalledWith('/api/profile/notifications', 'PUT', prefs)
  })

  it('getSettings y updateSettings: /api/admin/notifications/settings', async () => {
    const h = vi.fn().mockResolvedValue(settings)
    const adapter = new HttpNotificationAdapter(h as never)
    expect(await adapter.getSettings()).toEqual(settings)
    expect(h).toHaveBeenCalledWith('/api/admin/notifications/settings')
    expect(await adapter.updateSettings(settings)).toEqual(settings)
    expect(h).toHaveBeenCalledWith('/api/admin/notifications/settings', 'PUT', settings)
  })

  it('getUsage: GET /api/admin/notifications/usage', async () => {
    const h = vi.fn().mockResolvedValue({ sentLast24Hours: 3, sentLast14Days: 40 })
    expect(await new HttpNotificationAdapter(h as never).getUsage()).toEqual({ sentLast24Hours: 3, sentLast14Days: 40 })
    expect(h).toHaveBeenCalledWith('/api/admin/notifications/usage')
  })
})
