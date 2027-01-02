import RiskBars from '../analysis/RiskBars'
import type { Risk } from '../analysis/RiskBars'

export type { Risk }

// The same card as on a saved analysis.
export default function RiskSummary({ risk }: { risk: Risk }) {
  return <RiskBars risk={risk} />
}
