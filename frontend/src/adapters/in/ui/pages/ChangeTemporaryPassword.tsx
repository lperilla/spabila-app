import type { CurrentUser } from '@/domain/user/model'
import { Muted, Page, PageTitle } from '../kit'
import { PasswordCard } from './Profile'

/** Única pantalla disponible mientras la contraseña sea temporal (la fijó un administrador). */
export default function ChangeTemporaryPassword({ me, onChanged }: { me: CurrentUser; onChanged: () => void }) {
  return (
    <Page width="wide">
      <PageTitle title="Elige tu contraseña" />
      <Muted className="mb-4">
        Un administrador ha restablecido tu contraseña. Escribe la contraseña temporal que te ha entregado como
        «contraseña actual» y elige una nueva para continuar.
      </Muted>
      <div className="max-w-3xl">
        <PasswordCard profile={me} onChanged={onChanged} />
      </div>
    </Page>
  )
}
