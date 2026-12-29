export type Impact = { method: string; distance: number; path: string[] }

export function short(method: string) {
  const [type, signature] = method.split('#')
  return `${type.split('.').pop()}.${signature}`
}

// Changed methods sit on the right; each step further away moves one column left.
export function buildGraph(impacts: Impact[]) {
  const distances = new Map<string, number>()
  const edges = new Map<string, { id: string; source: string; target: string }>()
  for (const { path } of impacts) {
    path.forEach((method, i) => {
      distances.set(method, path.length - 1 - i)
      const next = path[i + 1]
      if (next) edges.set(`${method}>${next}`, { id: `${method}>${next}`, source: method, target: next })
    })
  }
  const rows = new Map<number, number>()
  const nodes = [...distances].map(([id, distance]) => {
    const row = rows.get(distance) ?? 0
    rows.set(distance, row + 1)
    return { id, label: short(id), distance, x: -distance * 340, y: row * 90 }
  })
  return { nodes, edges: [...edges.values()] }
}
