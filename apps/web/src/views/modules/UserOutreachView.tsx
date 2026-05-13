import { useState, useRef, useEffect } from 'react'
import { Eye, Search, X, MessageSquare, ChevronDown, Check, Sparkles } from 'lucide-react'
import Dialog from '@/components/widgets/Dialog'
import Tabs, { type TabItem } from '@/components/widgets/Tabs'

type ChannelKey = 'all' | 'wecom' | 'miniprogram' | 'sms'
type StatusKey = 'all' | 'running' | 'completed' | 'cancelled'

const TABS: TabItem[] = [
  { key: 'all', label: '全部' },
  { key: 'wecom', label: '企微好友' },
  { key: 'miniprogram', label: '小程序' },
  { key: 'sms', label: '短信' },
]

const TAG_OPTIONS = ['全部用户', '高价值用户', '新用户', '沉睡用户', 'VIP用户', '复购用户']

const MOCK_TASKS = [
  { id: '1', name: '春季新品推荐-精华液', channel: '企微好友', scope: 12, sendTime: '2024-03-28 14:30', status: 'completed', content: '春季新品精华液上市，深层保湿焕亮肌肤，点击了解详情', tags: ['rfm-high', 'new-user'] },
  { id: '2', name: '会员日活动通知', channel: '小程序', scope: 8, sendTime: '2024-03-27 10:15', status: 'running', content: '', tags: [] },
  { id: '3', name: '618大促预热', channel: '短信', scope: 5, sendTime: '2024-03-26 16:45', status: 'completed', content: '', tags: [] },
  { id: '4', name: '敏感肌专享优惠', channel: '企微好友', scope: 15, sendTime: '2024-03-25 09:00', status: 'cancelled', content: '敏感肌专属优惠，温和配方呵护肌肤', tags: ['rfm-high'] },
  { id: '5', name: '新品体验官招募', channel: '小程序', scope: 3, sendTime: '2024-03-24 11:20', status: 'completed', content: '', tags: [] },
  { id: '6', name: '母亲节礼盒促销', channel: '短信', scope: 20, sendTime: '2024-03-23 15:30', status: 'running', content: '', tags: ['repurchase'] },
  { id: '7', name: '复购提醒-洁面乳', channel: '企微好友', scope: 6, sendTime: '2024-03-22 14:00', status: 'completed', content: '您的洁面乳即将用完，现有限时优惠提醒您复购', tags: ['repurchase'] },
]

const CHANNEL_STATS: Record<ChannelKey, { users: number; times: number; messages: number; rate: string }> = {
  all: { users: 126.8, times: 286.5, messages: 156, rate: '45.2%' },
  wecom: { users: 86.2, times: 156.3, messages: 98, rate: '62.8%' },
  miniprogram: { users: 28.5, times: 68.2, messages: 42, rate: '38.5%' },
  sms: { users: 8.6, times: 42.0, messages: 12, rate: '72.3%' },
}

const CHANNEL_TRENDS: Record<Exclude<ChannelKey, 'all'>, Array<{ date: string; [key: string]: number | string }>> = {
  wecom: [
    { date: '03/21', sent: 12, reached: 8.5, replied: 3.2 },
    { date: '03/22', sent: 15, reached: 10.2, replied: 4.1 },
    { date: '03/23', sent: 18, reached: 12.5, replied: 5.3 },
    { date: '03/24', sent: 14, reached: 9.8, replied: 3.8 },
    { date: '03/25', sent: 16, reached: 11.2, replied: 4.5 },
    { date: '03/26', sent: 20, reached: 14.5, replied: 6.2 },
    { date: '03/27', sent: 22, reached: 16.0, replied: 7.1 },
  ],
  miniprogram: [
    { date: '03/21', sent: 8, clicked: 3.2, converted: 0.8 },
    { date: '03/22', sent: 10, clicked: 4.1, converted: 1.2 },
    { date: '03/23', sent: 12, clicked: 5.5, converted: 1.5 },
    { date: '03/24', sent: 9, clicked: 3.8, converted: 0.9 },
    { date: '03/25', sent: 11, clicked: 4.8, converted: 1.3 },
    { date: '03/26', sent: 14, clicked: 6.2, converted: 1.8 },
    { date: '03/27', sent: 16, clicked: 7.5, converted: 2.1 },
  ],
  sms: [
    { date: '03/21', sent: 5, delivered: 4.8, replied: 0.6 },
    { date: '03/22', sent: 6, delivered: 5.8, replied: 0.8 },
    { date: '03/23', sent: 8, delivered: 7.6, replied: 1.2 },
    { date: '03/24', sent: 5, delivered: 4.9, replied: 0.7 },
    { date: '03/25', sent: 7, delivered: 6.8, replied: 1.0 },
    { date: '03/26', sent: 9, delivered: 8.7, replied: 1.5 },
    { date: '03/27', sent: 10, delivered: 9.8, replied: 1.8 },
  ],
}

const TAG_GROUPS = [
  { name: 'RFM分层', color: '#6366f1', tags: [{ id: 'rfm-high', label: '高价值', hits: 2340 }, { id: 'rfm-mid', label: '中价值', hits: 4520 }, { id: 'rfm-low', label: '低价值', hits: 8230 }] },
  { name: '用户阶段', color: '#22c55e', tags: [{ id: 'new-user', label: '新用户', hits: 3120 }, { id: 'old-user', label: '老用户', hits: 5680 }, { id: 'high-potential', label: '高潜力', hits: 1230 }] },
  { name: '活跃度', color: '#f59e0b', tags: [{ id: 'high-active', label: '高活跃', hits: 3420 }, { id: 'normal-active', label: '普通活跃', hits: 4120 }, { id: 'low-active', label: '低活跃', hits: 2860 }, { id: 'silent', label: '沉默用户', hits: 605 }] },
  { name: '消费能力', color: '#ef4444', tags: [{ id: 'consumption-high', label: '高消费', hits: 1820 }, { id: 'consumption-mid', label: '中等消费', hits: 6540 }, { id: 'consumption-low', label: '低消费', hits: 4320 }, { id: 'repurchase', label: '复购用户', hits: 3890 }, { id: 'no-repurchase', label: '未复购', hits: 2340 }] },
  { name: '肌肤属性', color: '#ec4899', tags: [{ id: 'skin-dry', label: '干性肌肤', hits: 3420 }, { id: 'skin-oily', label: '油性肌肤', hits: 2890 }, { id: 'skin-sensitive', label: '敏感肌', hits: 1560 }] },
  { name: '用户态度', color: '#8b5cf6', tags: [{ id: 'positive', label: '积极用户', hits: 1890 }] },
]

const ALL_TAG_OPTIONS = TAG_GROUPS.flatMap((g) => g.tags)

const getTagLabel = (tagId: string) => ALL_TAG_OPTIONS.find((t) => t.id === tagId)?.label ?? tagId

// 渲染标签 badge 列表，逻辑同 TagSelectorPopover 的 displayStr
function renderTagBadges(selectedTagIds: string[], className = '') {
  if (selectedTagIds.length === 0) {
    return <span className="text-xs text-muted-foreground">全部用户</span>
  }
  return (
    <div className="flex flex-wrap gap-1">
      {TAG_GROUPS.map((group) => {
        const groupTagIds = group.tags.map((t) => t.id)
        const selectedInGroup = selectedTagIds.filter((id) => groupTagIds.includes(id))
        if (selectedInGroup.length === 0) return null
        return (
          <div key={group.name} className="flex items-center gap-0.5">
            {selectedInGroup.length === 1 ? (
              <span
                className="rounded-full px-1.5 py-0.5 text-[10px] font-medium"
                style={{ backgroundColor: `${group.color}18`, color: group.color }}
              >
                {group.tags.find((t) => t.id === selectedInGroup[0])?.label}
              </span>
            ) : (
              <span
                className="rounded-full px-1.5 py-0.5 text-[10px] font-medium"
                style={{ backgroundColor: `${group.color}18`, color: group.color }}
              >
                ({selectedInGroup.map((id) => group.tags.find((t) => t.id === id)?.label).join(' || ')})
              </span>
            )}
          </div>
        )
      })}
    </div>
  )
}

// TODO: 替换为真实 AI 接口调用
async function generateAIContent(taskName: string, tagIds: string[]): Promise<string> {
  // 示例请求结构:
  // const res = await fetch(resolveUrl('/api/admin/v1/content/generate'), {
  //   method: 'POST',
  //   headers: { 'Content-Type': 'application/json' },
  //   body: JSON.stringify({ taskName, tagIds }),
  // })
  // const json = await res.json()
  // return json.data.content

  // 模拟响应延迟
  await new Promise((r) => setTimeout(r, 600))

  const labels = tagIds.map((id) => getTagLabel(id)).filter(Boolean)
  const tagStr = labels.length > 0 ? `针对${labels.join('、')}用户` : ''
  const template = [
    `${tagStr}的专属福利来啦！${taskName}，精选优质内容，点击了解详情，超值优惠等你来享！`,
    `亲爱的用户，${tagStr ? `${tagStr}的` : ''}您有一份专属推荐：${taskName}，品质保证，限时特惠，错过不再有！`,
    `${tagStr ? `${tagStr}，` : ''}${taskName}新鲜出炉！专业推荐，诚意满满，立即查看不容错过！`,
  ]
  return template[Math.floor(Math.random() * template.length)]
}

// 定时发送时间校验：不能早于现在
function isScheduledTimeValid(scheduledTime: string): boolean {
  if (!scheduledTime) return false
  return new Date(scheduledTime) > new Date()
}

// 计算预计触达人数：同组内 OR，不同组之间 AND（简化估算：取各组最大值之和）
function calcReach(selectedTagIds: string[]): number {
  if (selectedTagIds.length === 0) return 0
  const total = TAG_GROUPS.reduce((sum, group) => {
    const groupSelected = group.tags.filter((t) => selectedTagIds.includes(t.id))
    if (groupSelected.length === 0) return sum
    const maxHits = Math.max(...group.tags.map((t) => t.hits))
    return sum + maxHits
  }, 0)
  return total
}

const BOUND_ACCOUNTS = [
  { id: '1', name: '小美-美妆顾问', avatar: '美' },
  { id: '2', name: '小丽-护肤专家', avatar: '丽' },
  { id: '3', name: '小雪-会员服务', avatar: '雪' },
  { id: '4', name: '小雅-产品导购', avatar: '雅' },
]

function UserOutreachView() {
  const [activeTab, setActiveTab] = useState<ChannelKey>('all')
  const [searchText, setSearchText] = useState('')

  // Wecom tasks list state
  const [wecomTasks, setWecomTasks] = useState(MOCK_TASKS.filter(t => t.channel === '企微好友'))
  const [miniTasks, setMiniTasks] = useState(MOCK_TASKS.filter(t => t.channel === '小程序'))
  const [detailTask, setDetailTask] = useState<(typeof MOCK_TASKS)[0] | null>(null)

  // Mini program form state
  const [miniForm, setMiniForm] = useState({
    name: '',
    link: '',
    content: '',
    sendTime: 'immediate' as 'immediate' | 'scheduled',
    scheduledTime: '',
  })

  // Mini AI generating state
  const [miniGenerating, setMiniGenerating] = useState(false)

  // SMS tasks list state
  const [smsTasks, setSmsTasks] = useState(MOCK_TASKS.filter(t => t.channel === '短信'))

  // SMS form state
  const [smsForm, setSmsForm] = useState({
    name: '',
    tags: [] as string[],
    content: '',
    sendTime: 'immediate' as 'immediate' | 'scheduled',
    scheduledTime: '',
  })

  // SMS AI generating state
  const [smsGenerating, setSmsGenerating] = useState(false)

  // Wecom AI generating state
  const [wecomGenerating, setWecomGenerating] = useState(false)
  const [wecomForm, setWecomForm] = useState({
    name: '',
    messageType: '营销',
    sendTime: 'immediate',
    scheduledTime: '',
    selectedAccounts: [] as string[],
    content: '',
    customerTags: [] as string[],
  })

  const getStatusBadge = (taskStatus: string) => {
    switch (taskStatus) {
      case 'running':
        return <span className="inline-block w-14 text-center rounded-full bg-primary/12 px-1 py-0.5 text-xs font-medium text-primary whitespace-nowrap">执行中</span>
      case 'completed':
        return <span className="inline-block w-14 text-center rounded-full bg-success/12 px-1 py-0.5 text-xs font-medium text-success whitespace-nowrap">已完成</span>
      case 'cancelled':
        return <span className="inline-block w-14 text-center rounded-full bg-muted/60 px-1 py-0.5 text-xs font-medium text-muted-foreground whitespace-nowrap">已取消</span>
      default:
        return null
    }
  }

  const formatRelativeTime = (timeStr: string) => {
    const now = new Date()
    const pad = (n: number) => String(n).padStart(2, '0')
    const parseDate = (s: string) => {
      const [datePart, timePart] = s.split(' ')
      const [y, m, d] = datePart.split('-').map(Number)
      const [h, min] = timePart ? timePart.split(':').map(Number) : [0, 0]
      return new Date(y, m - 1, d, h, min)
    }
    const t = parseDate(timeStr)
    const diffMs = now.getTime() - t.getTime()
    const diffSec = Math.floor(diffMs / 1000)
    const diffMin = Math.floor(diffSec / 60)
    const diffHour = Math.floor(diffMin / 60)
    const diffDay = Math.floor(diffHour / 24)

    if (diffSec < 60) return '刚刚'
    if (diffMin < 60) return `${diffMin}分钟前`
    if (diffHour < 24) return `${diffHour}小时前`
    if (diffDay === 1) return '昨天'
    if (diffDay < 7) return `${diffDay}天前`
    if (t.getFullYear() === now.getFullYear()) {
      return `${pad(t.getMonth() + 1)}-${pad(t.getDate())}`
    }
    return `${t.getFullYear()}-${pad(t.getMonth() + 1)}-${pad(t.getDate())}`
  }

  const stats = CHANNEL_STATS[activeTab]
  const trends = activeTab === 'all' ? CHANNEL_TRENDS.wecom : CHANNEL_TRENDS[activeTab]

  const renderTrendChart = (data: Array<{ date: string; [key: string]: number | string }>, valueKeys: string[], colors: string[]) => {
    return (
      <div className="flex items-end gap-1">
        {data.map((item) => (
          <div key={item.date} className="flex flex-1 flex-col items-center gap-1">
            <div className="flex gap-0.5">
              {valueKeys.map((key, idx) => (
                <div
                  key={key}
                  className="rounded-t"
                  style={{
                    height: `${(Number(item[key]) / 25) * 60}px`,
                    width: '12px',
                    backgroundColor: colors[idx],
                  }}
                />
              ))}
            </div>
            <span className="text-[10px] text-muted-foreground">{item.date}</span>
          </div>
        ))}
      </div>
    )
  }

  const toggleAccount = (id: string) => {
    setWecomForm(prev => ({
      ...prev,
      selectedAccounts: prev.selectedAccounts.includes(id)
        ? prev.selectedAccounts.filter(a => a !== id)
        : [...prev.selectedAccounts, id]
    }))
  }

  const handleViewDetail = (task: (typeof MOCK_TASKS)[0]) => {
    setDetailTask(task)
  }

  const handleCancelTask = (taskId: string) => {
    setWecomTasks(prev => prev.map(t => t.id === taskId ? { ...t, status: 'cancelled' } : t))
    setDetailTask(null)
  }

  const handleCopyTask = (task: (typeof MOCK_TASKS)[0]) => {
    setWecomForm({
      name: `${task.name}（副本）`,
      messageType: '营销',
      sendTime: 'immediate',
      scheduledTime: '',
      selectedAccounts: BOUND_ACCOUNTS.slice(0, 1).map(a => a.id) as string[],
      content: task.content,
      customerTags: [],
    })
    setDetailTask(null)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const handleCreateTask = () => {
    if (!wecomForm.content || !wecomForm.name) return
    if (wecomForm.sendTime === 'scheduled' && !isScheduledTimeValid(wecomForm.scheduledTime)) return
    const reach = calcReach(wecomForm.customerTags)
    const scope = Math.round(reach / 10000)
    const newTask = {
      id: String(Date.now()),
      name: wecomForm.name,
      channel: '企微好友',
      scope,
      sendTime: wecomForm.sendTime === 'immediate'
        ? new Date().toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).replace(/\//g, '-')
        : wecomForm.scheduledTime,
      status: 'running',
      content: wecomForm.content,
      tags: wecomForm.customerTags,
    }
    setWecomTasks(prev => [newTask, ...prev])
    setWecomForm({ name: '', messageType: '营销', sendTime: 'immediate', scheduledTime: '', selectedAccounts: [], content: '', customerTags: [] as string[] })
  }

  const handleCreateMiniTask = () => {
    if (!miniForm.name) return
    if (miniForm.sendTime === 'scheduled' && !isScheduledTimeValid(miniForm.scheduledTime)) return
    const newTask = {
      id: String(Date.now()),
      name: miniForm.name,
      channel: '小程序',
      scope: 0,
      sendTime: miniForm.sendTime === 'immediate'
        ? new Date().toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).replace(/\//g, '-')
        : miniForm.scheduledTime,
      status: 'running',
      content: miniForm.content,
      tags: [] as string[],
    }
    setMiniTasks(prev => [newTask, ...prev])
    setMiniForm({ name: '', link: '', content: '', sendTime: 'immediate', scheduledTime: '' })
  }

  const handleCreateSmsTask = () => {
    if (!smsForm.name || !smsForm.content) return
    if (smsForm.sendTime === 'scheduled' && !isScheduledTimeValid(smsForm.scheduledTime)) return
    const reach = calcReach(smsForm.tags)
    const scope = Math.round(reach / 10000)
    const newTask = {
      id: String(Date.now()),
      name: smsForm.name,
      channel: '短信',
      scope,
      sendTime: smsForm.sendTime === 'immediate'
        ? new Date().toLocaleString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit' }).replace(/\//g, '-')
        : smsForm.scheduledTime,
      status: 'running',
      content: smsForm.content,
      tags: [] as string[],
    }
    setSmsTasks(prev => [newTask, ...prev])
    setSmsForm({ name: '', tags: [], content: '', sendTime: 'immediate', scheduledTime: '' })
  }

  const renderChannelContent = () => {
    if (activeTab === 'all') {
      return (
        <div className="space-y-4">
          <div className="grid gap-4 md:grid-cols-4">
            <StatCard label="触达用户数" value={`${stats.users}万`} />
            <StatCard label="触达人次" value={`${stats.times}万`} />
            <StatCard label="发送消息数" value={`${stats.messages}万`} />
            <StatCard label="整体触达率" value={stats.rate} />
          </div>

          <div className="rounded-xl border border-border/80 bg-white p-4">
            <p className="mb-3 text-sm font-semibold text-foreground">各渠道触达分布</p>
            <div className="space-y-2">
              {[
                { name: '企微好友', value: 68, color: 'bg-success' },
                { name: '小程序', value: 22, color: 'bg-primary' },
                { name: '短信', value: 10, color: 'bg-warning' },
              ].map((item) => (
                <div key={item.name} className="flex items-center gap-2">
                  <span className="w-20 text-xs text-muted-foreground">{item.name}</span>
                  <div className="flex-1 h-2 rounded-full bg-muted/50 overflow-hidden">
                    <div className={`h-full rounded-full ${item.color}`} style={{ width: `${item.value}%` }} />
                  </div>
                  <span className="w-8 text-xs font-medium text-foreground">{item.value}%</span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )
    }

    if (activeTab === 'wecom') {
      return (
        <div className="space-y-4">
          {/* 新建群发 + 群发列表 上下布局 */}
          <div className="flex flex-col gap-4">
            {/* 上方：新建群发 */}
            <div className="rounded-xl border border-border/80 bg-white">
              <div className="flex items-center justify-between border-b border-border/70 px-4 py-3">
                <div className="flex items-center gap-2">
                  <MessageSquare className="h-4 w-4 text-primary" />
                  <span className="text-sm font-semibold text-foreground">新建群发</span>
                </div>
              </div>

              <div className="p-4 space-y-3">
                {/* 群发名称 */}
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-foreground">群发名称</label>
                  <input
                    type="text"
                    value={wecomForm.name}
                    onChange={(e) => setWecomForm({ ...wecomForm, name: e.target.value })}
                    placeholder="输入群发任务名称"
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                  />
                </div>

                {/* 发送范围 */}
                <TagSelectorPopover
                  selectedTags={wecomForm.customerTags}
                  onToggle={(tagId) =>
                    setWecomForm((prev) => ({
                      ...prev,
                      customerTags: prev.customerTags.includes(tagId)
                        ? prev.customerTags.filter((t) => t !== tagId)
                        : [...prev.customerTags, tagId],
                    }))
                  }
                  onClear={() => setWecomForm((prev) => ({ ...prev, customerTags: [] }))}
                  label="发送范围"
                />
                {wecomForm.customerTags.length > 0 && (
                  <p className="text-xs text-muted-foreground">
                    预计触达：<span className="font-medium text-foreground">{calcReach(wecomForm.customerTags)}</span> 人
                  </p>
                )}

                {/* 员工账号 */}
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-foreground">员工账号</label>
                  <div className="flex flex-wrap gap-1.5">
                    {BOUND_ACCOUNTS.map((account) => {
                      const isSelected = wecomForm.selectedAccounts.includes(account.id)
                      return (
                        <button
                          key={account.id}
                          type="button"
                          onClick={() => toggleAccount(account.id)}
                          className={`flex items-center gap-1.5 rounded-md border px-2.5 py-1.5 text-xs ${
                            isSelected
                              ? 'border-primary/30 bg-primary/8 text-primary'
                              : 'border-border/70 bg-white text-muted-foreground hover:border-primary/50'
                          }`}
                        >
                          <span className="flex h-5 w-5 items-center justify-center rounded-full bg-muted text-[10px]">{account.avatar}</span>
                          {account.name.split('-')[0]}
                          {isSelected && <X className="h-3 w-3" />}
                        </button>
                      )
                    })}
                  </div>
                </div>

                {/* 消息内容 */}
                <div>
                  <div className="mb-1.5 flex items-center justify-between">
                    <label className="block text-xs font-medium text-foreground">消息内容</label>
                    <button
                      type="button"
                      disabled={wecomForm.customerTags.length === 0 || wecomGenerating}
                      onClick={async () => {
                        setWecomGenerating(true)
                        try {
                          const content = await generateAIContent(wecomForm.name, wecomForm.customerTags)
                          setWecomForm((prev) => ({ ...prev, content }))
                        } finally {
                          setWecomGenerating(false)
                        }
                      }}
                      className="flex items-center gap-1 rounded px-1.5 py-1 text-[10px] text-muted-foreground hover:text-primary disabled:cursor-not-allowed disabled:opacity-40"
                    >
                      <Sparkles className={`h-3 w-3 ${wecomGenerating ? 'animate-spin' : ''}`} />
                      {wecomGenerating ? '生成中...' : 'AI生成'}
                    </button>
                  </div>
                  <textarea
                    value={wecomForm.content}
                    onChange={(e) => setWecomForm({ ...wecomForm, content: e.target.value })}
                    placeholder="输入消息内容..."
                    rows={4}
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary resize-none"
                  />
                </div>

                {/* 发送时间 */}
                <div className="flex items-center gap-3">
                  {['立即发送', '定时发送'].map((opt) => (
                    <label key={opt} className="flex items-center gap-1.5 text-xs text-foreground">
                      <input
                        type="radio"
                        name="sendTime"
                        checked={wecomForm.sendTime === (opt === '立即发送' ? 'immediate' : 'scheduled')}
                        onChange={() => setWecomForm({ ...wecomForm, sendTime: opt === '立即发送' ? 'immediate' : 'scheduled' })}
                        className="text-primary focus:ring-primary"
                      />
                      {opt}
                    </label>
                  ))}
                  {wecomForm.sendTime === 'scheduled' && (
                    <div className="flex items-center gap-1">
                      <input
                        type="date"
                        value={wecomForm.scheduledTime ? wecomForm.scheduledTime.slice(0, 10) : ''}
                        onChange={(e) => {
                          const d = new Date(wecomForm.scheduledTime || Date.now())
                          const [year, month, day] = e.target.value.split('-')
                          d.setFullYear(Number(year), Number(month) - 1, Number(day))
                          setWecomForm({ ...wecomForm, scheduledTime: d.toISOString().slice(0, 16) })
                        }}
                        min={new Date().toISOString().slice(0, 10)}
                        className="w-36 rounded-md border border-border/70 bg-muted/30 px-2 py-1.5 text-xs text-foreground focus:border-primary focus:outline-none"
                      />
                      <input
                        type="time"
                        value={wecomForm.scheduledTime ? wecomForm.scheduledTime.slice(11, 16) : ''}
                        onChange={(e) => {
                          const d = new Date(wecomForm.scheduledTime || Date.now())
                          const [h, m] = e.target.value.split(':')
                          d.setHours(Number(h), Number(m))
                          setWecomForm({ ...wecomForm, scheduledTime: d.toISOString().slice(0, 16) })
                        }}
                        className="w-24 rounded-md border border-border/70 bg-muted/30 px-2 py-1.5 text-xs text-foreground focus:border-primary focus:outline-none"
                      />
                      {wecomForm.scheduledTime && !isScheduledTimeValid(wecomForm.scheduledTime) && (
                        <span className="text-xs text-destructive whitespace-nowrap">时间不能早于现在</span>
                      )}
                    </div>
                  )}
                </div>

                <button
                  type="button"
                  onClick={handleCreateTask}
                  disabled={!wecomForm.content || !wecomForm.name || (wecomForm.sendTime === 'scheduled' && !isScheduledTimeValid(wecomForm.scheduledTime))}
                  className="w-full rounded-md bg-primary py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  创建群发任务
                </button>
              </div>
            </div>

            {/* 下方：群发列表 */}
            <div className="rounded-xl border border-border/80 bg-white p-4">
              <div className="mb-3 flex items-center justify-between">
                <p className="text-sm font-semibold text-foreground">群发列表</p>
                <div className="flex items-center gap-1.5 rounded-md border border-border/70 bg-muted/30 px-2.5 py-1.5">
                  <Search className="h-3.5 w-3.5 text-muted-foreground" />
                  <input
                    type="text"
                    value={searchText}
                    onChange={(e) => setSearchText(e.target.value)}
                    placeholder="搜索任务名称..."
                    className="w-32 bg-transparent text-xs text-foreground placeholder:text-muted-foreground focus:outline-none"
                  />
                </div>
              </div>
              <div className="overflow-hidden rounded-xl border border-border/80">
                <table className="w-full text-left text-sm">
                  <thead className="bg-muted/70 text-xs uppercase tracking-[0.12em] text-muted-foreground">
                    <tr>
                      <th className="w-[22%] px-4 py-3 font-medium">任务名称</th>
                      <th className="w-[8%] px-4 py-3 font-medium">发送人</th>
                      <th className="w-[12%] px-4 py-3 font-medium">用户标签</th>
                      <th className="w-[10%] px-4 py-3 font-medium">发送范围</th>
                      <th className="w-[20%] px-4 py-3 font-medium">发送内容</th>
                      <th className="w-[14%] px-4 py-3 font-medium">发送时间</th>
                      <th className="w-[7%] px-4 py-3 font-medium">状态</th>
                      <th className="w-[7%] px-4 py-3 font-medium">操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    {wecomTasks
                      .filter(t => !searchText || t.name.toLowerCase().includes(searchText.toLowerCase()))
                      .map((task) => (
                        <tr key={task.id} className="border-t border-border/70 hover:bg-muted/40">
                          <td className="px-4 py-3.5 font-medium text-foreground">{task.name}</td>
                          <td className="px-4 py-3.5 text-muted-foreground">{BOUND_ACCOUNTS[0].name}</td>
                          <td className="px-4 py-3.5">
                            {renderTagBadges(task.tags)}
                          </td>
                          <td className="px-4 py-3.5 text-xs text-muted-foreground">{task.scope > 0 ? `约${task.scope}万` : '-'}</td>
                          <td className="px-4 py-3.5 text-muted-foreground truncate max-w-0" title={task.content}>{task.content}</td>
                          <td className="px-4 py-3.5 text-muted-foreground">{formatRelativeTime(task.sendTime)}</td>
                          <td className="px-4 py-3.5">{getStatusBadge(task.status)}</td>
                          <td className="px-4 py-3.5">
                            <button
                              type="button"
                              onClick={() => handleViewDetail(task)}
                              className="flex items-center gap-1 whitespace-nowrap text-xs text-primary hover:text-primary/80"
                            >
                              <Eye className="h-3.5 w-3.5" />
                              明细
                            </button>
                          </td>
                        </tr>
                      ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </div>
      )
    }

    if (activeTab === 'miniprogram') {
      return (
        <div className="space-y-4">
          {/* 新建小程序 + 列表 上下布局 */}
          <div className="flex flex-col gap-4">
            {/* 上方：新建小程序 */}
            <div className="rounded-xl border border-border/80 bg-white">
              <div className="flex items-center justify-between border-b border-border/70 px-4 py-3">
                <div className="flex items-center gap-2">
                  <MessageSquare className="h-4 w-4 text-primary" />
                  <span className="text-sm font-semibold text-foreground">新建小程序推送</span>
                </div>
              </div>

              <div className="p-4 space-y-3">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-foreground">推送名称</label>
                  <input
                    type="text"
                    value={miniForm.name}
                    onChange={(e) => setMiniForm({ ...miniForm, name: e.target.value })}
                    placeholder="输入推送任务名称"
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                  />
                </div>

                <div>
                  <label className="mb-1.5 block text-xs font-medium text-foreground">选择小程序</label>
                  <select
                    value={miniForm.link}
                    onChange={(e) => setMiniForm({ ...miniForm, link: e.target.value })}
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                  >
                    <option value="">请选择小程序</option>
                    <option value="product">商品详情小程序</option>
                    <option value="activity">活动专区小程序</option>
                    <option value="vip">会员中心小程序</option>
                    <option value="coupon">优惠券小程序</option>
                  </select>
                </div>

                <div>
                  <div className="mb-1.5 flex items-center justify-between">
                    <label className="block text-xs font-medium text-foreground">推送内容</label>
                    <button
                      type="button"
                      disabled={!miniForm.name || miniGenerating}
                      onClick={async () => {
                        setMiniGenerating(true)
                        try {
                          const content = await generateAIContent(miniForm.name, [])
                          setMiniForm((prev) => ({ ...prev, content }))
                        } finally {
                          setMiniGenerating(false)
                        }
                      }}
                      className="flex items-center gap-1 rounded px-1.5 py-1 text-[10px] text-muted-foreground hover:text-primary disabled:cursor-not-allowed disabled:opacity-40"
                    >
                      <Sparkles className={`h-3 w-3 ${miniGenerating ? 'animate-spin' : ''}`} />
                      {miniGenerating ? '生成中...' : 'AI生成'}
                    </button>
                  </div>
                  <textarea
                    value={miniForm.content}
                    onChange={(e) => setMiniForm({ ...miniForm, content: e.target.value })}
                    placeholder="输入推送内容..."
                    rows={4}
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary resize-none"
                  />
                </div>

                {/* 发送时间 */}
                <div className="flex items-center gap-3">
                  {['立即发送', '定时发送'].map((opt) => (
                    <label key={opt} className="flex items-center gap-1.5 text-xs text-foreground">
                      <input
                        type="radio"
                        name={`sendTime-mini`}
                        checked={miniForm.sendTime === (opt === '立即发送' ? 'immediate' : 'scheduled')}
                        onChange={() => setMiniForm({ ...miniForm, sendTime: opt === '立即发送' ? 'immediate' : 'scheduled' })}
                        className="text-primary focus:ring-primary"
                      />
                      {opt}
                    </label>
                  ))}
                  {miniForm.sendTime === 'scheduled' && (
                    <div className="flex items-center gap-1">
                      <input
                        type="date"
                        value={miniForm.scheduledTime ? miniForm.scheduledTime.slice(0, 10) : ''}
                        onChange={(e) => {
                          const d = new Date(miniForm.scheduledTime || Date.now())
                          const [year, month, day] = e.target.value.split('-')
                          d.setFullYear(Number(year), Number(month) - 1, Number(day))
                          setMiniForm({ ...miniForm, scheduledTime: d.toISOString().slice(0, 16) })
                        }}
                        min={new Date().toISOString().slice(0, 10)}
                        className="w-36 rounded-md border border-border/70 bg-muted/30 px-2 py-1.5 text-xs text-foreground focus:border-primary focus:outline-none"
                      />
                      <input
                        type="time"
                        value={miniForm.scheduledTime ? miniForm.scheduledTime.slice(11, 16) : ''}
                        onChange={(e) => {
                          const d = new Date(miniForm.scheduledTime || Date.now())
                          const [h, m] = e.target.value.split(':')
                          d.setHours(Number(h), Number(m))
                          setMiniForm({ ...miniForm, scheduledTime: d.toISOString().slice(0, 16) })
                        }}
                        className="w-24 rounded-md border border-border/70 bg-muted/30 px-2 py-1.5 text-xs text-foreground focus:border-primary focus:outline-none"
                      />
                      {miniForm.scheduledTime && !isScheduledTimeValid(miniForm.scheduledTime) && (
                        <span className="text-xs text-destructive whitespace-nowrap">时间不能早于现在</span>
                      )}
                    </div>
                  )}
                </div>

                <button
                  type="button"
                  onClick={handleCreateMiniTask}
                  disabled={!miniForm.name || (miniForm.sendTime === 'scheduled' && !isScheduledTimeValid(miniForm.scheduledTime))}
                  className="w-full rounded-md bg-primary py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  创建推送任务
                </button>
              </div>
            </div>

            {/* 下方：小程序列表 */}
            <div className="rounded-xl border border-border/80 bg-white p-4">
              <div className="mb-3 flex items-center justify-between">
                <p className="text-sm font-semibold text-foreground">推送列表</p>
              </div>
              <div className="overflow-hidden rounded-xl border border-border/80">
                <table className="w-full text-left text-sm">
                  <thead className="bg-muted/70 text-xs uppercase tracking-[0.12em] text-muted-foreground">
                    <tr>
                      <th className="w-[22%] px-4 py-3 font-medium">任务名称</th>
                      <th className="w-[8%] px-4 py-3 font-medium">发送人</th>
                      <th className="w-[12%] px-4 py-3 font-medium">用户标签</th>
                      <th className="w-[10%] px-4 py-3 font-medium">发送范围</th>
                      <th className="w-[20%] px-4 py-3 font-medium">推送内容</th>
                      <th className="w-[14%] px-4 py-3 font-medium">发送时间</th>
                      <th className="w-[7%] px-4 py-3 font-medium">状态</th>
                      <th className="w-[7%] px-4 py-3 font-medium">操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    {miniTasks.map((task) => (
                      <tr key={task.id} className="border-t border-border/70 hover:bg-muted/40">
                        <td className="px-4 py-3.5 font-medium text-foreground">{task.name}</td>
                        <td className="px-4 py-3.5 text-muted-foreground">{BOUND_ACCOUNTS[0].name}</td>
                        <td className="px-4 py-3.5">
                          {renderTagBadges(task.tags)}
                        </td>
                        <td className="px-4 py-3.5 text-xs text-muted-foreground">{task.scope > 0 ? `约${task.scope}万` : '-'}</td>
                        <td className="px-4 py-3.5 text-muted-foreground truncate max-w-0" title={task.content}>{task.content}</td>
                        <td className="px-4 py-3.5 text-muted-foreground">{formatRelativeTime(task.sendTime)}</td>
                        <td className="px-4 py-3.5">{getStatusBadge(task.status)}</td>
                        <td className="px-4 py-3.5">
                          <button
                            type="button"
                            onClick={() => handleViewDetail(task)}
                            className="flex items-center gap-1 whitespace-nowrap text-xs text-primary hover:text-primary/80"
                          >
                            <Eye className="h-3.5 w-3.5" />
                            明细
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </div>
      )
    }

    if (activeTab === 'sms') {
      return (
        <div className="space-y-4">
          <div className="flex flex-col gap-4">
            <div className="rounded-xl border border-border/80 bg-white">
              <div className="flex items-center justify-between border-b border-border/70 px-4 py-3">
                <div className="flex items-center gap-2">
                  <MessageSquare className="h-4 w-4 text-primary" />
                  <span className="text-sm font-semibold text-foreground">新建短信推送</span>
                </div>
              </div>

              <div className="p-4 space-y-3">
                <div>
                  <label className="mb-1.5 block text-xs font-medium text-foreground">任务名称</label>
                  <input
                    type="text"
                    value={smsForm.name}
                    onChange={(e) => setSmsForm({ ...smsForm, name: e.target.value })}
                    placeholder="输入任务名称"
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                  />
                </div>

                <TagSelectorPopover
                  selectedTags={smsForm.tags}
                  onToggle={(tagId) =>
                    setSmsForm((prev) => ({
                      ...prev,
                      tags: prev.tags.includes(tagId)
                        ? prev.tags.filter((t) => t !== tagId)
                        : [...prev.tags, tagId],
                    }))
                  }
                  onClear={() => setSmsForm((prev) => ({ ...prev, tags: [] }))}
                  label="发送范围"
                />
                {smsForm.tags.length > 0 && (
                  <p className="text-xs text-muted-foreground">
                    预计触达：<span className="font-medium text-foreground">{calcReach(smsForm.tags)}</span> 人
                  </p>
                )}

                <div>
                  <div className="mb-1.5 flex items-center justify-between">
                    <label className="block text-xs font-medium text-foreground">短信内容</label>
                    <button
                      type="button"
                      disabled={smsForm.tags.length === 0 || smsGenerating}
                      onClick={async () => {
                        setSmsGenerating(true)
                        try {
                          const content = await generateAIContent(smsForm.name, smsForm.tags)
                          setSmsForm((prev) => ({ ...prev, content }))
                        } finally {
                          setSmsGenerating(false)
                        }
                      }}
                      className="flex items-center gap-1 rounded px-1.5 py-1 text-[10px] text-muted-foreground hover:text-primary disabled:cursor-not-allowed disabled:opacity-40"
                    >
                      <Sparkles className={`h-3 w-3 ${smsGenerating ? 'animate-spin' : ''}`} />
                      {smsGenerating ? '生成中...' : 'AI生成'}
                    </button>
                  </div>
                  <textarea
                    value={smsForm.content}
                    onChange={(e) => setSmsForm({ ...smsForm, content: e.target.value })}
                    placeholder="输入短信内容..."
                    rows={4}
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary resize-none"
                  />
                </div>

                {/* 发送时间 */}
                <div className="flex items-center gap-3">
                  {['立即发送', '定时发送'].map((opt) => (
                    <label key={opt} className="flex items-center gap-1.5 text-xs text-foreground">
                      <input
                        type="radio"
                        name={`sendTime-sms`}
                        checked={smsForm.sendTime === (opt === '立即发送' ? 'immediate' : 'scheduled')}
                        onChange={() => setSmsForm({ ...smsForm, sendTime: opt === '立即发送' ? 'immediate' : 'scheduled' })}
                        className="text-primary focus:ring-primary"
                      />
                      {opt}
                    </label>
                  ))}
                  {smsForm.sendTime === 'scheduled' && (
                    <div className="flex items-center gap-1">
                      <input
                        type="date"
                        value={smsForm.scheduledTime ? smsForm.scheduledTime.slice(0, 10) : ''}
                        onChange={(e) => {
                          const d = new Date(smsForm.scheduledTime || Date.now())
                          const [year, month, day] = e.target.value.split('-')
                          d.setFullYear(Number(year), Number(month) - 1, Number(day))
                          setSmsForm({ ...smsForm, scheduledTime: d.toISOString().slice(0, 16) })
                        }}
                        min={new Date().toISOString().slice(0, 10)}
                        className="w-36 rounded-md border border-border/70 bg-muted/30 px-2 py-1.5 text-xs text-foreground focus:border-primary focus:outline-none"
                      />
                      <input
                        type="time"
                        value={smsForm.scheduledTime ? smsForm.scheduledTime.slice(11, 16) : ''}
                        onChange={(e) => {
                          const d = new Date(smsForm.scheduledTime || Date.now())
                          const [h, m] = e.target.value.split(':')
                          d.setHours(Number(h), Number(m))
                          setSmsForm({ ...smsForm, scheduledTime: d.toISOString().slice(0, 16) })
                        }}
                        className="w-24 rounded-md border border-border/70 bg-muted/30 px-2 py-1.5 text-xs text-foreground focus:border-primary focus:outline-none"
                      />
                      {smsForm.scheduledTime && !isScheduledTimeValid(smsForm.scheduledTime) && (
                        <span className="text-xs text-destructive whitespace-nowrap">时间不能早于现在</span>
                      )}
                    </div>
                  )}
                </div>

                <button
                  type="button"
                  onClick={handleCreateSmsTask}
                  disabled={!smsForm.name || !smsForm.content || (smsForm.sendTime === 'scheduled' && !isScheduledTimeValid(smsForm.scheduledTime))}
                  className="w-full rounded-md bg-primary py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  创建短信任务
                </button>
              </div>
            </div>

            <div className="rounded-xl border border-border/80 bg-white p-4">
              <div className="mb-3 flex items-center justify-between">
                <p className="text-sm font-semibold text-foreground">短信列表</p>
              </div>
              <div className="overflow-hidden rounded-xl border border-border/80">
                <table className="w-full text-left text-sm">
                  <thead className="bg-muted/70 text-xs uppercase tracking-[0.12em] text-muted-foreground">
                    <tr>
                      <th className="w-[22%] px-4 py-3 font-medium">任务名称</th>
                      <th className="w-[8%] px-4 py-3 font-medium">发送人</th>
                      <th className="w-[12%] px-4 py-3 font-medium">用户标签</th>
                      <th className="w-[10%] px-4 py-3 font-medium">发送范围</th>
                      <th className="w-[20%] px-4 py-3 font-medium">短信内容</th>
                      <th className="w-[14%] px-4 py-3 font-medium">发送时间</th>
                      <th className="w-[7%] px-4 py-3 font-medium">状态</th>
                      <th className="w-[7%] px-4 py-3 font-medium">操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    {smsTasks.map((task) => (
                      <tr key={task.id} className="border-t border-border/70 hover:bg-muted/40">
                        <td className="px-4 py-3.5 font-medium text-foreground">{task.name}</td>
                        <td className="px-4 py-3.5 text-muted-foreground">{BOUND_ACCOUNTS[0].name}</td>
                        <td className="px-4 py-3.5">
                          {renderTagBadges(task.tags)}
                        </td>
                        <td className="px-4 py-3.5 text-xs text-muted-foreground">{task.scope > 0 ? `约${task.scope}万` : '-'}</td>
                        <td className="px-4 py-3.5 text-muted-foreground truncate max-w-0" title={task.content}>{task.content}</td>
                        <td className="px-4 py-3.5 text-muted-foreground">{formatRelativeTime(task.sendTime)}</td>
                        <td className="px-4 py-3.5">{getStatusBadge(task.status)}</td>
                        <td className="px-4 py-3.5">
                          <button
                            type="button"
                            onClick={() => handleViewDetail(task)}
                            className="flex items-center gap-1 whitespace-nowrap text-xs text-primary hover:text-primary/80"
                          >
                            <Eye className="h-3.5 w-3.5" />
                            明细
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </div>
      )
    }

    return null
  }

  return (
    <div className="space-y-4">
      <Tabs items={TABS} activeKey={activeTab} onChange={(key) => setActiveTab(key as ChannelKey)} />

      {renderChannelContent()}

      {/* 群发明细弹窗 */}
      <Dialog
        open={detailTask !== null}
        onClose={() => setDetailTask(null)}
        title="群发详情"
        footer={
          detailTask ? (
            detailTask.status === 'running' ? (
              <>
                <button
                  type="button"
                  onClick={() => setDetailTask(null)}
                  className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50"
                >
                  关闭
                </button>
                <button
                  type="button"
                  onClick={() => handleCancelTask(detailTask.id)}
                  className="rounded-md bg-destructive px-4 py-2 text-sm font-medium text-destructive-foreground hover:bg-destructive/90"
                >
                  取消发送
                </button>
              </>
            ) : detailTask.status === 'completed' ? (
              <>
                <button
                  type="button"
                  onClick={() => setDetailTask(null)}
                  className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50"
                >
                  关闭
                </button>
                <button
                  type="button"
                  onClick={() => handleCopyTask(detailTask)}
                  className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90"
                >
                  复制到新建
                </button>
              </>
            ) : (
              <button
                type="button"
                onClick={() => setDetailTask(null)}
                className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50"
              >
                关闭
              </button>
            )
          ) : null
        }
      >
        {detailTask && (
          <div className="space-y-3">
            <DetailItem label="任务名称" value={detailTask.name} />
            <DetailItem label="发送人" value={BOUND_ACCOUNTS[0].name} />
            <div className="py-1.5 border-b border-border/50">
              <span className="text-xs text-muted-foreground">发送范围</span>
              <div className="mt-1">{renderTagBadges(detailTask.tags)}</div>
              {detailTask.scope > 0 && (
                <p className="mt-1 text-xs text-muted-foreground">
                  预计触达：<span className="font-medium text-foreground">{detailTask.scope * 10000}</span> 人
                </p>
              )}
            </div>
            <DetailItem label="发送时间" value={formatRelativeTime(detailTask.sendTime)} />
            <DetailItem label="状态" value={
                detailTask.status === 'running' ? '执行中' :
                detailTask.status === 'completed' ? '已完成' :
                detailTask.status === 'cancelled' ? '已取消' : detailTask.status
              } />
            <div className="py-1.5 border-b border-border/50">
              <span className="text-xs text-muted-foreground">发送内容</span>
              <p className="mt-1 text-sm text-foreground leading-relaxed">{detailTask.content || '-'}</p>
            </div>
          </div>
        )}
      </Dialog>
    </div>
  )
}

function DetailItem({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex items-center justify-between py-1.5 border-b border-border/50 last:border-0">
      <span className="text-xs text-muted-foreground">{label}</span>
      <span className="text-sm font-medium text-foreground">{value}</span>
    </div>
  )
}

function TagSelectorPopover({
  selectedTags,
  onToggle,
  onClear,
  label = '发送范围',
}: {
  selectedTags: string[]
  onToggle: (tagId: string) => void
  onClear: () => void
  label?: string
}) {
  const [open, setOpen] = useState(false)
  const ref = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    const handlePointerDown = (event: MouseEvent) => {
      if (ref.current && !ref.current.contains(event.target as Node)) {
        setOpen(false)
      }
    }
    document.addEventListener('mousedown', handlePointerDown)
    return () => document.removeEventListener('mousedown', handlePointerDown)
  }, [])

  // Build display string: (A || B) && (C)
  const displayStr = TAG_GROUPS
    .map((group) => {
      const groupTagIds = group.tags.map((t) => t.id)
      const selectedInGroup = selectedTags.filter((id) => groupTagIds.includes(id))
      if (selectedInGroup.length === 0) return null
      if (selectedInGroup.length === 1) {
        return selectedInGroup.map((id) => group.tags.find((t) => t.id === id)?.label).join('')
      }
      return `(${selectedInGroup.map((id) => group.tags.find((t) => t.id === id)?.label).join(' || ')})`
    })
    .filter(Boolean)
    .join(' && ')

  return (
    <div ref={ref} className="relative">
      <label className="mb-1.5 block text-xs font-medium text-foreground">{label}</label>
      <button
        type="button"
        onClick={() => setOpen((o) => !o)}
        className="flex w-full items-center justify-between rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm hover:border-primary/50"
      >
        <div className="flex flex-wrap gap-1">
          {selectedTags.length > 0 ? (
            <>
              <span className="text-xs text-muted-foreground">已添加标签：</span>
              <span className="text-xs font-medium text-primary">{displayStr}</span>
            </>
          ) : (
            <span className="text-xs text-muted-foreground">点击选择标签</span>
          )}
        </div>
        <ChevronDown className={`h-4 w-4 text-muted-foreground transition ${open ? 'rotate-180' : ''}`} />
      </button>

      {open && (
        <div className="absolute left-0 top-full z-20 mt-1 w-[340px] rounded-xl border border-border/80 bg-white p-3 shadow-lg">
          <div className="mb-2 flex items-center justify-between">
            <span className="text-xs font-semibold text-foreground">选择标签</span>
            {selectedTags.length > 0 && (
              <button
                type="button"
                onClick={onClear}
                className="text-xs text-muted-foreground hover:text-foreground"
              >
                清除
              </button>
            )}
          </div>
          <div className="space-y-2 max-h-64 overflow-y-auto">
            {TAG_GROUPS.map((group) => (
              <div key={group.name}>
                <div className="mb-1 flex items-center gap-1.5">
                  <span className="h-1.5 w-1.5 rounded-full" style={{ backgroundColor: group.color }} />
                  <span className="text-[10px] font-medium text-foreground">{group.name}</span>
                </div>
                <div className="flex flex-wrap gap-1.5 pl-3">
                  {group.tags.map((tag) => {
                    const isSelected = selectedTags.includes(tag.id)
                    return (
                      <button
                        key={tag.id}
                        type="button"
                        onClick={() => onToggle(tag.id)}
                        className={`flex items-center gap-1 rounded-full px-2 py-0.5 text-xs transition ${
                          isSelected
                            ? 'bg-primary text-primary-foreground'
                            : 'bg-muted/70 text-foreground hover:bg-muted'
                        }`}
                      >
                        {isSelected && <Check className="h-2.5 w-2.5" />}
                        {tag.label}
                      </button>
                    )
                  })}
                </div>
              </div>
            ))}
          </div>
          <div className="mt-3 flex justify-end">
            <button
              type="button"
              onClick={() => setOpen(false)}
              className="rounded-md bg-primary px-3 py-1.5 text-xs font-medium text-primary-foreground hover:bg-primary/90"
            >
              确定
            </button>
          </div>
        </div>
      )}
    </div>
  )
}

function StatCard({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-border/80 bg-white p-4">
      <p className="text-[10px] uppercase tracking-wide text-muted-foreground">{label}</p>
      <p className="mt-1 text-xl font-semibold text-foreground">{value}</p>
    </div>
  )
}

export default UserOutreachView
