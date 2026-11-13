import { useRewards } from '../../rewards/hooks/useRewards'
import { RewardIcon } from '../../rewards/components/RewardIcon'

/** Unlocked badges glow; locked ones show how close the player is. Unlocked achievements sort first. */
export function AchievementShowcase() {
  const { data, isLoading } = useRewards()
  const achievements = [...(data?.achievements ?? [])].sort(
    (a, b) => Number(b.unlocked) - Number(a.unlocked),
  )
  const unlocked = achievements.filter((achievement) => achievement.unlocked).length

  if (!isLoading && achievements.length === 0) return null

  return (
    <section aria-labelledby="achievements-heading" className="glass rounded-3xl p-6 sm:p-7">
      <div className="flex items-baseline justify-between gap-3">
        <h2 id="achievements-heading" className="font-display text-xl font-bold text-white">
          Achievements
        </h2>
        {!isLoading && (
          <p className="text-sm text-slate-400">
            {unlocked} of {achievements.length} unlocked
          </p>
        )}
      </div>
      {isLoading ? (
        <div
          className="mt-5 grid gap-3 sm:grid-cols-2 xl:grid-cols-3"
          role="status"
          aria-label="Loading achievements"
        >
          {[0, 1, 2].map((tile) => (
            <div key={tile} className="h-24 animate-pulse rounded-2xl bg-white/5" />
          ))}
        </div>
      ) : (
        <ul className="mt-5 grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
          {achievements.map((achievement) => {
            const fraction =
              achievement.target > 0 ? Math.min(1, achievement.progress / achievement.target) : 0
            return (
              <li
                key={achievement.code}
                className={`flex items-start gap-4 rounded-2xl border p-4 transition ${
                  achievement.unlocked
                    ? 'border-gold-400/40 bg-gold-400/5 shadow-[0_0_30px_-12px_rgba(245,185,66,0.5)]'
                    : 'border-white/10 bg-black/20'
                }`}
              >
                <span
                  className={`grid size-12 shrink-0 place-items-center rounded-xl ring-1 ${achievement.unlocked ? 'bg-gold-400/15 text-gold-300 ring-gold-400/40' : 'bg-white/5 text-slate-500 ring-white/10'}`}
                >
                  <RewardIcon
                    name={achievement.unlocked ? achievement.icon : 'lock'}
                    className="size-6"
                    aria-hidden="true"
                  />
                </span>
                <div className="min-w-0 flex-1">
                  <p
                    className={`font-semibold ${achievement.unlocked ? 'text-white' : 'text-slate-300'}`}
                  >
                    {achievement.title}
                  </p>
                  <p className="mt-0.5 text-xs leading-relaxed text-slate-400">
                    {achievement.description}
                  </p>
                  {!achievement.unlocked && (
                    <div
                      className="mt-2.5"
                      role="progressbar"
                      aria-label={`${achievement.title} progress`}
                      aria-valuemin={0}
                      aria-valuemax={achievement.target}
                      aria-valuenow={Math.min(achievement.progress, achievement.target)}
                    >
                      <div className="h-1.5 overflow-hidden rounded-full bg-white/10">
                        <div
                          className="h-full rounded-full bg-aqua-400/80"
                          style={{ width: `${fraction * 100}%` }}
                        />
                      </div>
                      <p className="mt-1 text-[11px] text-slate-500">
                        {achievement.progress} / {achievement.target}
                      </p>
                    </div>
                  )}
                </div>
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
