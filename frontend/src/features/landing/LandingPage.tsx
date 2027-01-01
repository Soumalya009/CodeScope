import Logo from '../../components/Logo'
import { Link } from 'react-router'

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

export default function LandingPage() {
  return (
    <main className="mx-auto max-w-6xl px-6 py-6">
      <header className="flex items-center justify-between">
        <Logo />
        <Link to="/login" className="rounded-full border border-slate-700 px-5 py-2 hover:border-cyan-400">
          Log in
        </Link>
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
          <Link to="/register"
            className="mt-8 inline-block rounded-full bg-cyan-500 px-7 py-3 font-semibold text-slate-950">
            Create an account
          </Link>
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

      <div className="grid gap-6 border-t border-slate-800 py-10 md:grid-cols-3">
        {features.map(([title, text]) => (
          <div key={title}>
            <h2 className="text-lg font-semibold">{title}</h2>
            <p className="mt-2 text-slate-400">{text}</p>
          </div>
        ))}
      </div>
    </main>
  )
}

