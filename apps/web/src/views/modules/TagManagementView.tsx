import { useState } from 'react'
import { Plus, Search, X } from 'lucide-react'
import Tabs, { type TabItem } from '@/components/widgets/Tabs'
import UserTable, { type UserTableColumn, type UserRow } from '@/components/widgets/UserTable'

type TabKey = 'overview' | 'auto' | 'manual'

const TABS: TabItem[] = [
  { key: 'overview', label: '总览' },
  { key: 'auto', label: '自动打标' },
  { key: 'manual', label: '手动打标' },
]

const ALL_TAGS = [
  { id: 'rfm-high', label: '高价值', hits: 2340 },
  { id: 'rfm-mid', label: '中价值', hits: 4520 },
  { id: 'rfm-low', label: '低价值', hits: 8230 },
  { id: 'new-user', label: '新用户', hits: 3120 },
  { id: 'old-user', label: '老用户', hits: 5680 },
  { id: 'high-active', label: '高活跃', hits: 3420 },
  { id: 'normal-active', label: '普通活跃', hits: 4120 },
  { id: 'low-active', label: '低活跃', hits: 2860 },
  { id: 'silent', label: '沉默用户', hits: 605 },
  { id: 'positive', label: '积极用户', hits: 1890 },
  { id: 'high-potential', label: '高潜力', hits: 1230 },
  { id: 'skin-dry', label: '干性肌肤', hits: 3420 },
  { id: 'skin-oily', label: '油性肌肤', hits: 2890 },
  { id: 'skin-sensitive', label: '敏感肌', hits: 1560 },
  { id: 'consumption-high', label: '高消费', hits: 1820 },
  { id: 'consumption-mid', label: '中等消费', hits: 6540 },
  { id: 'consumption-low', label: '低消费', hits: 4320 },
  { id: 'repurchase', label: '复购用户', hits: 3890 },
  { id: 'no-repurchase', label: '未复购', hits: 2340 },
]

const TAG_GROUPS = [
  {
    name: 'RFM分层',
    color: '#6366f1',
    tags: [
      { id: 'rfm-high', label: '高价值', matchName: '高价值', hits: 2340 },
      { id: 'rfm-mid', label: '中价值', matchName: '中价值', hits: 4520 },
      { id: 'rfm-low', label: '低价值', matchName: '低价值', hits: 8230 },
    ],
  },
  {
    name: '用户阶段',
    color: '#22c55e',
    tags: [
      { id: 'new-user', label: '新用户', matchName: '新客', hits: 3120 },
      { id: 'old-user', label: '老用户', matchName: '老用户', hits: 5680 },
      { id: 'high-potential', label: '高潜力', matchName: '高潜力', hits: 1230 },
    ],
  },
  {
    name: '活跃度',
    color: '#f59e0b',
    tags: [
      { id: 'high-active', label: '高活跃', matchName: '高活跃', hits: 3420 },
      { id: 'normal-active', label: '普通活跃', matchName: '普通活跃', hits: 4120 },
      { id: 'low-active', label: '低活跃', matchName: '低活跃', hits: 2860 },
      { id: 'silent', label: '沉默用户', matchName: '沉默用户', hits: 605 },
    ],
  },
  {
    name: '消费能力',
    color: '#ef4444',
    tags: [
      { id: 'consumption-high', label: '高消费', matchName: '高消费', hits: 1820 },
      { id: 'consumption-mid', label: '中等消费', matchName: '中等消费', hits: 6540 },
      { id: 'consumption-low', label: '低消费', matchName: '低消费', hits: 4320 },
      { id: 'repurchase', label: '复购用户', matchName: '复购用户', hits: 3890 },
      { id: 'no-repurchase', label: '未复购', matchName: '未复购', hits: 2340 },
    ],
  },
  {
    name: '肌肤属性',
    color: '#ec4899',
    tags: [
      { id: 'skin-dry', label: '干性肌肤', matchName: '干性肌肤', hits: 3420 },
      { id: 'skin-oily', label: '油性肌肤', matchName: '油性肌肤', hits: 2890 },
      { id: 'skin-sensitive', label: '敏感肌', matchName: '敏感肌', hits: 1560 },
    ],
  },
  {
    name: '用户态度',
    color: '#8b5cf6',
    tags: [
      { id: 'positive', label: '积极用户', matchName: '积极用户', hits: 1890 },
    ],
  },
]

const MOCK_USERS: UserRow[] = [
  // RFM高价值 + 高活跃
  { id: '1', name: '李婷', phone: '138****2345', gender: '女', age: 28, city: '上海', source: '公众号', level: '钻石会员', activity: '高活跃', lastActive: '2小时前', tags: ['高价值', '美妆'], spent: '¥12,680' },
  // 中价值 + 普通活跃
  { id: '2', name: '王芳', phone: '139****8762', gender: '女', age: 32, city: '北京', source: '小程序', level: '金卡会员', activity: '普通活跃', lastActive: '1天前', tags: ['中价值', '护肤达人'], spent: '¥8,450' },
  // 低价值 + 高活跃
  { id: '3', name: '张丽', phone: '136****1234', gender: '女', age: 26, city: '广州', source: '视频号', level: '银卡会员', activity: '高活跃', lastActive: '3小时前', tags: ['低价值', '新品体验官'], spent: '¥5,320' },
  // 高价值 + 新客
  { id: '4', name: '刘洋', phone: '137****5678', gender: '男', age: 35, city: '深圳', source: '线下门店', level: '普通会员', activity: '低活跃', lastActive: '5天前', tags: ['高价值', '新客'], spent: '¥1,280' },
  // 高价值 + 老用户 + 高活跃
  { id: '5', name: '陈静', phone: '135****9012', gender: '女', age: 29, city: '杭州', source: '小程序', level: '金卡会员', activity: '高活跃', lastActive: '1小时前', tags: ['高价值', '老用户', '护肤达人'], spent: '¥15,680' },
  // 中价值 + 高潜力 + 高消费
  { id: '6', name: '赵敏', phone: '186****7788', gender: '女', age: 31, city: '北京', source: '公众号', level: '金卡会员', activity: '高活跃', lastActive: '1小时前', tags: ['中价值', '高潜力', '高消费'], spent: '¥18,200' },
  // 低价值 + 沉默用户
  { id: '7', name: '孙磊', phone: '188****9012', gender: '男', age: 42, city: '上海', source: '视频号', level: '普通会员', activity: '沉默', lastActive: '30天前', tags: ['低价值', '沉默用户'], spent: '¥980' },
  // 高价值 + 老用户 + 普通活跃 + 高消费
  { id: '8', name: '周婷', phone: '139****3456', gender: '女', age: 36, city: '广州', source: '小程序', level: '钻石会员', activity: '普通活跃', lastActive: '3天前', tags: ['高价值', '老用户', '高消费'], spent: '¥28,500' },
  // 中价值 + 新客 + 干性肌肤
  { id: '9', name: '吴倩', phone: '137****6789', gender: '女', age: 24, city: '深圳', source: '线下门店', level: '银卡会员', activity: '高活跃', lastActive: '6小时前', tags: ['中价值', '新客', '干性肌肤'], spent: '¥3,200' },
  // 低价值 + 油性肌肤
  { id: '10', name: '郑伟', phone: '135****2345', gender: '男', age: 27, city: '杭州', source: '公众号', level: '普通会员', activity: '低活跃', lastActive: '15天前', tags: ['低价值', '油性肌肤'], spent: '¥1,890' },
  // 高价值 + 敏感肌 + 复购用户
  { id: '11', name: '杨洋', phone: '136****8765', gender: '女', age: 30, city: '成都', source: '小程序', level: '金卡会员', activity: '高活跃', lastActive: '1天前', tags: ['高价值', '敏感肌', '复购用户'], spent: '¥22,300' },
  // 中价值 + 低消费 + 积极用户
  { id: '12', name: '黄丽', phone: '138****4567', gender: '女', age: 33, city: '武汉', source: '视频号', level: '银卡会员', activity: '普通活跃', lastActive: '2天前', tags: ['中价值', '低消费', '积极用户'], spent: '¥4,500' },
  // 高潜力 + 高消费 + 复购用户
  { id: '13', name: '林志', phone: '187****1234', gender: '男', age: 38, city: '北京', source: '公众号', level: '钻石会员', activity: '高活跃', lastActive: '4小时前', tags: ['高潜力', '高消费', '复购用户'], spent: '¥35,600' },
  // 老用户 + 沉默用户
  { id: '14', name: '张明', phone: '139****7890', gender: '男', age: 45, city: '上海', source: '线下门店', level: '金卡会员', activity: '沉默', lastActive: '45天前', tags: ['老用户', '沉默用户'], spent: '¥6,700' },
  // 新客 + 低消费 + 积极用户
  { id: '15', name: '李娜', phone: '186****3456', gender: '女', age: 23, city: '深圳', source: '小程序', level: '普通会员', activity: '高活跃', lastActive: '2小时前', tags: ['新客', '低消费', '积极用户'], spent: '¥890' },
  // 高价值 + 高潜力 + 高消费
  { id: '16', name: '王磊', phone: '188****5678', gender: '男', age: 32, city: '广州', source: '公众号', level: '钻石会员', activity: '高活跃', lastActive: '5小时前', tags: ['高价值', '高潜力', '高消费'], spent: '¥45,800' },
  // 中价值 + 普通活跃 + 中等消费
  { id: '17', name: '陈颖', phone: '137****9012', gender: '女', age: 28, city: '杭州', source: '视频号', level: '银卡会员', activity: '普通活跃', lastActive: '4天前', tags: ['中价值', '普通活跃', '中等消费'], spent: '¥7,200' },
  // 低价值 + 复购用户 + 干性肌肤
  { id: '18', name: '刘芳', phone: '135****6789', gender: '女', age: 40, city: '成都', source: '小程序', level: '普通会员', activity: '低活跃', lastActive: '10天前', tags: ['低价值', '复购用户', '干性肌肤'], spent: '¥2,100' },
  // 高价值 + 油性肌肤 + 复购用户
  { id: '19', name: '何静', phone: '136****4567', gender: '女', age: 26, city: '武汉', source: '公众号', level: '金卡会员', activity: '高活跃', lastActive: '3小时前', tags: ['高价值', '油性肌肤', '复购用户'], spent: '¥19,500' },
  // 中价值 + 敏感肌 + 未复购
  { id: '20', name: '徐鹏', phone: '138****7890', gender: '男', age: 34, city: '北京', source: '线下门店', level: '银卡会员', activity: '普通活跃', lastActive: '7天前', tags: ['中价值', '敏感肌', '未复购'], spent: '¥5,400' },
]

const USER_COLUMNS: UserTableColumn[] = [
  { key: 'name', header: '用户', width: '140px' },
  { key: 'phone', header: '手机号', width: '120px' },
  { key: 'gender', header: '性别', width: '50px' },
  { key: 'age', header: '年龄', width: '50px' },
  { key: 'city', header: '城市', width: '80px' },
  { key: 'source', header: '来源', width: '80px' },
  { key: 'level', header: '等级', width: '80px' },
  { key: 'activity', header: '活跃', width: '70px' },
  { key: 'spent', header: '消费', width: '80px' },
]

const PRODUCTS = ['玻尿酸保湿精华液', '焕亮维C美白套装', '紧致抗皱眼霜', '温和氨基酸洁面乳', '深层补水面膜', '控油洁面乳']
const ACTIVITIES = ['春季护肤季', '会员日专享', '新品体验官招募', '母亲节特惠', '618大促', '秋季焕新']

function TagManagementView() {
  const [activeTab, setActiveTab] = useState<TabKey>('overview')
  const [selectedTags, setSelectedTags] = useState<string[]>([])
  const [autoTags, setAutoTags] = useState({
    rfm: true,
    conversation: true,
    basic: false,
  })
  const [manualFilters, setManualFilters] = useState({
    gender: '',
    ageMin: '',
    ageMax: '',
    city: '',
    source: '',
    level: '',
    activity: '',
    spentMin: '',
    spentMax: '',
    registerTime: '',
    products: [] as string[],
    activities: [] as string[],
  })
  const [previewResult, setPreviewResult] = useState<UserRow[] | null>(null)
  const [newTagName, setNewTagName] = useState('')

  // Filter logic: OR within group, AND across groups
  const filteredUsers = selectedTags.length > 0
    ? MOCK_USERS.filter((user) => {
        // For each group, check if user matches ANY tag in that group (OR)
        // Then ALL groups must have a match (AND)
        return TAG_GROUPS.every((group) => {
          const groupTagIds = group.tags.map((t) => t.id)
          const selectedInGroup = selectedTags.filter((id) => groupTagIds.includes(id))
          if (selectedInGroup.length === 0) return true // No selection in this group, pass
          // User must have at least one of the selected tags in this group (match by matchName)
          return selectedInGroup.some((tagId) => {
            const tag = group.tags.find((t) => t.id === tagId)
            return tag ? user.tags.includes(tag.matchName) : false
          })
        })
      })
    : []

  // Build display string for selected tags: OR within group, AND between groups
  const selectedTagsDisplay = TAG_GROUPS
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

  const handlePreview = () => {
    setPreviewResult(MOCK_USERS.slice(0, 3))
  }

  const handleAddTag = () => {
    if (newTagName.trim()) {
      alert(`标签 "${newTagName}" 已添加`)
      setNewTagName('')
      setPreviewResult(null)
    }
  }

  const toggleProduct = (product: string) => {
    setManualFilters(prev => ({
      ...prev,
      products: prev.products.includes(product)
        ? prev.products.filter(p => p !== product)
        : [...prev.products, product]
    }))
  }

  const toggleActivity = (activity: string) => {
    setManualFilters(prev => ({
      ...prev,
      activities: prev.activities.includes(activity)
        ? prev.activities.filter(a => a !== activity)
        : [...prev.activities, activity]
    }))
  }

  const COLORS = ['#6366f1', '#22c55e', '#f59e0b', '#ef4444', '#ec4899', '#8b5cf6', '#14b8a6', '#f97316']

  const PieChartMini = ({ group }: { group: typeof TAG_GROUPS[0] }) => {
    const total = group.tags.reduce((sum, t) => sum + t.hits, 0)
    if (total === 0) return null
    let currentAngle = 0
    return (
      <svg viewBox="0 0 100 100" className="h-6 w-6 shrink-0">
        {group.tags.map((tag, idx) => {
          const percentage = (tag.hits / total) * 100
          const angle = (percentage / 100) * 360
          const startAngle = currentAngle
          currentAngle += angle
          const color = COLORS[idx % COLORS.length]
          if (angle >= 360) {
            return <circle key={tag.id} cx="50" cy="50" r="40" fill={color} />
          }
          const largeArc = angle > 180 ? 1 : 0
          const x1 = 50 + 40 * Math.cos((startAngle * Math.PI) / 180)
          const y1 = 50 + 40 * Math.sin((startAngle * Math.PI) / 180)
          const x2 = 50 + 40 * Math.cos(((startAngle + angle) * Math.PI) / 180)
          const y2 = 50 + 40 * Math.sin(((startAngle + angle) * Math.PI) / 180)
          return (
            <path
              key={tag.id}
              d={`M 50 50 L ${x1} ${y1} A 40 40 0 ${largeArc} 1 ${x2} ${y2} Z`}
              fill={color}
            />
          )
        })}
      </svg>
    )
  }

  const PieChartFull = ({ group }: { group: typeof TAG_GROUPS[0] }) => {
    const total = group.tags.reduce((sum, t) => sum + t.hits, 0)
    if (total === 0) return null
    let currentAngle = 0
    return (
      <div className="flex items-center gap-3">
        <svg viewBox="0 0 100 100" className="h-16 w-16 shrink-0">
          {group.tags.map((tag, idx) => {
            const percentage = (tag.hits / total) * 100
            const angle = (percentage / 100) * 360
            const startAngle = currentAngle
            currentAngle += angle
            const color = COLORS[idx % COLORS.length]
            if (angle >= 360) {
              return <circle key={tag.id} cx="50" cy="50" r="40" fill={color} stroke="white" strokeWidth="2" />
            }
            const largeArc = angle > 180 ? 1 : 0
            const x1 = 50 + 40 * Math.cos((startAngle * Math.PI) / 180)
            const y1 = 50 + 40 * Math.sin((startAngle * Math.PI) / 180)
            const x2 = 50 + 40 * Math.cos(((startAngle + angle) * Math.PI) / 180)
            const y2 = 50 + 40 * Math.sin(((startAngle + angle) * Math.PI) / 180)
            return (
              <path
                key={tag.id}
                d={`M 50 50 L ${x1} ${y1} A 40 40 0 ${largeArc} 1 ${x2} ${y2} Z`}
                fill={color}
                stroke="white"
                strokeWidth="2"
              />
            )
          })}
        </svg>
        <div className="flex-1 space-y-1">
          {group.tags.map((tag, idx) => (
            <div key={tag.id} className="flex items-center gap-1.5">
              <span className="h-1.5 w-1.5 shrink-0 rounded-full" style={{ backgroundColor: COLORS[idx % COLORS.length] }} />
              <span className="flex-1 truncate text-[10px] text-muted-foreground">{tag.label}</span>
              <span className="text-[10px] font-medium text-foreground">{tag.hits.toLocaleString()}</span>
            </div>
          ))}
        </div>
      </div>
    )
  }

  const renderOverview = () => (
    <div className="space-y-3">
      <div className="flex flex-wrap gap-2">
        {TAG_GROUPS.map((group) => (
          <div
            key={group.name}
            className="rounded-lg border border-border/60 bg-white px-2 py-1.5"
          >
            {/* Header row */}
            <div className="mb-1 flex items-center justify-between gap-2">
              <div className="flex items-center gap-1">
                <span className="h-1.5 w-1.5 rounded-full" style={{ backgroundColor: group.color }} />
                <span className="text-[10px] font-medium text-foreground whitespace-nowrap">{group.name}</span>
              </div>
              {/* Hotspot - only the pie chart icon triggers hover tooltip */}
              <div className="relative group">
                <div className="relative cursor-pointer opacity-40 transition-opacity hover:opacity-100">
                  <PieChartMini group={group} />
                </div>
                {/* Hover tooltip */}
                <div className="absolute right-0 top-full z-20 mt-1 hidden group-hover:flex min-w-[180px] rounded-lg border border-border/80 bg-white p-2.5 shadow-lg">
                  <p className="mb-1.5 text-[10px] font-semibold text-foreground">{group.name} 分布</p>
                  <PieChartFull group={group} />
                </div>
              </div>
            </div>

            {/* Tags */}
            <div className="flex flex-wrap gap-1">
              {group.tags.map((tag) => {
                const isSelected = selectedTags.includes(tag.id)
                return (
                  <button
                    key={tag.id}
                    type="button"
                    onClick={() => {
                      setSelectedTags((prev) =>
                        isSelected ? prev.filter((id) => id !== tag.id) : [...prev, tag.id]
                      )
                    }}
                    className={`flex items-center gap-1 rounded-full px-1.5 py-0.5 text-[10px] font-medium transition ${
                      isSelected
                        ? 'bg-primary text-primary-foreground'
                        : 'bg-muted/70 text-foreground hover:bg-muted'
                    }`}
                  >
                    <span>{tag.label}</span>
                    <span className={`${isSelected ? 'text-primary-foreground/70' : 'text-muted-foreground'}`}>
                      {tag.hits.toLocaleString()}
                    </span>
                  </button>
                )
              })}
            </div>
          </div>
        ))}
      </div>

      <div className="rounded-xl border border-border/80 bg-white p-4">
        <div className="mb-3 flex items-center justify-between">
          <p className="text-xs font-medium text-foreground">
            {selectedTags.length > 0 ? (
              <>
                已选择: <span className="text-primary">{selectedTagsDisplay}
                </span>
                <span className="ml-2 text-muted-foreground">— {filteredUsers.length} 人</span>
              </>
            ) : (
              '用户列表'
            )}
          </p>
          <div className="flex items-center gap-3">
            {selectedTags.length > 0 && (
              <button
                type="button"
                onClick={() => setSelectedTags([])}
                className="text-xs text-muted-foreground hover:text-foreground"
              >
                清除筛选
              </button>
            )}
            <span className="text-[11px] text-muted-foreground">更新: 2024-03-15 14:30</span>
          </div>
        </div>
        {selectedTags.length > 0 ? (
          <UserTable columns={USER_COLUMNS} data={filteredUsers} />
        ) : (
          <p className="py-6 text-center text-xs text-muted-foreground">请点击上方标签筛选用户</p>
        )}
      </div>
    </div>
  )

  const renderAutoTag = () => (
    <div className="space-y-4">
      <div className="rounded-xl border border-border/80 bg-white p-4">
        <div className="space-y-3">
          <AutoTagItem
            title="RFM订单自动打标"
            description="根据用户最近购买时间、购买频率、消费金额自动打标"
            checked={autoTags.rfm}
            onChange={(checked) => setAutoTags({ ...autoTags, rfm: checked })}
          />
          <AutoTagItem
            title="对话自动打标"
            description="根据客服对话中的用户情绪、意图、关键词自动打标"
            checked={autoTags.conversation}
            onChange={(checked) => setAutoTags({ ...autoTags, conversation: checked })}
          />
          <AutoTagItem
            title="基本信息自动打标"
            description="根据用户注册时填写的性别、年龄、地域等自动打标"
            checked={autoTags.basic}
            onChange={(checked) => setAutoTags({ ...autoTags, basic: checked })}
          />
        </div>
      </div>
    </div>
  )

  const renderManualTag = () => (
    <div className="space-y-4">
      <div className="rounded-xl border border-border/80 bg-white p-5">
        <div className="mb-5 flex items-center justify-between">
          <div>
            <h3 className="text-sm font-semibold text-foreground">用户筛选条件</h3>
            <p className="mt-0.5 text-xs text-muted-foreground">设置条件组合来圈选目标用户</p>
          </div>
          <button
            onClick={() => {
              setManualFilters({
                gender: '',
                ageMin: '',
                ageMax: '',
                city: '',
                source: '',
                level: '',
                activity: '',
                spentMin: '',
                spentMax: '',
                registerTime: '',
                products: [],
                activities: [],
              })
              setPreviewResult(null)
            }}
            className="text-xs text-muted-foreground hover:text-foreground"
          >
            重置条件
          </button>
        </div>

        <div className="space-y-4">
          <div className="grid grid-cols-2 gap-x-6 gap-y-4">
            <FieldRow
              label="用户标识"
              hint="手机号或会员ID"
            >
              <input
                type="text"
                placeholder="输入手机号或会员ID"
                className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
              />
            </FieldRow>

            <FieldRow
              label="性别"
            >
              <div className="flex gap-2">
                {['全部', '男', '女'].map((opt) => (
                  <button
                    key={opt}
                    type="button"
                    onClick={() => setManualFilters({ ...manualFilters, gender: opt === '全部' ? '' : opt })}
                    className={`flex items-center rounded-md border px-3 py-1.5 text-xs font-medium transition ${
                      (opt === '全部' && manualFilters.gender === '') || manualFilters.gender === opt
                        ? 'border-primary bg-primary/8 text-primary'
                        : 'border-border/70 bg-white text-muted-foreground hover:border-primary/50'
                    }`}
                  >
                    {opt}
                  </button>
                ))}
              </div>
            </FieldRow>

            <FieldRow
              label="年龄范围"
            >
              <div className="flex items-center gap-2">
                <input
                  type="text"
                  value={manualFilters.ageMin}
                  onChange={(e) => setManualFilters({ ...manualFilters, ageMin: e.target.value })}
                  placeholder="最小年龄"
                  className="w-24 rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
                />
                <span className="text-muted-foreground">至</span>
                <input
                  type="text"
                  value={manualFilters.ageMax}
                  onChange={(e) => setManualFilters({ ...manualFilters, ageMax: e.target.value })}
                  placeholder="最大年龄"
                  className="w-24 rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
                />
              </div>
            </FieldRow>

            <FieldRow
              label="所在城市"
            >
              <select
                value={manualFilters.city}
                onChange={(e) => setManualFilters({ ...manualFilters, city: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
              >
                <option value="">全部城市</option>
                {['北京', '上海', '广州', '深圳', '杭州', '成都', '武汉', '西安', '南京'].map((city) => (
                  <option key={city} value={city}>{city}</option>
                ))}
              </select>
            </FieldRow>

            <FieldRow
              label="用户来源"
            >
              <select
                value={manualFilters.source}
                onChange={(e) => setManualFilters({ ...manualFilters, source: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
              >
                <option value="">全部渠道</option>
                {['公众号', '小程序', '视频号', '线下门店', '自然流量'].map((src) => (
                  <option key={src} value={src}>{src}</option>
                ))}
              </select>
            </FieldRow>

            <FieldRow
              label="会员等级"
            >
              <select
                value={manualFilters.level}
                onChange={(e) => setManualFilters({ ...manualFilters, level: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
              >
                <option value="">全部等级</option>
                {['普通会员', '银卡会员', '金卡会员', '钻石会员'].map((lv) => (
                  <option key={lv} value={lv}>{lv}</option>
                ))}
              </select>
            </FieldRow>

            <FieldRow
              label="活跃状态"
            >
              <select
                value={manualFilters.activity}
                onChange={(e) => setManualFilters({ ...manualFilters, activity: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
              >
                <option value="">全部状态</option>
                {['高活跃', '普通活跃', '低活跃', '沉默用户'].map((act) => (
                  <option key={act} value={act}>{act}</option>
                ))}
              </select>
            </FieldRow>

            <FieldRow
              label="注册时间"
            >
              <select
                value={manualFilters.registerTime}
                onChange={(e) => setManualFilters({ ...manualFilters, registerTime: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
              >
                <option value="">全部时间</option>
                {['1周以内', '1个月以内', '2个月以内', '3个月以内', '半年以内', '1年以内', '1年以上'].map((time) => (
                  <option key={time} value={time}>{time}</option>
                ))}
              </select>
            </FieldRow>

            <FieldRow
              label="消费金额"
            >
              <div className="flex items-center gap-2">
                <input
                  type="text"
                  value={manualFilters.spentMin}
                  onChange={(e) => setManualFilters({ ...manualFilters, spentMin: e.target.value })}
                  placeholder="最低消费"
                  className="w-28 rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
                />
                <span className="text-muted-foreground">至</span>
                <input
                  type="text"
                  value={manualFilters.spentMax}
                  onChange={(e) => setManualFilters({ ...manualFilters, spentMax: e.target.value })}
                  placeholder="最高消费"
                  className="w-28 rounded-md border border-border/70 bg-white px-3 py-2 text-sm focus:border-primary focus:outline-none"
                />
                <span className="text-xs text-muted-foreground">元</span>
              </div>
            </FieldRow>
          </div>

          <div className="border-t border-border/70 pt-4">
            <div className="mb-3 flex items-center justify-between">
              <div>
                <p className="text-sm font-medium text-foreground">购买记录</p>
                <p className="mt-0.5 text-xs text-muted-foreground">筛选购买过特定商品或参加特定活动的用户</p>
              </div>
            </div>

            <div className="grid grid-cols-2 gap-6">
              <div className="rounded-lg border border-border/70 bg-muted/20 p-3">
                <p className="mb-2.5 text-xs font-medium text-foreground">购买过商品</p>
                <div className="flex flex-wrap gap-1.5">
                  {PRODUCTS.map((product) => {
                    const isSelected = manualFilters.products.includes(product)
                    return (
                      <button
                        key={product}
                        type="button"
                        onClick={() => toggleProduct(product)}
                        className={`flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-medium transition ${
                          isSelected
                            ? 'bg-primary/12 text-primary border border-primary/30'
                            : 'bg-white text-muted-foreground border border-border/70 hover:border-primary/50'
                        }`}
                      >
                        {product}
                        {isSelected && <X className="h-3 w-3" />}
                      </button>
                    )
                  })}
                </div>
              </div>

              <div className="rounded-lg border border-border/70 bg-muted/20 p-3">
                <p className="mb-2.5 text-xs font-medium text-foreground">参加过活动</p>
                <div className="flex flex-wrap gap-1.5">
                  {ACTIVITIES.map((activity) => {
                    const isSelected = manualFilters.activities.includes(activity)
                    return (
                      <button
                        key={activity}
                        type="button"
                        onClick={() => toggleActivity(activity)}
                        className={`flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-medium transition ${
                          isSelected
                            ? 'bg-primary/12 text-primary border border-primary/30'
                            : 'bg-white text-muted-foreground border border-border/70 hover:border-primary/50'
                        }`}
                      >
                        {activity}
                        {isSelected && <X className="h-3 w-3" />}
                      </button>
                    )
                  })}
                </div>
              </div>
            </div>
          </div>
        </div>

        <div className="mt-5 flex items-center justify-between border-t border-border/70 pt-4">
          <button
            onClick={handlePreview}
            className="flex items-center gap-2 rounded-md border border-primary/30 bg-primary/8 px-4 py-2 text-sm font-medium text-primary hover:bg-primary/15"
          >
            <Search className="h-4 w-4" />
            预览查询
          </button>

          {previewResult !== null && (
            <div className="flex items-center gap-3">
              <span className="text-sm text-muted-foreground">标签名称:</span>
              <input
                type="text"
                value={newTagName}
                onChange={(e) => setNewTagName(e.target.value)}
                placeholder="输入标签名称"
                className="w-40 rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none"
              />
              <button
                onClick={handleAddTag}
                disabled={!newTagName.trim()}
                className="flex items-center gap-1.5 rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90 disabled:opacity-50"
              >
                <Plus className="h-4 w-4" />
                保存为标签
              </button>
            </div>
          )}
        </div>
      </div>

      {previewResult !== null && (
        <div className="rounded-xl border border-border/80 bg-white p-4">
          <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
            <p className="text-sm font-medium text-foreground">
              筛选结果 — 共找到 <span className="font-semibold text-primary">约 1,286</span> 位用户
            </p>
          </div>
          <UserTable columns={USER_COLUMNS} data={previewResult} />
          <p className="mt-2 text-[10px] text-muted-foreground">* 仅展示前 {previewResult.length} 条示例</p>
        </div>
      )}
    </div>
  )

  return (
    <div className="space-y-4">
      <Tabs items={TABS} activeKey={activeTab} onChange={(key) => setActiveTab(key as TabKey)} />
      {activeTab === 'overview' && renderOverview()}
      {activeTab === 'auto' && renderAutoTag()}
      {activeTab === 'manual' && renderManualTag()}
    </div>
  )
}

function AutoTagItem({ title, description, checked, onChange }: { title: string; description: string; checked: boolean; onChange: (checked: boolean) => void }) {
  return (
    <div className={`flex items-start justify-between gap-4 rounded-lg border p-3 transition ${checked ? 'border-primary/30 bg-primary/5' : 'border-border/70 bg-white'}`}>
      <div className="flex-1">
        <p className="text-xs font-semibold text-foreground">{title}</p>
        <p className="mt-0.5 text-[11px] text-muted-foreground">{description}</p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`relative h-6 w-10 shrink-0 rounded-full transition ${checked ? 'bg-primary' : 'bg-muted-foreground/20'}`}
      >
        <span className={`absolute top-0.5 h-4 w-4 rounded-full bg-white shadow-sm transition ${checked ? 'left-5' : 'left-0.5'}`} />
      </button>
    </div>
  )
}

function FilterGroup({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <div className="rounded-lg border border-border/60 bg-muted/20 p-2.5">
      <p className="mb-2 text-[10px] font-medium uppercase tracking-wide text-muted-foreground">{label}</p>
      <div className="flex flex-wrap gap-2">{children}</div>
    </div>
  )
}

function FilterSelect({ value, onChange, options }: { value: string; onChange: (value: string) => void; options: string[] }) {
  return (
    <select
      value={value}
      onChange={(e) => onChange(e.target.value === options[0] ? '' : e.target.value)}
      className="rounded-md border border-border/70 bg-white px-2 py-1 text-xs focus:border-primary focus:outline-none"
    >
      {options.map((opt) => (
        <option key={opt} value={opt}>{opt}</option>
      ))}
    </select>
  )
}

function FilterInput({ value, onChange, placeholder }: { value: string; onChange: (value: string) => void; placeholder: string }) {
  return (
    <input
      type="text"
      value={value}
      onChange={(e) => onChange(e.target.value)}
      placeholder={placeholder}
      className="w-24 rounded-md border border-border/70 bg-white px-2 py-1 text-xs focus:border-primary focus:outline-none"
    />
  )
}

function FieldRow({ label, hint, children }: { label: string; hint?: string; children: React.ReactNode }) {
  return (
    <div className="flex flex-col gap-1.5">
      <div className="flex items-center gap-2">
        <label className="text-sm font-medium text-foreground whitespace-nowrap">{label}</label>
        {hint && <span className="text-xs text-muted-foreground">({hint})</span>}
      </div>
      {children}
    </div>
  )
}

function MultiSelect({ label, options, selected, onToggle }: { label: string; options: string[]; selected: string[]; onToggle: (item: string) => void }) {
  return (
    <div className="space-y-1.5">
      <p className="text-[10px] text-muted-foreground">{label}</p>
      <div className="flex flex-wrap gap-1">
        {options.map((option) => {
          const isSelected = selected.includes(option)
          return (
            <button
              key={option}
              type="button"
              onClick={() => onToggle(option)}
              className={`flex items-center gap-1 rounded-full px-2 py-0.5 text-[10px] font-medium transition ${
                isSelected
                  ? 'bg-primary/12 text-primary border border-primary/30'
                  : 'bg-white text-muted-foreground border border-border/70 hover:border-primary/50'
              }`}
            >
              {option}
              {isSelected && <X className="h-2.5 w-2.5" />}
            </button>
          )
        })}
      </div>
    </div>
  )
}

export default TagManagementView
