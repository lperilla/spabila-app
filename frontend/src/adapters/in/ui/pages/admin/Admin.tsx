import { useState } from 'react'
import type { SiteInfo } from '@/domain/site/model'
import Tabs from '@/adapters/in/ui/components/Tabs'
import { Page, PageTitle } from '@/adapters/in/ui/kit'
import AdminBookings from './AdminBookings'
import AdminPlaces from './AdminPlaces'
import AdminSite from './AdminSite'
import AdminUsers from './AdminUsers'

const TABS = [
  { id: 'users', label: 'Usuarios' },
  { id: 'places', label: 'Lugares y espacios' },
  { id: 'bookings', label: 'Reservas' },
  { id: 'site', label: 'Sitio' },
] as const

export default function Admin({ site, onSiteChange }: { site: SiteInfo; onSiteChange: (site: SiteInfo) => void }) {
  const [tab, setTab] = useState<(typeof TABS)[number]['id']>('users')

  return (
    <Page>
      <PageTitle title="Administración" />
      <Tabs label="Secciones de administración" idPrefix="admin" tabs={TABS} value={tab} onChange={setTab}>
        {tab === 'users' && <AdminUsers />}
        {tab === 'places' && <AdminPlaces />}
        {tab === 'bookings' && <AdminBookings />}
        {tab === 'site' && <AdminSite site={site} onChange={onSiteChange} />}
      </Tabs>
    </Page>
  )
}
