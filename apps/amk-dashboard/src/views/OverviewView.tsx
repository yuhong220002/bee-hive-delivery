import { BrainCircuit, BriefcaseBusiness, CircleAlert, MessageSquareText, Target } from 'lucide-react'
import {
  KPI_CARDS,
  MESSAGE_ROWS,
  OVERVIEW_SUGGESTIONS,
  PENDING_ITEMS,
  USER_SEGMENTS,
  WEEKDAY_BARS,
  WEEKDAY_LABELS,
} from '@/data/dashboard'

const DOMAIN_OVERVIEW = [
  ['AI客服', '会话高峰主要集中在订单核销、机构活动支持和产品咨询场景。', MessageSquareText],
  ['AI运营', '高潜机构与待激活客户的触达效率较上周提升，活动执行节奏稳定。', Target],
  ['AI策略', 'AB Test 和活动策略复盘正在形成稳定沉淀，仍有 7 个异常策略待分析。', BrainCircuit],
  ['AI操盘手', '经营数据已接近目标线，供给侧波动和订单异常是当前主要风险点。', BriefcaseBusiness],
] as const

function OverviewView() {
  return (
    <>
      <section className="mb-5 grid gap-4 xl:grid-cols-[1.55fr_0.95fr]">
        <div className="dashboard-card p-5">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <p className="text-sm font-semibold text-foreground">平台总览</p>
              <p className="mt-1 text-xs text-muted-foreground">汇总客服、运营、策略与经营四类工作台状态</p>
            </div>
            <span className="soft-chip bg-brand-soft text-primary">URS 对齐版</span>
          </div>
          <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-4">
            {KPI_CARDS.map((card) => (
              <div key={card.label} className="rounded-xl border border-border/80 bg-white p-4">
                <p className="text-xs font-medium text-muted-foreground">{card.label}</p>
                <div className="mt-3 flex items-end justify-between gap-3">
                  <p className="text-2xl font-semibold tracking-tight text-foreground">{card.value}</p>
                  <span className={`rounded-full px-2.5 py-1 text-[11px] font-semibold ${card.tone === 'success' ? 'bg-success/10 text-success' : 'bg-warning/16 text-warning-foreground'}`}>
                    {card.delta}
                  </span>
                </div>
              </div>
            ))}
          </div>

          <div className="mt-5 rounded-xl bg-muted/72 p-4">
            <div className="mb-4 flex items-center justify-between">
              <div>
                <p className="text-sm font-semibold text-foreground">平台活跃趋势</p>
                <p className="mt-1 text-xs text-muted-foreground">观察客服响应、活动执行和策略复盘活跃度变化</p>
              </div>
              <button className="soft-chip bg-white">近 7 天</button>
            </div>
            <div className="grid grid-cols-7 gap-3">
              {WEEKDAY_BARS.map((height, idx) => (
                <div key={`${height}-${idx}`} className="space-y-2 text-center">
                  <div className="flex h-44 items-end justify-center rounded-xl bg-white px-3 pb-3 pt-5 shadow-card">
                    <div className="w-full rounded-lg bg-[linear-gradient(180deg,hsl(162_100%_50%),hsl(212_100%_62%),hsl(249_100%_67%))]" style={{ height: `${height}%` }} />
                  </div>
                  <p className="text-[11px] font-medium text-muted-foreground">{WEEKDAY_LABELS[idx]}</p>
                </div>
              ))}
            </div>
          </div>
        </div>

        <div className="space-y-4">
          <div className="dashboard-card p-5">
            <div className="mb-4 flex items-center justify-between">
              <div>
                <p className="text-sm font-semibold text-foreground">待处理事项</p>
                <p className="mt-1 text-xs text-muted-foreground">需要客服、运营、策略和经营侧联动处理的任务</p>
              </div>
              <span className="soft-chip">4 项</span>
            </div>
            <div className="space-y-3">
              {PENDING_ITEMS.map(([title, module, hint]) => (
                <div key={title} className="rounded-xl border border-border/80 bg-muted/55 p-3.5">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <p className="text-sm font-semibold text-foreground">{title}</p>
                      <p className="mt-1 text-xs text-muted-foreground">{module}</p>
                    </div>
                    <span className="soft-chip bg-white">{hint}</span>
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="dashboard-card p-5">
            <div className="mb-4 flex items-center justify-between">
              <div>
                <p className="text-sm font-semibold text-foreground">重点人群分层</p>
                <p className="mt-1 text-xs text-muted-foreground">围绕高潜、待激活和复购重点客户进行管理</p>
              </div>
            </div>
            <div className="space-y-4">
              {USER_SEGMENTS.map((segment) => (
                <div key={segment.label}>
                  <div className="mb-1.5 flex items-center justify-between text-sm">
                    <span className="text-foreground">{segment.label}</span>
                    <span className="font-semibold text-foreground">{segment.count}</span>
                  </div>
                  <div className="h-3 rounded-full bg-muted">
                    <div className={`h-3 rounded-full ${segment.color}`} style={{ width: `${Math.min(segment.count / 10, 100)}%` }} />
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      <section className="mb-4 grid gap-4 xl:grid-cols-4">
        {DOMAIN_OVERVIEW.map(([title, desc, Icon]) => (
          <div key={title} className="dashboard-card p-4">
            <div className="flex items-start gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-brand-soft text-primary">
                <Icon className="h-4.5 w-4.5" />
              </div>
              <div>
                <p className="text-sm font-semibold text-foreground">{title}</p>
                <p className="mt-1 text-xs leading-5 text-muted-foreground">{desc}</p>
              </div>
            </div>
          </div>
        ))}
      </section>

      <section className="grid gap-4 xl:grid-cols-[1.1fr_1fr]">
        <div className="dashboard-card p-5">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <p className="text-sm font-semibold text-foreground">近期重点记录</p>
              <p className="mt-1 text-xs text-muted-foreground">聚焦高优先会话、活动和策略复盘事项</p>
            </div>
            <button className="soft-chip bg-white">查看明细</button>
          </div>
          <div className="overflow-hidden rounded-xl border border-border/80 bg-white">
            <table className="w-full text-left text-sm">
              <thead className="bg-muted/70 text-xs uppercase tracking-[0.12em] text-muted-foreground">
                <tr>
                  <th className="px-4 py-3 font-medium">主题</th>
                  <th className="px-4 py-3 font-medium">渠道</th>
                  <th className="px-4 py-3 font-medium">负责人</th>
                  <th className="px-4 py-3 font-medium">状态</th>
                </tr>
              </thead>
              <tbody>
                {MESSAGE_ROWS.map((row) => (
                  <tr key={row.name} className="border-t border-border/70">
                    <td className="px-4 py-3.5 text-foreground">{row.name}</td>
                    <td className="px-4 py-3.5 text-muted-foreground">{row.channel}</td>
                    <td className="px-4 py-3.5 text-muted-foreground">{row.owner}</td>
                    <td className="px-4 py-3.5"><span className="soft-chip bg-muted/60">{row.status}</span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="dashboard-card p-5">
          <div className="mb-4 flex items-center justify-between">
            <div>
              <p className="text-sm font-semibold text-foreground">重点建议</p>
              <p className="mt-1 text-xs text-muted-foreground">基于当前平台状态生成的协同建议</p>
            </div>
            <button className="soft-chip bg-white">AI建议</button>
          </div>
          <div className="space-y-3">
            {OVERVIEW_SUGGESTIONS.map(([title, desc]) => (
              <div key={title} className="rounded-xl border border-border/80 bg-muted/55 p-4">
                <div className="flex items-start gap-3">
                  <div className="mt-1 flex h-9 w-9 items-center justify-center rounded-lg bg-[linear-gradient(135deg,hsl(249_100%_67%),hsl(212_100%_62%),hsl(162_100%_50%))] text-white">
                    <CircleAlert className="h-4.5 w-4.5" />
                  </div>
                  <div>
                    <p className="text-sm font-semibold text-foreground">{title}</p>
                    <p className="mt-1 text-sm leading-6 text-muted-foreground">{desc}</p>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>
    </>
  )
}

export default OverviewView
