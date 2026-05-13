import { useState } from 'react'
import { AlertCircle, Clock, FileSpreadsheet, MessageSquare, Shield, Speech } from 'lucide-react'
import * as XLSX from 'xlsx'
import BindingCard from '@/components/widgets/BindingCard'
import DataTable, { type DataTableColumn, type DataTableRow } from '@/components/widgets/DataTable'
import Dialog from '@/components/widgets/Dialog'
import ReplyStyleSelector, { type ReplyStyle } from '@/components/widgets/ReplyStyleSelector'
import Tabs, { type TabItem } from '@/components/widgets/Tabs'

type TabKey = 'overview' | 'knowledge' | 'products' | 'activities' | 'handover'

const TABS: TabItem[] = [
  { key: 'overview', label: '总览' },
  { key: 'knowledge', label: '知识库' },
  { key: 'products', label: '商品管理' },
  { key: 'activities', label: '活动管理' },
  { key: 'handover', label: '接管规则' },
]

const KNOWLEDGE_COLUMNS: DataTableColumn[] = [
  { key: 'question', header: '问题', width: '40%' },
  { key: 'answer', header: '回答', width: '60%' },
]

const PRODUCT_COLUMNS: DataTableColumn[] = [
  { key: 'photo', header: '照片', width: '8%' },
  { key: 'name', header: '商品名称', width: '15%' },
  { key: 'description', header: '商品介绍', width: '22%' },
  { key: 'pricing', header: '定价', width: '10%' },
  { key: 'priceRedline', header: '价格红线', width: '10%' },
  { key: 'creator', header: '创建人', width: '10%' },
  { key: 'updatedAt', header: '更新时间', width: '15%' },
  { key: 'link', header: '商品链接', width: '10%' },
]

const ACTIVITY_COLUMNS: DataTableColumn[] = [
  { key: 'name', header: '活动名称', width: '25%' },
  { key: 'description', header: '活动描述', width: '50%' },
  { key: 'link', header: '活动链接', width: '25%' },
]

const MOCK_KNOWLEDGE_DATA: DataTableRow[] = [
  { question: '这款精华适合什么肤质？', answer: '这款精华适合干性至混合性肌肤，含有透明质酸和烟酰胺成分，深层保湿的同时提亮肤色。' },
  { question: '孕期可以用你们的产品吗？', answer: '孕期建议使用专为孕妇设计的温和系列，我们有孕期专用产品线，不含酒精和香精，请咨询客服获取推荐。' },
  { question: '产品有副作用吗？', answer: '我们的产品经过严格检测，符合国家化妆品安全标准。如有过敏不适，请立即停用并咨询专业医生。' },
  { question: '如何判断产品是否是正品？', answer: '正品包装均有防伪码，可扫码验证。每件产品都有唯一溯源码，您也可以在官网输入防伪码查询。' },
]

const MOCK_PRODUCT_DATA: DataTableRow[] = [
  { photo: '🧴', name: '玻尿酸深层保湿精华液', description: '富含高浓度玻尿酸，深层补水锁水，改善干燥暗沉', pricing: '¥299', priceRedline: '¥199', creator: '张三', updatedAt: '2024-03-28', link: '链接' },
  { photo: '✨', name: '焕亮维C美白套装', description: '高浓度VC精华+美白面霜，淡化色斑均匀肤色', pricing: '¥599', priceRedline: '¥399', creator: '李四', updatedAt: '2024-03-25', link: '链接' },
  { photo: '👁️', name: '紧致抗皱眼霜', description: '含有视黄醇和肽成分，有效改善细纹和眼袋问题', pricing: '¥459', priceRedline: '¥299', creator: '张三', updatedAt: '2024-03-20', link: '链接' },
  { photo: '🧼', name: '温和氨基酸洁面乳', description: '弱酸性配方，温和清洁不紧绷，敏感肌可用', pricing: '¥129', priceRedline: '¥89', creator: '王五', updatedAt: '2024-03-18', link: '链接' },
]

const MOCK_ACTIVITY_DATA: DataTableRow[] = [
  { name: '春季护肤季', description: '全场满300减50，再送精美护肤小样套装', link: 'https://beauty.example.com/activity/spring-sale' },
  { name: '会员日专享', description: '会员双倍积分，专属优惠券限时领取', link: 'https://beauty.example.com/activity/vip-day' },
  { name: '新品体验官招募', description: '免费申领新品试用装，晒图返全额定金', link: 'https://beauty.example.com/activity/tester' },
]

function downloadExcelTemplate(filename: string, headers: string[], sampleData: string[][]) {
  const wsData = [headers, ...sampleData]
  const ws = XLSX.utils.aoa_to_sheet(wsData)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'Sheet1')
  XLSX.writeFile(wb, filename)
}

function AiSettingsView() {
  const [activeTab, setActiveTab] = useState<TabKey>('overview')
  const [replyStyle, setReplyStyle] = useState<ReplyStyle>('business')
  const [aiName, setAiName] = useState<'daC' | 'xiaoQ' | 'amei' | 'custom'>('daC')
  const [customName, setCustomName] = useState('')
  const [customNameLocked, setCustomNameLocked] = useState(false)
  const [isWechatBound, setIsWechatBound] = useState(false)
  const [wechatAccount] = useState('beauty_angel')

  const [knowledgeData, setKnowledgeData] = useState<DataTableRow[]>(MOCK_KNOWLEDGE_DATA)
  const [productData, setProductData] = useState<DataTableRow[]>(MOCK_PRODUCT_DATA)
  const [activityData, setActivityData] = useState<DataTableRow[]>(MOCK_ACTIVITY_DATA)

  const [handoverRules, setHandoverRules] = useState({
    explicitRequest: true,
    complaintIntent: true,
    nightPriority: true,
  })

  // Dialog state
  const [dialogOpen, setDialogOpen] = useState(false)
  const [dialogTitle, setDialogTitle] = useState('')
  const [editingType, setEditingType] = useState<'knowledge' | 'product' | 'activity' | null>(null)
  const [editingIndex, setEditingIndex] = useState<number | null>(null)
  const [dialogForm, setDialogForm] = useState<Record<string, string>>({})

  const openAddDialog = (type: 'knowledge' | 'product' | 'activity') => {
    setEditingType(type)
    setEditingIndex(null)
    if (type === 'knowledge') {
      setDialogTitle('新建知识库条目')
      setDialogForm({ question: '', answer: '' })
    } else if (type === 'product') {
      setDialogTitle('新建商品')
      setDialogForm({ photo: '', name: '', description: '', pricing: '', priceRedline: '', link: '' })
    } else {
      setDialogTitle('新建活动')
      setDialogForm({ name: '', description: '', link: '' })
    }
    setDialogOpen(true)
  }

  const openEditDialog = (type: 'knowledge' | 'product' | 'activity', index: number) => {
    setEditingType(type)
    setEditingIndex(index)
    if (type === 'knowledge') {
      setDialogTitle('编辑知识库条目')
      setDialogForm({ question: knowledgeData[index].question as string, answer: knowledgeData[index].answer as string })
    } else if (type === 'product') {
      const p = productData[index]
      setDialogTitle('编辑商品')
      setDialogForm({ photo: p.photo as string, name: p.name as string, description: p.description as string, pricing: p.pricing as string, priceRedline: p.priceRedline as string, link: p.link as string })
    } else {
      setDialogTitle('编辑活动')
      setDialogForm({ name: activityData[index].name as string, description: activityData[index].description as string, link: activityData[index].link as string })
    }
    setDialogOpen(true)
  }

  const handleDialogSave = () => {
    if (!editingType) return
    if (editingType === 'knowledge') {
      if (editingIndex !== null) {
        const newData = [...knowledgeData]
        newData[editingIndex] = { question: dialogForm.question, answer: dialogForm.answer }
        setKnowledgeData(newData)
      } else {
        setKnowledgeData([...knowledgeData, { question: dialogForm.question, answer: dialogForm.answer }])
      }
    } else if (editingType === 'product') {
      if (editingIndex !== null) {
        const newData = [...productData]
        newData[editingIndex] = { photo: dialogForm.photo, name: dialogForm.name, description: dialogForm.description, pricing: dialogForm.pricing, priceRedline: dialogForm.priceRedline, creator: productData[editingIndex].creator, updatedAt: new Date().toISOString().split('T')[0], link: dialogForm.link }
        setProductData(newData)
      } else {
        setProductData([...productData, { photo: dialogForm.photo, name: dialogForm.name, description: dialogForm.description, pricing: dialogForm.pricing, priceRedline: dialogForm.priceRedline, creator: '当前用户', updatedAt: new Date().toISOString().split('T')[0], link: dialogForm.link }])
      }
    } else {
      if (editingIndex !== null) {
        const newData = [...activityData]
        newData[editingIndex] = { name: dialogForm.name, description: dialogForm.description, link: dialogForm.link }
        setActivityData(newData)
      } else {
        setActivityData([...activityData, { name: dialogForm.name, description: dialogForm.description, link: dialogForm.link }])
      }
    }
    setDialogOpen(false)
  }

  const handleDeleteKnowledge = (index: number) => {
    setKnowledgeData(knowledgeData.filter((_, i) => i !== index))
  }

  const handleDeleteProduct = (index: number) => {
    setProductData(productData.filter((_, i) => i !== index))
  }

  const handleDeleteActivity = (index: number) => {
    setActivityData(activityData.filter((_, i) => i !== index))
  }

  const handleDownloadKnowledgeTemplate = () => {
    downloadExcelTemplate('知识库模板.xlsx', ['问题', '回答'], [
      ['这款产品适合敏感肌吗？', '本产品经过敏感肌测试，不含酒精和香精，建议先在耳后试用。'],
      ['如何申请退货？', '收到商品7天内可申请退货，请联系客服提供订单号即可办理。'],
    ])
  }

  const handleDownloadProductTemplate = () => {
    downloadExcelTemplate('商品模板.xlsx', ['照片', '商品名称', '商品介绍', '定价', '价格红线', '商品链接'], [
      ['🧴', '玻尿酸保湿面膜', '深层补水锁水，适合干燥肌肤', '¥299', '¥199', 'https://beauty.example.com/product/1'],
      ['🧼', '控油洁面乳', '清爽控油，深层清洁毛孔', '¥129', '¥89', 'https://beauty.example.com/product/2'],
    ])
  }

  const handleDownloadActivityTemplate = () => {
    downloadExcelTemplate('活动模板.xlsx', ['活动名称', '活动描述', '活动链接'], [
      ['母亲节特惠', '全场护肤品8折起，满500送精美礼盒', 'https://beauty.example.com/activity/mothers-day'],
      ['618大促', '年度最大优惠力度，错过等一年', 'https://beauty.example.com/activity/618'],
    ])
  }

  const renderDialogContent = () => {
    if (editingType === 'knowledge') {
      return (
        <div className="space-y-4">
          <div>
            <label className="mb-1.5 block text-sm font-medium text-foreground">问题</label>
            <textarea
              value={dialogForm.question}
              onChange={(e) => setDialogForm({ ...dialogForm, question: e.target.value })}
              className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
              rows={3}
              placeholder="请输入常见问题"
            />
          </div>
          <div>
            <label className="mb-1.5 block text-sm font-medium text-foreground">回答</label>
            <textarea
              value={dialogForm.answer}
              onChange={(e) => setDialogForm({ ...dialogForm, answer: e.target.value })}
              className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
              rows={4}
              placeholder="请输入标准回答"
            />
          </div>
        </div>
      )
    }
    return (
      <div className="space-y-4">
        {editingType === 'product' && (
          <div>
            <label className="mb-1.5 block text-sm font-medium text-foreground">商品图片</label>
            <div className="flex items-center gap-4">
              <label className="flex h-20 w-20 cursor-pointer items-center justify-center rounded-lg border border-dashed border-border/70 bg-muted/30 hover:border-primary/50 hover:bg-muted/50">
                {dialogForm.photo ? (
                  <img src={dialogForm.photo} alt="预览" className="h-full w-full rounded-lg object-cover" />
                ) : (
                  <span className="text-3xl text-muted-foreground">+</span>
                )}
                <input
                  type="file"
                  accept="image/*"
                  onChange={(e) => {
                    const file = e.target.files?.[0]
                    if (file) {
                      const reader = new FileReader()
                      reader.onload = (ev) => {
                        setDialogForm({ ...dialogForm, photo: ev.target?.result as string })
                      }
                      reader.readAsDataURL(file)
                    }
                  }}
                  className="hidden"
                />
              </label>
              <p className="text-xs text-muted-foreground">点击上传商品图片，建议尺寸 200×200</p>
            </div>
          </div>
        )}
        <div>
          <label className="mb-1.5 block text-sm font-medium text-foreground">名称</label>
          <input
            type="text"
            value={dialogForm.name}
            onChange={(e) => setDialogForm({ ...dialogForm, name: e.target.value })}
            className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
            placeholder={editingType === 'product' ? '请输入商品名称' : '请输入活动名称'}
          />
        </div>
        <div>
          <label className="mb-1.5 block text-sm font-medium text-foreground">{editingType === 'product' ? '商品介绍' : '活动描述'}</label>
          <textarea
            value={dialogForm.description}
            onChange={(e) => setDialogForm({ ...dialogForm, description: e.target.value })}
            className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
            rows={3}
            placeholder="请输入详细描述"
          />
        </div>
        {editingType === 'product' && (
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1.5 block text-sm font-medium text-foreground">定价</label>
              <input
                type="text"
                value={dialogForm.pricing}
                onChange={(e) => setDialogForm({ ...dialogForm, pricing: e.target.value })}
                className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                placeholder="¥299"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-sm font-medium text-foreground">价格红线</label>
              <input
                type="text"
                value={dialogForm.priceRedline}
                onChange={(e) => setDialogForm({ ...dialogForm, priceRedline: e.target.value })}
                className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                placeholder="¥199"
              />
            </div>
          </div>
        )}
        <div>
          <label className="mb-1.5 block text-sm font-medium text-foreground">链接</label>
          <input
            type="text"
            value={dialogForm.link}
            onChange={(e) => setDialogForm({ ...dialogForm, link: e.target.value })}
            className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
            placeholder="https://"
          />
        </div>
      </div>
    )
  }

  const renderTabContent = () => {
    switch (activeTab) {
      case 'overview':
        return (
          <div className="space-y-5">
            <BindingCard
              status={isWechatBound ? 'bound' : 'unbound'}
              account={isWechatBound ? wechatAccount : undefined}
              onBind={() => setIsWechatBound(true)}
            />

            <div className="rounded-xl border border-border/80 bg-white p-4">
              <div className="mb-4 flex items-center gap-2">
                <Speech className="h-5 w-5 text-primary" />
                <p className="text-sm font-semibold text-foreground">AI客服名字</p>
              </div>
              <div className="grid grid-cols-4 gap-2">
                {[
                  { key: 'daC', label: '大C', desc: '专业顾问形象' },
                  { key: 'xiaoQ', label: '小Q', desc: '贴心助手形象' },
                  { key: 'amei', label: '阿妹', desc: '亲切闺蜜形象' },
                  { key: 'custom', label: '自定义', desc: '自定义AI形象' },
                ].map((item) => {
                  const isActive = aiName === item.key
                  return (
                    <div key={item.key}>
                      <button
                        type="button"
                        onClick={() => setAiName(item.key as typeof aiName)}
                        className={`w-full rounded-lg border px-3 py-2 text-left transition ${
                          isActive
                            ? 'border-primary bg-brand-soft text-primary'
                            : 'border-border/70 bg-white text-foreground hover:border-primary/50 hover:bg-muted/50'
                        }`}
                      >
                        <p className={`text-sm font-semibold ${isActive ? 'text-primary' : 'text-foreground'}`}>{item.label}</p>
                        <p className={`mt-0.5 text-xs ${isActive ? 'text-primary/70' : 'text-muted-foreground'}`}>{item.desc}</p>
                      </button>
                      {item.key === 'custom' && aiName === 'custom' && (
                        <div className="mt-1.5 flex items-center gap-1.5">
                          <input
                            type="text"
                            value={customName}
                            onChange={(e) => setCustomName(e.target.value)}
                            disabled={customNameLocked}
                            placeholder="输入名字"
                            className="flex-1 rounded-lg border border-border/70 bg-muted/30 px-2 py-1.5 text-xs focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary disabled:cursor-not-allowed disabled:opacity-60"
                          />
                          {customNameLocked ? (
                            <button
                              type="button"
                              onClick={() => setCustomNameLocked(false)}
                              className="shrink-0 rounded-lg border border-border/70 bg-muted/30 px-2 py-1.5 text-xs text-muted-foreground hover:bg-muted/50"
                            >
                              编辑
                            </button>
                          ) : (
                            <button
                              type="button"
                              onClick={() => setCustomNameLocked(true)}
                              disabled={!customName}
                              className="shrink-0 rounded-lg bg-primary px-2 py-1.5 text-xs text-white hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-50"
                            >
                              确定
                            </button>
                          )}
                        </div>
                      )}
                    </div>
                  )
                })}
              </div>
            </div>

            <div className="rounded-xl border border-border/80 bg-white p-4">
              <div className="mb-4 flex items-center gap-2">
                <Speech className="h-5 w-5 text-primary" />
                <p className="text-sm font-semibold text-foreground">回复风格</p>
              </div>
              <ReplyStyleSelector value={replyStyle} onChange={setReplyStyle} />
            </div>
          </div>
        )

      case 'knowledge':
        return (
          <div className="space-y-4">
            <div className="flex items-start gap-2 rounded-lg border border-primary/20 bg-primary/5 p-3">
              <AlertCircle className="h-4 w-4 shrink-0 text-primary mt-0.5" />
              <p className="text-sm text-foreground">请添加完整的行业信息和QA信息以便AI客服更准确回答。</p>
            </div>
            <DataTable
              columns={KNOWLEDGE_COLUMNS}
              data={knowledgeData}
              onAdd={() => openAddDialog('knowledge')}
              onImport={() => console.log('import knowledge')}
              onDownloadTemplate={handleDownloadKnowledgeTemplate}
              onDelete={handleDeleteKnowledge}
              onEdit={(index) => openEditDialog('knowledge', index)}
              emptyText="暂无知识库条目，请点击新建添加"
            />
          </div>
        )

      case 'products':
        return (
          <div className="space-y-4">
            <DataTable
              columns={PRODUCT_COLUMNS}
              data={productData}
              onAdd={() => openAddDialog('product')}
              onImport={() => console.log('import products')}
              onDownloadTemplate={handleDownloadProductTemplate}
              onDelete={handleDeleteProduct}
              onEdit={(index) => openEditDialog('product', index)}
              emptyText="暂无商品信息，请点击新建添加"
            />
          </div>
        )

      case 'activities':
        return (
          <div className="space-y-4">
            <DataTable
              columns={ACTIVITY_COLUMNS}
              data={activityData}
              onAdd={() => openAddDialog('activity')}
              onImport={() => console.log('import activities')}
              onDownloadTemplate={handleDownloadActivityTemplate}
              onDelete={handleDeleteActivity}
              onEdit={(index) => openEditDialog('activity', index)}
              emptyText="暂无活动信息，请点击新建添加"
            />
          </div>
        )

      case 'handover':
        return (
          <div className="rounded-xl border border-border/80 bg-white p-5">
            <div className="mb-5 flex items-center gap-2">
              <Shield className="h-5 w-5 text-primary" />
              <p className="text-sm font-semibold text-foreground">人工接管触发条件</p>
            </div>

            <div className="space-y-4">
              <HandoverRuleItem
                icon={<MessageSquare className="h-4 w-4" />}
                title="客户明确要求转人工"
                description="当客户发送「转人工」「人工客服」「真人」等关键词时，立即转人工"
                checked={handoverRules.explicitRequest}
                onChange={(checked) => setHandoverRules({ ...handoverRules, explicitRequest: checked })}
              />

              <HandoverRuleItem
                icon={<AlertCircle className="h-4 w-4" />}
                title="投诉意图检测"
                description="当检测到投诉倾向的语义时，自动提醒并转人工处理"
                checked={handoverRules.complaintIntent}
                onChange={(checked) => setHandoverRules({ ...handoverRules, complaintIntent: checked })}
              />

              <HandoverRuleItem
                icon={<Clock className="h-4 w-4" />}
                title="夜间值守策略"
                description="23:00 后开启重点用户优先转人工，确保夜间服务质量"
                checked={handoverRules.nightPriority}
                onChange={(checked) => setHandoverRules({ ...handoverRules, nightPriority: checked })}
              />
            </div>
          </div>
        )

      default:
        return null
    }
  }

  return (
    <div className="space-y-5">
      <Tabs items={TABS} activeKey={activeTab} onChange={(key) => setActiveTab(key as TabKey)} />

      <div className="min-h-0 flex-1 overflow-auto">{renderTabContent()}</div>

      <Dialog
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        title={dialogTitle}
        footer={
          <>
            <button
              type="button"
              onClick={() => setDialogOpen(false)}
              className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50"
            >
              取消
            </button>
            <button
              type="button"
              onClick={handleDialogSave}
              className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90"
            >
              保存
            </button>
          </>
        }
      >
        {renderDialogContent()}
      </Dialog>
    </div>
  )
}

function HandoverRuleItem({
  icon,
  title,
  description,
  checked,
  onChange,
  extra,
}: {
  icon: React.ReactNode
  title: string
  description: string
  checked: boolean
  onChange: (checked: boolean) => void
  extra?: React.ReactNode
}) {
  return (
    <div className={`rounded-lg border p-4 transition ${checked ? 'border-primary/30 bg-primary/5' : 'border-border/70 bg-white'}`}>
      <div className="flex items-start justify-between gap-4">
        <div className="flex items-start gap-3">
          <div className={`mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg ${checked ? 'bg-primary/12 text-primary' : 'bg-muted text-muted-foreground'}`}>
            {icon}
          </div>
          <div>
            <p className="text-sm font-semibold text-foreground">{title}</p>
            <p className="mt-1 text-xs leading-5 text-muted-foreground">{description}</p>
            {extra}
          </div>
        </div>
        <button
          type="button"
          role="switch"
          aria-checked={checked}
          onClick={() => onChange(!checked)}
          className={`relative h-7 w-12 shrink-0 rounded-full transition ${checked ? 'bg-primary' : 'bg-muted-foreground/20'}`}
        >
          <span className={`absolute top-1 h-5 w-5 rounded-full bg-white shadow-sm transition ${checked ? 'left-6' : 'left-1'}`} />
        </button>
      </div>
    </div>
  )
}

export default AiSettingsView
