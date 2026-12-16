import { useState } from 'react'
import type { SiteInfo } from '@/domain/site/model'
import { isSuperAdmin, type UserRole } from '@/domain/user/model'
import Tabs from '@/adapters/in/ui/components/Tabs'
import { Page, PageTitle } from '@/adapters/in/ui/kit'
import AdminBookings from './AdminBookings'
import AdminNotifications from './AdminNotifications'
import AdminPlaces from './AdminPlaces'
import AdminSecurity from './AdminSecurity'
import AdminSite from './AdminSite'
import AdminUsers from './AdminUsers'

const TABS = [
  { id: 'users', label: 'Usuarios' },
  { id: 'places', label: 'Lugares y espacios' },
  { id: 'bookings', label: 'Reservas' },
  { id: 'site', label: 'Sitio' },
  { id: 'notifications', label: 'Correos' },
  { id: 'security', label: 'Seguridad' },
] as const

type TabId = (typeof TABS)[number]['id']

/** Solo el superadministrador ve estas secciones (el servidor lo impone igualmente). */
const SUPER_ADMIN_ONLY: readonly TabId[] = ['site', 'notifications', 'security']

export default function Admin({
  role,
  site,
  onSiteChange,
}: {
  role: UserRole
  site: SiteInfo
  onSiteChange: (site: SiteInfo) => void
}) {
  const [tab, setTab] = useState<TabId>('users')
  const tabs = TABS.filter((t) => isSuperAdmin(role) || !SUPER_ADMIN_ONLY.includes(t.id))

  return (
    <Page width="wide">
      <PageTitle title="Administración" />
      <Tabs label="Secciones de administración" idPrefix="admin" tabs={tabs} value={tab} onChange={setTab}>
        {tab === 'users' && <AdminUsers role={role} />}
        {tab === 'places' && <AdminPlaces />}
        {tab === 'bookings' && <AdminBookings />}
        {/* Formularios cortos: se limitan para que los campos no se estiren a todo el ancho. */}
        {tab === 'site' && (
          <div className="max-w-3xl">
            <AdminSite site={site} onChange={onSiteChange} />
          </div>
        )}
        {tab === 'notifications' && (
          <div className="max-w-3xl">
            <AdminNotifications />
          </div>
        )}
        {tab === 'security' && <AdminSecurity />}
      </Tabs>
    </Page>
  )
}
