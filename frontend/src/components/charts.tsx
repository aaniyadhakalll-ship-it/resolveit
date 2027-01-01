// Chart building blocks (Recharts), styled once so every chart matches:
// one blue for single-series bars, a fixed blue/orange pair for two-series lines,
// thin marks, rounded bar ends, quiet grid lines, and a hover tooltip on every chart.

import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'

export const SERIES = {
  blue: '#257de0',
  orange: '#f47230',
}
const GRID = '#e5e7eb'
const AXIS_TEXT = '#475a7d'

const tooltipStyle = {
  contentStyle: { borderRadius: 8, borderColor: '#e2e8f0', fontSize: 12 },
  cursor: { fill: 'rgba(37,125,224,0.06)' },
}

/** Vertical bars: one value per label. */
export function SimpleBarChart({ data, xKey, yKey, valueLabel, height = 240 }: {
  data: object[]
  xKey: string
  yKey: string
  valueLabel: string
  height?: number
}) {
  return (
    <ResponsiveContainer width="100%" height={height}>
      <BarChart data={data} margin={{ top: 8, right: 8, bottom: 0, left: -16 }}>
        <CartesianGrid vertical={false} stroke={GRID} />
        <XAxis dataKey={xKey} tickLine={false} axisLine={{ stroke: GRID }} tick={{ fill: AXIS_TEXT, fontSize: 12 }} />
        <YAxis allowDecimals={false} tickLine={false} axisLine={false} tick={{ fill: AXIS_TEXT, fontSize: 12 }} />
        <Tooltip {...tooltipStyle} />
        <Bar dataKey={yKey} name={valueLabel} fill={SERIES.blue} radius={[4, 4, 0, 0]} maxBarSize={48} />
      </BarChart>
    </ResponsiveContainer>
  )
}

/** Horizontal bars: good for category names that are too long for a vertical axis. */
export function HorizontalBarChart({ data, labelKey, valueKey, valueLabel }: {
  data: object[]
  labelKey: string
  valueKey: string
  valueLabel: string
}) {
  const height = Math.max(160, data.length * 36 + 24)
  return (
    <ResponsiveContainer width="100%" height={height}>
      <BarChart data={data} layout="vertical" margin={{ top: 0, right: 16, bottom: 0, left: 8 }}>
        <CartesianGrid horizontal={false} stroke={GRID} />
        <XAxis type="number" allowDecimals={false} tickLine={false} axisLine={false} tick={{ fill: AXIS_TEXT, fontSize: 12 }} />
        <YAxis type="category" dataKey={labelKey} width={110} tickLine={false} axisLine={false} tick={{ fill: AXIS_TEXT, fontSize: 12 }} />
        <Tooltip {...tooltipStyle} />
        <Bar dataKey={valueKey} name={valueLabel} fill={SERIES.blue} radius={[0, 4, 4, 0]} barSize={18} />
      </BarChart>
    </ResponsiveContainer>
  )
}

/** Two lines over time (created vs resolved). */
export function TrendLineChart({ data, xKey, series, height = 280 }: {
  data: object[]
  xKey: string
  series: { key: string; label: string; color: string }[]
  height?: number
}) {
  return (
    <ResponsiveContainer width="100%" height={height}>
      <LineChart data={data} margin={{ top: 8, right: 16, bottom: 0, left: -16 }}>
        <CartesianGrid vertical={false} stroke={GRID} />
        <XAxis dataKey={xKey} tickLine={false} axisLine={{ stroke: GRID }} tick={{ fill: AXIS_TEXT, fontSize: 12 }} minTickGap={24} />
        <YAxis allowDecimals={false} tickLine={false} axisLine={false} tick={{ fill: AXIS_TEXT, fontSize: 12 }} />
        <Tooltip contentStyle={tooltipStyle.contentStyle} cursor={{ stroke: '#94a3b8', strokeDasharray: '3 3' }} />
        <Legend verticalAlign="top" align="right" iconType="plainline" wrapperStyle={{ fontSize: 12, color: AXIS_TEXT, paddingBottom: 8 }} />
        {series.map((s) => (
          <Line
            key={s.key}
            type="linear"
            dataKey={s.key}
            name={s.label}
            stroke={s.color}
            strokeWidth={2}
            dot={{ r: 4, strokeWidth: 2, stroke: '#ffffff', fill: s.color }}
            activeDot={{ r: 5, strokeWidth: 2, stroke: '#ffffff' }}
          />
        ))}
      </LineChart>
    </ResponsiveContainer>
  )
}
