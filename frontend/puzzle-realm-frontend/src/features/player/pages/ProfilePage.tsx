import { Container } from '../../../components/layout/Container'
import { PageIntro } from '../../../components/ui/PageIntro'
import { useAuth } from '../../auth/hooks/useAuth'

export function ProfilePage() {
  const { data: user } = useAuth()
  if (!user) return null

  const details = [
    { label: 'Display name', value: user.displayName },
    { label: 'Username', value: user.username },
    { label: 'Email', value: user.email },
    { label: 'Role', value: user.role === 'ADMIN' ? 'Administrator' : 'Player' },
  ]

  return (
    <Container className="py-10 sm:py-14">
      <PageIntro eyebrow="Player profile" title="Your account" description="Your identity and progress, managed securely by the server." />
      <section aria-label="Account details" className="mt-12 max-w-2xl rounded-3xl border border-white/10 glass p-6 sm:p-8">
        <div className="flex items-center gap-5">
          <span className="grid size-16 place-items-center rounded-full bg-linear-to-b from-gold-300 to-gold-500 font-display text-2xl font-bold text-realm-950" aria-hidden="true">
            {user.displayName.charAt(0).toUpperCase()}
          </span>
          <div>
            <p className="font-display text-xl font-bold text-white">{user.displayName}</p>
            <p className="text-sm text-slate-400">@{user.username}</p>
          </div>
        </div>
        <dl className="mt-8 divide-y divide-white/10 text-sm">
          {details.map(({ label, value }) => (
            <div key={label} className="flex justify-between gap-4 py-3">
              <dt className="text-slate-400">{label}</dt>
              <dd className="truncate font-medium text-white">{value}</dd>
            </div>
          ))}
        </dl>
      </section>
    </Container>
  )
}
