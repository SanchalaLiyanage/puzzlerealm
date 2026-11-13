import { Gift } from 'lucide-react'
import { useMemo, useState } from 'react'
import { toApiError } from '../../../api/httpClient'
import { Container } from '../../../components/layout/Container'
import { ErrorMessage } from '../../../components/ui/ErrorMessage'
import { LoadingSpinner } from '../../../components/ui/LoadingSpinner'
import { AchievementsPanel, MyRewardsPanel, StoreEmpty } from '../components/CollectionPanels'
import { ConfirmRedeemDialog } from '../components/ConfirmRedeemDialog'
import { ProgressPanel } from '../components/ProgressPanel'
import { RewardCard } from '../components/RewardCard'
import { SummaryCards } from '../components/SummaryCards'
import { useRedeemReward, useRewards } from '../hooks/useRewards'
import {
  REWARD_TABS,
  STORE_FILTERS,
  type CatalogItem,
  type RewardTab,
  type StoreFilter,
} from '../types'

export function RewardsPage() {
  const { data, error, isPending, refetch } = useRewards()
  const redeem = useRedeemReward()
  const [tab, setTab] = useState<RewardTab>('store')
  const [filter, setFilter] = useState<StoreFilter>('ALL')
  const [pendingItem, setPendingItem] = useState<CatalogItem | null>(null)
  const [claimed, setClaimed] = useState<string | null>(null)

  const catalogIcons = useMemo(
    () => Object.fromEntries((data?.catalog ?? []).map((item) => [item.code, item.icon])),
    [data],
  )
  const visible = useMemo(
    () =>
      (data?.catalog ?? []).filter((item) => {
        if (filter === 'AFFORDABLE') return item.affordable
        if (filter === 'LOCKED') return !item.affordable && !item.limitReached
        return true
      }),
    [data, filter],
  )

  const closeDialog = () => {
    setPendingItem(null)
    redeem.reset()
  }
  const confirm = () => {
    if (!pendingItem) return
    const item = pendingItem
    redeem.mutate(item.code, {
      onSuccess: () => {
        setClaimed(`${item.name} added to My Rewards.`)
        setPendingItem(null)
      },
    })
  }

  return (
    <Container className="py-8 sm:py-10">
      <header className="flex items-center gap-4">
        <Gift
          className="size-12 shrink-0 text-gold-400 sm:size-14"
          strokeWidth={1.5}
          aria-hidden="true"
        />
        <div>
          <h1 className="font-display text-3xl font-extrabold tracking-tight text-white sm:text-4xl">
            Rewards
          </h1>
          <p className="mt-1 text-slate-300">
            Earn points, unlock achievements, and claim exciting rewards!
          </p>
        </div>
      </header>

      {isPending ? (
        <div className="mt-8 flex items-center gap-3 text-slate-300">
          <LoadingSpinner /> Loading your rewards…
        </div>
      ) : error && !data ? (
        <div className="mt-8 space-y-4">
          <ErrorMessage message={toApiError(error).message} />
          <button
            type="button"
            onClick={() => void refetch()}
            className="rounded-xl border border-white/15 px-4 py-2 text-sm font-semibold text-white hover:bg-white/10"
          >
            Try again
          </button>
        </div>
      ) : data ? (
        <div className="mt-8 grid gap-6 xl:grid-cols-[minmax(0,1fr)_20rem]">
          <div className="min-w-0 space-y-6">
            <SummaryCards summary={data.summary} />

            <div role="tablist" aria-label="Rewards sections" className="flex flex-wrap gap-2">
              {REWARD_TABS.map((entry) => {
                const selected = entry.value === tab
                return (
                  <button
                    key={entry.value}
                    type="button"
                    role="tab"
                    id={`rewards-tab-${entry.value}`}
                    aria-selected={selected}
                    aria-controls="rewards-panel"
                    onClick={() => {
                      setTab(entry.value)
                      setClaimed(null)
                    }}
                    className={`rounded-full border px-5 py-2.5 text-sm font-semibold transition ${selected ? 'border-gold-400/70 bg-linear-to-b from-gold-300 to-gold-500 text-realm-950' : 'border-white/15 bg-realm-900/60 text-white hover:bg-white/10'}`}
                  >
                    {entry.label}
                  </button>
                )
              })}
            </div>

            <div role="status" aria-live="polite" className="empty:hidden">
              {claimed && (
                <p className="rounded-xl border border-emerald-400/30 bg-emerald-400/10 px-4 py-3 text-sm text-emerald-200">
                  {claimed}
                </p>
              )}
            </div>

            <div role="tabpanel" id="rewards-panel" aria-labelledby={`rewards-tab-${tab}`}>
              {tab === 'store' && (
                <section aria-labelledby="store-heading">
                  <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
                    <h2
                      id="store-heading"
                      className="font-display text-2xl font-extrabold text-white"
                    >
                      Redeem Rewards
                    </h2>
                    <label className="flex items-center gap-2 text-sm text-slate-300">
                      <span className="sr-only">Filter rewards</span>
                      <select
                        value={filter}
                        onChange={(event) => setFilter(event.target.value as StoreFilter)}
                        className="rounded-xl border border-white/15 bg-realm-900 px-4 py-2 text-sm font-medium text-white"
                      >
                        {STORE_FILTERS.map((option) => (
                          <option key={option.value} value={option.value}>
                            {option.label}
                          </option>
                        ))}
                      </select>
                    </label>
                  </div>
                  {visible.length === 0 ? (
                    <StoreEmpty />
                  ) : (
                    <ul
                      aria-label="Reward store"
                      className="grid gap-4 sm:grid-cols-2 2xl:grid-cols-4"
                    >
                      {visible.map((item) => (
                        <RewardCard
                          key={item.code}
                          item={item}
                          pointsNeeded={item.cost - data.summary.availablePoints}
                          onRedeem={(picked) => {
                            setClaimed(null)
                            setPendingItem(picked)
                          }}
                        />
                      ))}
                    </ul>
                  )}
                </section>
              )}
              {tab === 'mine' && (
                <MyRewardsPanel redemptions={data.redemptions} onBrowse={() => setTab('store')} />
              )}
              {tab === 'achievements' && <AchievementsPanel achievements={data.achievements} />}
            </div>
          </div>

          <ProgressPanel summary={data.summary} catalogIcons={catalogIcons} />
        </div>
      ) : null}

      {pendingItem && data && (
        <ConfirmRedeemDialog
          item={pendingItem}
          balance={data.summary.availablePoints}
          pending={redeem.isPending}
          error={redeem.error ? toApiError(redeem.error).message : null}
          onConfirm={confirm}
          onCancel={closeDialog}
        />
      )}
    </Container>
  )
}
