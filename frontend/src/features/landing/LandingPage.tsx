import { Link } from 'react-router'
import Logo from '../../components/Logo'
import preview from './preview.png'

const ripple = [
  { label: 'Changed', name: 'PaymentService.pay()', style: 'border-orange-400' },
  { label: 'Directly affected', name: 'OrderService.checkout()', style: 'border-cyan-400' },
  { label: 'Indirectly affected', name: 'OrderController.submit()', style: 'border-blue-400' },
]

const features = [
  ['See the impact', 'Find which methods depend on your change, and the chain that links them.'],
  ['Understand the risk', 'A score from 0 to 100 that shows every reason behind it.'],
  ['Know what to test', 'Suggestions from the tests that already exist in your repository.'],
]

const steps = [
  ['Connect GitHub', 'Choose which repositories CodeScope may read.'],
  ['Pick two commits', 'Select an older and a newer version of your code.'],
  ['Read the report', 'See affected methods, the risk score and tests to run.'],
]

const safety = [
  ['Read-only access', 'CodeScope cannot change anything in your repositories.'],
  ['Encrypted tokens', 'Your GitHub tokens are encrypted before they are saved.'],
  ['Never runs your code', 'A copy is read as text only. Removing the repository deletes it.'],
]

const button = 'inline-block rounded-full bg-cyan-500 px-7 py-3 font-semibold text-slate-950'

function Columns({ items, numbered }: { items: string[][]; numbered?: boolean }) {
  return (
    <div className="mt-6 grid gap-6 md:grid-cols-3">
      {items.map(([title, text], i) => (
        <div key={title} className="rounded-2xl border border-slate-800 bg-slate-900 p-5">
          {numbered && <p className="text-3xl font-semibold text-cyan-400">{i + 1}</p>}
          <h3 className="text-lg font-semibold">{title}</h3>
          <p className="mt-2 text-slate-400">{text}</p>
        </div>
      ))}
    </div>
  )
}

export default function LandingPage() {
  return (
    <main className="mx-auto max-w-6xl px-6 py-6">
      <header className="flex items-center justify-between">
        <Logo />
        <Link to="/login" className="rounded-full border border-slate-700 px-5 py-2">Log in</Link>
      </header>

      <div className="grid items-center gap-12 py-16 lg:grid-cols-2">
        <div>
          <h1 className="font-bold leading-tight" style={{ fontSize: 'clamp(2.4rem, 6vw, 4rem)' }}>
            See the impact behind every code change.
          </h1>
          <p className="mt-5 max-w-lg text-lg text-slate-400">
            Compare two commits of your Java repository and find out what else could be affected
            before you merge.
          </p>
          <Link to="/register" className={`mt-8 ${button}`}>Create an account</Link>
        </div>

        <div className="rounded-2xl border border-slate-800 bg-slate-900 p-6">
          <p className="text-sm text-slate-400">An example of how a change spreads</p>
          {ripple.map((step, i) => (
            <div key={step.name} style={{ marginLeft: `${i * 2}rem`, animationDelay: `${i * 0.35}s` }}
              className={`ripple-step mt-4 rounded-xl border-2 p-4 ${step.style}`}>
              <p className="text-sm text-slate-400">{step.label}</p>
              <p className="break-all font-medium">{step.name}</p>
            </div>
          ))}
        </div>
      </div>

      <Columns items={features} />

      <div className="pt-20">
        <h2 className="text-2xl font-semibold">How it works</h2>
        <Columns items={steps} numbered />
      </div>

      <div className="pt-20">
        <h2 className="text-2xl font-semibold">An impact graph from CodeScope</h2>
        <img src={preview} alt="Graph of a changed method and the methods that call it"
          loading="lazy" className="mt-6 w-full rounded-2xl border border-slate-800" />
      </div>

      <div className="pt-20">
        <h2 className="text-2xl font-semibold">Your code stays safe</h2>
        <Columns items={safety} />
      </div>

      <div className="py-20 text-center">
        <h2 className="text-3xl font-semibold">Check your next change before you merge</h2>
        <p className="mx-auto mt-3 max-w-xl text-slate-400">
          Works with Java repositories. The risk score is rule-based, and some code links can be missed.
        </p>
        <Link to="/register" className={`mt-6 ${button}`}>Get started</Link>
      </div>

      <footer className="flex flex-wrap justify-between gap-3 border-t border-slate-800 py-6 text-sm text-slate-400">
        <p>Built by Soumalya with Java, Spring Boot, React and Python.</p>
        <a href="https://github.com/Soumalya009/CodeScope" className="text-blue-400">View the code on GitHub</a>
      </footer>
    </main>
  )
}
