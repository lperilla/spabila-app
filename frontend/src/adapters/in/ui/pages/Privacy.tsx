import { ArrowLeft } from 'lucide-react'
import { type ReactNode } from 'react'
import { Button, Card, Muted, Page, PageTitle } from '../kit'

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="grid gap-2">
      <h2 className="text-lg font-semibold text-slate-900">{title}</h2>
      <div className="grid gap-2 leading-relaxed text-slate-700">{children}</div>
    </section>
  )
}

export default function Privacy({ onBack }: { onBack?: () => void }) {
  return (
    <Page width="wide">
      {onBack && (
        <Button variant="ghost" icon={<ArrowLeft className="size-4" aria-hidden="true" />} onClick={onBack} className="-ml-3 mb-2">
          Volver
        </Button>
      )}
      <PageTitle title="Política de privacidad" />
      <Muted className="mb-5">Resumen de qué datos guarda este servicio de reserva de espacios y para qué.</Muted>
      <Card className="grid gap-x-12 gap-y-6 p-6 lg:grid-cols-2">
        <Section title="Qué datos guardamos">
          <ul className="list-disc space-y-1 pl-5">
            <li>Tu nombre y apellidos y tu correo electrónico, que das al crear la cuenta.</li>
            <li>Si quieres, tu teléfono, tu cargo y una foto de perfil, que puedes cambiar o quitar cuando quieras desde «Mi perfil».</li>
            <li>Tu contraseña, solo como huella cifrada (bcrypt): nadie, ni los administradores, puede leerla.</li>
            <li>Tus reservas: espacio, día y hora, y, si quieres, el motivo, un color y un emoji. Se guardan también las canceladas.</li>
            <li>El nombre y el logo de la compañía que administra el sitio, si los ha configurado: son públicos y los ve cualquiera, incluso sin cuenta.</li>
            <li>Los avisos por correo pendientes de enviar, y los ya enviados durante 14 días como máximo. Una vez entregados a Resend, el proveedor puede conservar un registro del envío según sus propias condiciones.</li>
            <li>Los intentos fallidos de acceso (correo y hora del último), para bloquear temporalmente el acceso tras varios fallos seguidos. Se borran al día siguiente.</li>
          </ul>
        </Section>
        <Section title="Para qué los usamos">
          <p>
            Solo para gestionar el acceso al servicio y las reservas de los espacios. No se usan para publicidad ni se
            ceden a terceros; solo intervienen los proveedores técnicos que se explican en «Servicios que intervienen».
          </p>
          <p>
            Te enviamos correos técnicos, nunca publicidad: solicitud, aprobación, bloqueo o eliminación de tu cuenta, cambio o
            restablecimiento de contraseña por un administrador, cambio de datos de perfil, y confirmación, cambio o cancelación de tus reservas, con una invitación de
            calendario adjunta. Nunca incluyen tu contraseña. Los administradores reciben un aviso de cada solicitud
            de acceso nueva.
          </p>
          <p>
            Por defecto no te avisamos de lo que haces tú mismo (por ejemplo, crear tu propia reserva): solo de lo que
            cambia otra persona en tus reservas y de lo que afecta a tu cuenta. Puedes cambiarlo en «Mi perfil»; los
            avisos de cuenta y seguridad se envían siempre. Guardamos esas preferencias mientras exista tu cuenta.
          </p>
        </Section>
        <Section title="Quién puede verlos">
          <p>
            Los administradores ven los datos de las cuentas y de las reservas para aprobar accesos y resolver
            conflictos. Tu teléfono, tu cargo y tu foto solo los ven tú y los administradores. El resto de usuarios con sesión ve en el calendario qué tramos horarios están ocupados, el nombre de
            quien reservó, el motivo, el color y el emoji de la reserva, pero no su correo. No escribas en el motivo
            datos que no quieras que vea cualquier persona que use el calendario.
          </p>
        </Section>
        <Section title="Servicios que intervienen">
          <p>
            Para enviarte los correos técnicos usamos Resend, un proveedor de envío de correo. Recibe tu dirección de
            correo y el contenido de cada aviso (por ejemplo, el espacio, el día y la hora de una reserva, su motivo si
            lo escribiste y la invitación de calendario) solo para entregarlo. No lo usa para otros fines.
          </p>
          <p>
            El acceso a este servicio pasa por Cloudflare, que enruta las conexiones y las cifra (HTTPS). Estos
            proveedores pueden tratar datos fuera del Espacio Económico Europeo.
          </p>
          <p>
            Al crear una cuenta, el formulario incluye Cloudflare Turnstile, una comprobación que distingue a las
            personas de los programas automáticos. Para ello Cloudflare recibe datos técnicos de tu navegador y tu
            dirección IP; nosotros solo recibimos si la comprobación ha sido correcta.
          </p>
        </Section>
        <Section title="Cookies">
          <p>
            Usamos únicamente cookies técnicas imprescindibles para mantener tu sesión iniciada y proteger los
            formularios. No hay cookies de seguimiento ni de analítica.
          </p>
        </Section>
        <Section title="Cuánto tiempo los guardamos">
          <p>Mientras tu cuenta exista. Los avisos enviados se borran a los 14 días. Las copias de seguridad, que incluyen tu foto y el logo del sitio, se conservan un máximo de 14 días. Si quitas la foto, deja de estar en el servicio al momento y desaparece de las copias al cumplirse ese plazo.</p>
        </Section>
        <Section title="Tus derechos">
          <p>
            Puedes pedir acceso a tus datos, que los corrijan o que los supriman, o que bloqueen tu cuenta, contactando
            con la persona que administra este servicio en tu comunidad u organización, que es quien responde del
            tratamiento. Si un administrador elimina tu cuenta, se borran también tu foto y todas tus reservas. Si
            restablece tu contraseña, te entrega una temporal que tendrás que cambiar al entrar; nunca te la envía por
            correo.
          </p>
        </Section>
      </Card>
    </Page>
  )
}
