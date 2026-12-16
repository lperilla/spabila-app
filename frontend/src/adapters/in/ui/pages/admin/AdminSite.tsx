import { ImagePlus, Trash2 } from 'lucide-react'
import { FormEvent, useRef, useState } from 'react'
import { SITE_LIMITS, type SiteInfo } from '@/domain/site/model'
import { useUseCases } from '@/bootstrap/UseCaseProvider'
import { ErrorMessage, OkMessage } from '@/adapters/in/ui/components/Message'
import { useNotice } from '@/adapters/in/ui/hooks/useNotice'
import { ACCEPT_PHOTOS, prepareLogo } from '@/adapters/in/ui/imageResize'
import { Button, Card, Field, Input, Muted } from '@/adapters/in/ui/kit'

/** Identidad del sitio: nombre de la compañía y logo, que se ven junto a la marca de spabila. */
export default function AdminSite({ site, onChange }: { site: SiteInfo; onChange: (site: SiteInfo) => void }) {
  return (
    <div className="grid items-start gap-4 lg:grid-cols-2">
      <NameCard site={site} onChange={onChange} />
      <LogoCard site={site} onChange={onChange} />
    </div>
  )
}

function NameCard({ site, onChange }: { site: SiteInfo; onChange: (site: SiteInfo) => void }) {
  const { updateSiteName } = useUseCases()
  const notice = useNotice()
  const [busy, setBusy] = useState(false)
  const [name, setName] = useState(site.name ?? '')

  async function submit(e: FormEvent) {
    e.preventDefault()
    notice.clear()
    setBusy(true)
    try {
      const saved = await updateSiteName.execute({ name })
      onChange(saved)
      setName(saved.name ?? '')
      notice.done(saved.name ? 'Nombre guardado.' : 'Nombre quitado.')
    } catch (err) {
      notice.fail(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <Card aria-labelledby="site-name">
      <h2 id="site-name" className="mb-4 text-lg font-bold text-slate-900">
        Nombre de la compañía
      </h2>
      <form onSubmit={submit} className="grid gap-4">
        <Field label="Nombre (opcional)">
          <Input
            value={name}
            onChange={(e) => setName(e.target.value)}
            maxLength={SITE_LIMITS.name}
            autoComplete="organization"
          />
        </Field>
        <Muted className="-mt-2">Se muestra junto al logo de spabila, también antes de entrar. Déjalo vacío para quitarlo.</Muted>
        <ErrorMessage error={notice.error} />
        <OkMessage text={notice.ok} />
        <div>
          <Button type="submit" loading={busy}>
            Guardar nombre
          </Button>
        </div>
      </form>
    </Card>
  )
}

function LogoCard({ site, onChange }: { site: SiteInfo; onChange: (site: SiteInfo) => void }) {
  const { setSiteLogo, removeSiteLogo } = useUseCases()
  const notice = useNotice()
  const [busy, setBusy] = useState(false)
  const input = useRef<HTMLInputElement>(null)

  async function run(action: () => Promise<SiteInfo>, message: string) {
    notice.clear()
    setBusy(true)
    try {
      onChange(await action())
      notice.done(message)
    } catch (err) {
      notice.fail(err)
    } finally {
      setBusy(false)
    }
  }

  function pick(file: File | undefined) {
    if (input.current) input.current.value = '' // permite elegir de nuevo el mismo fichero
    if (file) void run(async () => setSiteLogo.execute({ logo: await prepareLogo(file) }), 'Logo actualizado.')
  }

  return (
    <Card aria-labelledby="site-logo">
      <h2 id="site-logo" className="mb-4 text-lg font-bold text-slate-900">
        Logo del sitio
      </h2>
      <div className="flex flex-wrap items-center gap-4">
        <div className="grid h-24 w-40 place-items-center rounded-xl border border-slate-200 bg-slate-50 p-2">
          {site.logoUrl ? (
            <img src={site.logoUrl} alt="Logo actual del sitio" className="max-h-full max-w-full object-contain" />
          ) : (
            <Muted>Sin logo</Muted>
          )}
        </div>
        <div className="grid gap-2">
          <div className="flex flex-wrap gap-2">
            <input
              ref={input}
              type="file"
              accept={ACCEPT_PHOTOS}
              className="sr-only"
              aria-label="Elegir logo del sitio"
              tabIndex={-1}
              onChange={(e) => pick(e.target.files?.[0])}
            />
            <Button
              variant="secondary"
              loading={busy}
              icon={<ImagePlus className="size-4" aria-hidden="true" />}
              onClick={() => input.current?.click()}
            >
              {site.logoUrl ? 'Cambiar logo' : 'Subir logo'}
            </Button>
            {site.logoUrl && (
              <Button
                variant="danger"
                disabled={busy}
                icon={<Trash2 className="size-4" aria-hidden="true" />}
                onClick={() => run(() => removeSiteLogo.execute(), 'Logo eliminado.')}
              >
                Quitar logo
              </Button>
            )}
          </div>
          <Muted>JPEG, PNG o WebP; mejor PNG con fondo transparente. Se reduce sin recortar. Lo ve cualquiera, incluso sin cuenta.</Muted>
        </div>
      </div>
      <div className="mt-3 grid gap-3">
        <ErrorMessage error={notice.error} />
        <OkMessage text={notice.ok} />
      </div>
    </Card>
  )
}
