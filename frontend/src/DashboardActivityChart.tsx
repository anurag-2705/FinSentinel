import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from 'recharts'

import type { FraudDashboardActivity } from './services/dashboardService'

interface DashboardActivityChartProps {
  data: FraudDashboardActivity[]
}

export default function DashboardActivityChart({
  data,
}: DashboardActivityChartProps) {
  return (
    <ResponsiveContainer width="100%" height="100%">
      <AreaChart data={data}>
        <defs>
          <linearGradient
            id="transactionGradient"
            x1="0"
            y1="0"
            x2="0"
            y2="1"
          >
            <stop offset="0%" stopColor="#3b82f6" stopOpacity={0.25} />
            <stop offset="100%" stopColor="#3b82f6" stopOpacity={0} />
          </linearGradient>

          <linearGradient
            id="flaggedGradient"
            x1="0"
            y1="0"
            x2="0"
            y2="1"
          >
            <stop offset="0%" stopColor="#a78bfa" stopOpacity={0.25} />
            <stop offset="100%" stopColor="#a78bfa" stopOpacity={0} />
          </linearGradient>
        </defs>

        <CartesianGrid
          strokeDasharray="3 3"
          stroke="#263244"
          vertical={false}
        />

        <XAxis
          dataKey="day"
          stroke="#8190a5"
          tickLine={false}
          axisLine={false}
        />

        <YAxis
          stroke="#8190a5"
          tickLine={false}
          axisLine={false}
        />

        <Tooltip
          contentStyle={{
            background: '#151e2d',
            border: '1px solid #334155',
            borderRadius: '10px',
            color: '#fff',
          }}
        />

        <Area
          type="monotone"
          dataKey="transactions"
          stroke="#3b82f6"
          fill="url(#transactionGradient)"
          strokeWidth={2}
        />

        <Area
          type="monotone"
          dataKey="flagged"
          stroke="#a78bfa"
          fill="url(#flaggedGradient)"
          strokeWidth={2}
        />
      </AreaChart>
    </ResponsiveContainer>
  )
}
