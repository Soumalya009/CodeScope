import { expect, test } from 'vitest'
import { buildGraph } from './graphModel'

test('puts each method once, with the changed one on the right', () => {
  const graph = buildGraph([
    { method: 'p.B#b()', distance: 1, path: ['p.B#b()', 'p.C#c()'] },
    { method: 'p.A#a()', distance: 2, path: ['p.A#a()', 'p.B#b()', 'p.C#c()'] },
  ])

  expect(graph.nodes).toHaveLength(3)
  expect(graph.edges).toHaveLength(2)
  expect(graph.nodes.find((n) => n.id === 'p.C#c()')).toMatchObject({ distance: 0, label: 'C.c()' })
})
