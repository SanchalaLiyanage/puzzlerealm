import { Download } from 'lucide-react'
import { buttonStyles } from '../../../components/ui/buttonStyles'
import type { AuthUser } from '../../auth/types'
import type { PlayerIdentity } from '../../player/api/playerApi'
import { buildDataExport, downloadJson, exportFileName } from '../logic/exportData'
import type { PlayerSettings } from '../types'
import { SettingsSection } from './controls'

interface DataSectionProps {
  user: AuthUser
  profile: PlayerIdentity | undefined
  settings: PlayerSettings | undefined
}

/** Data portability: the player can take a copy of what the app shows about them. Built in the browser; nothing is uploaded. */
export function DataSection({ user, profile, settings }: DataSectionProps) {
  return (
    <SettingsSection
      id="data"
      icon={Download}
      title="Your data"
      description="Download a copy of your account details, profile and preferences."
    >
      <div className="flex flex-wrap items-center justify-between gap-4">
        <p className="max-w-lg text-sm text-slate-300">
          The file is a readable JSON document created on your device. It never contains your
          password.
        </p>
        <button
          type="button"
          onClick={() =>
            downloadJson(buildDataExport(user, profile, settings), exportFileName(user.username))
          }
          className={buttonStyles('outline', 'md')}
        >
          <Download className="size-4" aria-hidden="true" /> Download my data
        </button>
      </div>
    </SettingsSection>
  )
}
