const SETTINGS_SECTIONS = [
  { id: 'profile', label: 'Profile' },
  { id: 'appearance', label: 'Appearance' },
  { id: 'gameplay', label: 'Gameplay' },
  { id: 'notifications', label: 'Notifications' },
  { id: 'privacy', label: 'Privacy' },
  { id: 'security', label: 'Security' },
  { id: 'data', label: 'Your data' },
] as const

/** In-page navigation: plain anchors, so it works without JavaScript state and with the keyboard. */
export function SettingsNav() {
  return (
    <nav aria-label="Settings sections" className="lg:sticky lg:top-24">
      <ul className="flex gap-2 overflow-x-auto pb-2 lg:flex-col lg:overflow-visible lg:pb-0">
        {SETTINGS_SECTIONS.map(({ id, label }) => (
          <li key={id} className="shrink-0">
            <a
              href={`#${id}`}
              className="block rounded-xl px-4 py-2.5 text-sm font-semibold text-slate-300 transition hover:bg-white/5 hover:text-white"
            >
              {label}
            </a>
          </li>
        ))}
      </ul>
    </nav>
  )
}
