import { platformStats } from '../data'

export function StatsStrip() {
  return (
    <section
      aria-label="Platform highlights"
      className="mx-auto max-w-[1600px] px-5 pb-12 pt-10 sm:px-8 xl:px-[11%]"
    >
      <ul className="grid grid-cols-2 gap-y-8 border-t border-white/10 pt-8 lg:grid-cols-4 lg:gap-y-0">
        {platformStats.map(({ icon: Icon, value, label, emphasis }, index) => (
          <li
            key={label}
            className={`flex items-center justify-center gap-4 ${index > 0 ? 'lg:border-l lg:border-white/15' : ''}`}
          >
            <Icon className="size-10 shrink-0 text-sky-300" strokeWidth={1.5} aria-hidden="true" />
            <p className="leading-tight">
              <span
                className={
                  emphasis
                    ? 'block font-semibold text-white'
                    : 'block text-2xl font-semibold text-white'
                }
              >
                {value}
              </span>
              <span className="block text-sm text-slate-300">{label}</span>
            </p>
          </li>
        ))}
      </ul>
    </section>
  )
}
