import { Position, ReactFlow, Background, Controls } from '@xyflow/react'
import '@xyflow/react/dist/style.css'
import { buildGraph } from './graphModel'
import type { Impact } from './graphModel'

// Changed, directly affected, indirectly affected.
const colours = ['#ff8152', '#ffd166', '#bda8ff']

export default function ImpactGraph({ impacts }: { impacts: Impact[] }) {
  const graph = buildGraph(impacts)
  const nodes = graph.nodes.map((n) => ({
    id: n.id,
    position: { x: n.x, y: n.y },
    data: { label: n.label },
    sourcePosition: Position.Right,
    targetPosition: Position.Left,
    style: {
      width: 260,
      wordBreak: 'break-all' as const,
      background: '#1e1733',
      color: '#f5f1ff',
      border: `2px solid ${colours[Math.min(n.distance, 2)]}`,
    },
  }))
  const edges = graph.edges.map((e) => ({ ...e, markerEnd: { type: 'arrowclosed' as const } }))

  return (
    <div className="mt-3">
      <p>
        <span style={{ color: colours[0] }}>Changed</span> -{' '}
        <span style={{ color: colours[1] }}>Direct</span> -{' '}
        <span style={{ color: colours[2] }}>Indirect</span>. Arrows point from caller to called.
      </p>
      <div className="mt-2 h-96 rounded-md border border-slate-800">
        <ReactFlow nodes={nodes} edges={edges} className="dark" fitView minZoom={0.1}
          nodesConnectable={false} edgesFocusable={false}>
          <Background />
          <Controls showInteractive={false} />
        </ReactFlow>
      </div>
    </div>
  )
}
