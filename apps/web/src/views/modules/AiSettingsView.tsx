import { useEffect, useRef, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { AlertCircle, Brain, Clock, Info, Loader2, MessageSquare, Plus, Shield, Speech } from 'lucide-react'
import Tabs, { type TabItem } from '@/components/widgets/Tabs'
import WecomAccountList from '@/components/widgets/WecomAccountList'
import WecomBindDialog from '@/components/widgets/WecomBindDialog'
import DataTable, { type DataTableColumn, type DataTableRow } from '@/components/widgets/DataTable'
import Dialog from '@/components/widgets/Dialog'
import ReplyStyleSelector from '@/components/widgets/ReplyStyleSelector'
import { getAiPersonas, type AiPersona } from '@/lib/aiPersonaService'
import { listAiReplyStyles, type AiReplyStyle } from '@/lib/aiReplyStyleService'
import {
  createIndustryKnowledge,
  deleteIndustryKnowledge,
  listIndustryKnowledge,
  updateIndustryKnowledge,
  type IndustryKnowledgeItem,
} from '@/lib/industryKnowledgeService'
import {
  AiProductImportRequestError,
  createAiProduct,
  deleteAiProduct,
  formatAiProductImportError,
  generateAiProductImagePresign,
  importAiProducts,
  listAiProducts,
  parseAmountInput,
  uploadAiProductImageToCos,
  updateAiProduct,
  type AiProduct,
} from '@/lib/aiProductService'
import {
  createRouteRule,
  deleteRouteRule,
  listRouteRules,
  updateRouteRule,
  type RouteRule,
  type MatchType,
  type RouteTarget,
} from '@/lib/routeRuleService'

type SectionKey = 'overview' | 'knowledge' | 'products' | 'handover' | 'rules'
type TopTabKey = 'ai-service' | 'ai-ops'
type KnowledgeTabKey = 'faq' | 'industry'

const TOP_TABS: TabItem[] = [
  { key: 'ai-service', label: 'AI客服配置' },
  { key: 'ai-ops', label: 'AI运营配置' },
]

const KNOWLEDGE_TABS: TabItem[] = [
  { key: 'faq', label: '知识库' },
  { key: 'industry', label: '品牌知识' },
]

function getSectionFromPath(pathname: string): SectionKey {
  if (pathname.endsWith('/knowledge')) return 'knowledge'
  if (pathname.endsWith('/products')) return 'products'
  if (pathname.endsWith('/handover')) return 'handover'
  if (pathname.endsWith('/rules')) return 'rules'
  return 'overview'
}

const MATCH_TYPE_LABELS: Record<MatchType, string> = {
  EXACT: '精确匹配',
  KEYWORD: '关键词匹配',
  REGEX: '正则匹配',
}

const ROUTE_TARGET_LABELS: Record<RouteTarget, string> = {
  TRANSFER_HUMAN: '转人工',
  FIXED_REPLY: '固定回复',
}

const RULE_COLUMNS: DataTableColumn[] = [
  { key: 'matchType', header: '匹配方式', width: '12%' },
  { key: 'matchPattern', header: '匹配内容', width: '28%' },
  { key: 'routeTarget', header: '路由目标', width: '12%' },
  { key: 'replyContent', header: '回复内容', width: '33%' },
  { key: 'status', header: '状态', width: '10%' },
]

const FAQ_CATEGORIES = ['售后政策', '购物指南', '配送相关', '未分类']
const BRAND_CATEGORIES = ['品牌故事', '产品知识', '品牌活动', '未分类']
const FAQ_CATEGORY_SET = new Set(FAQ_CATEGORIES)
const BRAND_CATEGORY_SET = new Set(BRAND_CATEGORIES)

const KNOWLEDGE_COLUMNS: DataTableColumn[] = [
  { key: 'category', header: '分类', width: '12%' },
  { key: 'question', header: '标准问题', width: '20%' },
  { key: 'answer', header: '回答内容', width: '30%' },
  { key: 'keywords', header: '关键词/相似问法', width: '20%' },
  { key: 'status', header: '状态', width: '10%' },
]

const BRAND_KNOWLEDGE_COLUMNS: DataTableColumn[] = [
  { key: 'category', header: '分类', width: '12%' },
  { key: 'question', header: '标题', width: '25%' },
  { key: 'answer', header: '内容', width: '43%' },
  { key: 'status', header: '状态', width: '10%' },
]

const PRODUCT_COLUMNS: DataTableColumn[] = [
  { key: 'photo', header: '照片', width: '100px', minWidth: '100px' },
  { key: 'name', header: '商品名称', width: '15%', minWidth: '10ch' },
  { key: 'description', header: '商品介绍', width: '22%', minWidth: '15ch' },
  { key: 'pricing', header: '定价', width: '10%' },
  { key: 'updatedAt', header: '更新时间', width: '15%' },
  { key: 'link', header: '商品链接', width: '10%', minWidth: '120px' },
]

const ACTIVITY_COLUMNS: DataTableColumn[] = [
  { key: 'name', header: '活动名称', width: '25%' },
  { key: 'description', header: '活动描述', width: '50%' },
  { key: 'link', header: '活动链接', width: '25%' },
]

const MOCK_ACTIVITY_DATA: DataTableRow[] = [
  { name: '春季护肤季', description: '全场满300减50，再送精美护肤小样套装', link: 'https://beauty.example.com/activity/spring-sale' },
  { name: '会员日专享', description: '会员双倍积分，专属优惠券限时领取', link: 'https://beauty.example.com/activity/vip-day' },
  { name: '新品体验官招募', description: '免费申领新品试用装，晒图返全额定金', link: 'https://beauty.example.com/activity/tester' },
]

type LocalProductImage = {
  objectKey: string
  originalFilename: string
  previewUrl: string
}

type ProductDialogImageState = {
  persistedAssetId: string | null
  persistedPreviewUrl: string | null
  localImage: LocalProductImage | null
  uploading: boolean
  progress: number
}

const EMPTY_PRODUCT_IMAGE_STATE: ProductDialogImageState = {
  persistedAssetId: null,
  persistedPreviewUrl: null,
  localImage: null,
  uploading: false,
  progress: 0,
}

async function downloadExcelTemplate(filename: string, headers: string[], sampleData: string[][]) {
  const XLSX = await import('xlsx')
  const wsData = [headers, ...sampleData]
  const ws = XLSX.utils.aoa_to_sheet(wsData)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'Sheet1')
  XLSX.writeFile(wb, filename)
}

function AiSettingsView() {
  const location = useLocation()
  const section = getSectionFromPath(location.pathname)
  const [activeTopTab, setActiveTopTab] = useState<TopTabKey>('ai-service')
  const [activeKnowledgeTab, setActiveKnowledgeTab] = useState<KnowledgeTabKey>('faq')
  const [replyStyleList, setReplyStyleList] = useState<AiReplyStyle[]>([])
  const [replyStyleLoading, setReplyStyleLoading] = useState(true)
  const [replyStyleError, setReplyStyleError] = useState<string | null>(null)
  const [replyStyleValue, setReplyStyleValue] = useState<string | null>(null)
  const [isWechatBound] = useState(false)
  const [wechatAccount] = useState('beauty_angel')
  const [bindDialogOpen, setBindDialogOpen] = useState(false)
  const [accountListRefreshKey, setAccountListRefreshKey] = useState(0)
  const [personaList, setPersonaList] = useState<AiPersona[]>([])
  const [personaLoading, setPersonaLoading] = useState(true)
  const [personaError, setPersonaError] = useState<string | null>(null)
  const [selectedPersonaId, setSelectedPersonaId] = useState<string | null>(null)
  const [customPersonaName, setCustomPersonaName] = useState('')
  const [customPersonaSaved, setCustomPersonaSaved] = useState(false)
  const [personaDialogOpen, setPersonaDialogOpen] = useState(false)
  const [styleDialogOpen, setStyleDialogOpen] = useState(false)

  // 客服开关状态
  const [aiServiceEnabled, setAiServiceEnabled] = useState(true)

  // AI运营配置
  const [aiOpsEnabled, setAiOpsEnabled] = useState(true)
  const [opsPrompt, setOpsPrompt] = useState('')
  const [opsPromptSaving, setOpsPromptSaving] = useState(false)

  const [intentPrompt, setIntentPrompt] = useState('')
  const [intentPromptSaving, setIntentPromptSaving] = useState(false)

  const [knowledgeList, setKnowledgeList] = useState<IndustryKnowledgeItem[]>([])
  const [knowledgeLoading, setKnowledgeLoading] = useState(true)
  const [knowledgeError, setKnowledgeError] = useState<string | null>(null)
  const [knowledgeCategoryFilter, setKnowledgeCategoryFilter] = useState<string>('all')
  const [brandCategoryFilter, setBrandCategoryFilter] = useState<string>('all')
  const [industryInfo, setIndustryInfo] = useState('')
  const [industryInfoSaved, setIndustryInfoSaved] = useState('')
  const [industrySaving, setIndustrySaving] = useState(false)
  const [productList, setProductList] = useState<AiProduct[]>([])
  const [productLoading, setProductLoading] = useState(true)
  const [productError, setProductError] = useState<string | null>(null)
  const [activityData, setActivityData] = useState<DataTableRow[]>(MOCK_ACTIVITY_DATA)
  const [importingProduct, setImportingProduct] = useState(false)

  const [ruleList, setRuleList] = useState<RouteRule[]>([])
  const [ruleLoading, setRuleLoading] = useState(true)
  const [ruleError, setRuleError] = useState<string | null>(null)

  const [handoverConfig, setHandoverConfig] = useState({
    enableWorkTimeLimit: true,
    serviceStartTime: '09:00',
    serviceEndTime: '21:00',
    workdays: ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'],
    offHoursMessage: '',
    queueFullMessage: '',
    maxConcurrentPerAgent: 5,
    preTransferMessage: '',
    enableAutoSummary: true,
    greetingTemplate: '',
  })
  const [handoverSaving, setHandoverSaving] = useState(false)
  const [handoverLoaded, setHandoverLoaded] = useState(false)

  // Dialog state
  const [dialogOpen, setDialogOpen] = useState(false)
  const [dialogTitle, setDialogTitle] = useState('')
  const [editingType, setEditingType] = useState<'knowledge' | 'brand-knowledge' | 'product' | 'activity' | 'rule' | null>(null)
  const [editingIndex, setEditingIndex] = useState<number | null>(null)
  const [dialogForm, setDialogForm] = useState<Record<string, string>>({})
  const [dialogSaving, setDialogSaving] = useState(false)
  const [dialogError, setDialogError] = useState<string | null>(null)
  const [productImage, setProductImage] = useState<ProductDialogImageState>(EMPTY_PRODUCT_IMAGE_STATE)
  const productImageInputRef = useRef<HTMLInputElement | null>(null)

  useEffect(() => {
    let cancelled = false

    const initializePersonas = async () => {
      setPersonaLoading(true)
      setPersonaError(null)
      try {
        const data = await getAiPersonas('SYS_PRESET')
        if (cancelled) {
          return
        }
        const enabledPersonas = (data ?? []).filter((persona) => persona.status === 'ENABLED')
        setPersonaList(enabledPersonas)
        setSelectedPersonaId((current) => {
          if (current && current !== 'custom' && enabledPersonas.some((persona) => persona.id === current)) {
            return current
          }
          return enabledPersonas[0]?.id ?? 'custom'
        })
      } catch (error) {
        if (cancelled) {
          return
        }
        setPersonaList([])
        setPersonaError(error instanceof Error ? error.message : 'AI客服形象加载失败')
        setSelectedPersonaId('custom')
      } finally {
        if (!cancelled) {
          setPersonaLoading(false)
        }
      }
    }

    void initializePersonas()

    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    let cancelled = false

    const initializeKnowledge = async () => {
      setKnowledgeLoading(true)
      setKnowledgeError(null)
      try {
        const data = await listIndustryKnowledge()
        if (!cancelled) {
          setKnowledgeList(data)
        }
      } catch (error) {
        if (!cancelled) {
          setKnowledgeList([])
          setKnowledgeError(error instanceof Error ? error.message : '行业知识加载失败')
        }
      } finally {
        if (!cancelled) {
          setKnowledgeLoading(false)
        }
      }
    }

    void initializeKnowledge()

    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    let cancelled = false

    const initializeReplyStyles = async () => {
      setReplyStyleLoading(true)
      setReplyStyleError(null)
      try {
        const data = await listAiReplyStyles('SYS_PRESET')
        if (cancelled) {
          return
        }
        const enabledStyles = (data ?? []).filter((s) => s.status === 'ENABLED')
        setReplyStyleList(enabledStyles)
        setReplyStyleValue((current) => {
          if (current && enabledStyles.some((s) => s.styleCode === current)) {
            return current
          }
          return enabledStyles[0]?.styleCode ?? null
        })
      } catch (error) {
        if (cancelled) {
          return
        }
        setReplyStyleList([])
        setReplyStyleError(error instanceof Error ? error.message : '回复风格加载失败')
      } finally {
        if (!cancelled) {
          setReplyStyleLoading(false)
        }
      }
    }

    void initializeReplyStyles()

    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    let cancelled = false

    const initializeProducts = async () => {
      setProductLoading(true)
      setProductError(null)
      try {
        const data = await listAiProducts()
        if (!cancelled) {
          setProductList(data)
        }
      } catch (error) {
        if (!cancelled) {
          setProductList([])
          setProductError(error instanceof Error ? error.message : '商品加载失败')
        }
      } finally {
        if (!cancelled) {
          setProductLoading(false)
        }
      }
    }

    void initializeProducts()

    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    let cancelled = false

    const initializeRules = async () => {
      setRuleLoading(true)
      setRuleError(null)
      try {
        const data = await listRouteRules()
        if (!cancelled) {
          setRuleList(data)
        }
      } catch (error) {
        if (!cancelled) {
          setRuleList([])
          setRuleError(error instanceof Error ? error.message : '规则加载失败')
        }
      } finally {
        if (!cancelled) {
          setRuleLoading(false)
        }
      }
    }

    void initializeRules()

    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (section !== 'handover' || handoverLoaded) return
    let cancelled = false
    const loadConfig = async () => {
      try {
        const res = await fetch('/api/admin/v1/ai/handover-rules', {
          headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${localStorage.getItem('auth_token') || ''}`, 'X-Tenant-Id': 't_001' },
        })
        const payload = await res.json()
        if (!cancelled && payload.code === 0 && payload.data) {
          setHandoverConfig((prev) => ({ ...prev, ...payload.data }))
          setHandoverLoaded(true)
        }
      } catch { /* ignore */ }
    }
    void loadConfig()
    return () => { cancelled = true }
  }, [section, handoverLoaded])

  const handleSaveHandover = async () => {
    setHandoverSaving(true)
    try {
      const res = await fetch('/api/admin/v1/ai/handover-rules', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', 'Authorization': `Bearer ${localStorage.getItem('auth_token') || ''}`, 'X-Tenant-Id': 't_001' },
        body: JSON.stringify(handoverConfig),
      })
      const payload = await res.json()
      if (payload.code !== 0) throw new Error(payload.message)
    } catch { /* ignore */ }
    setTimeout(() => setHandoverSaving(false), 500)
  }

  const openAddDialog = (type: 'knowledge' | 'brand-knowledge' | 'product' | 'activity' | 'rule') => {
    setEditingType(type)
    setEditingIndex(null)
    setDialogError(null)
    if (type === 'knowledge') {
      setDialogTitle('新建FAQ')
      setDialogForm({ question: '', answer: '', keywords: '', category: '未分类', enabled: 'true' })
    } else if (type === 'brand-knowledge') {
      setDialogTitle('新建品牌知识')
      setDialogForm({ question: '', answer: '', category: '品牌故事', enabled: 'true' })
    } else if (type === 'product') {
      openProductDialog()
    } else if (type === 'rule') {
      setDialogTitle('新建规则')
      setDialogForm({ matchType: 'KEYWORD', matchPattern: '', routeTarget: 'TRANSFER_HUMAN', replyContent: '' })
    } else {
      setDialogTitle('新建活动')
      setDialogForm({ name: '', description: '', link: '' })
    }
    setDialogOpen(true)
  }

  const openEditDialog = (type: 'knowledge' | 'brand-knowledge' | 'product' | 'activity' | 'rule', index: number) => {
    setEditingType(type)
    setEditingIndex(index)
    setDialogError(null)
    if (type === 'knowledge') {
      const knowledge = knowledgeList[index]
      if (!knowledge) {
        return
      }
      setDialogTitle('编辑FAQ')
      setDialogForm({ question: knowledge.question, answer: knowledge.answer, keywords: (knowledge.keywords || []).join('、'), category: knowledge.category || '未分类', enabled: String(knowledge.enabled !== false) })
    } else if (type === 'brand-knowledge') {
      const knowledge = knowledgeList[index]
      if (!knowledge) {
        return
      }
      setDialogTitle('编辑品牌知识')
      setDialogForm({ question: knowledge.question, answer: knowledge.answer, category: knowledge.category || '未分类', enabled: String(knowledge.enabled !== false) })
    } else if (type === 'product') {
      const p = productList[index]
      if (!p) {
        return
      }
      openProductDialog(p)
    } else if (type === 'rule') {
      const rule = ruleList[index]
      if (!rule) {
        return
      }
      setDialogTitle('编辑规则')
      setDialogForm({
        matchType: rule.matchType,
        matchPattern: rule.matchPattern,
        routeTarget: rule.routeTarget,
        replyContent: rule.replyContent,
      })
    } else {
      setDialogTitle('编辑活动')
      setDialogForm({ name: activityData[index].name as string, description: activityData[index].description as string, link: activityData[index].link as string })
    }
    setDialogOpen(true)
  }

  const refreshProducts = async () => {
    try {
      setProductError(null)
      const data = await listAiProducts()
      setProductList(data)
    } catch (error) {
      setProductError(error instanceof Error ? error.message : '商品加载失败')
      throw error
    }
  }

  const refreshKnowledge = async () => {
    try {
      setKnowledgeError(null)
      const data = await listIndustryKnowledge()
      setKnowledgeList(data)
    } catch (error) {
      setKnowledgeError(error instanceof Error ? error.message : '行业知识加载失败')
      throw error
    }
  }

  const resetProductImageState = () => {
    setProductImage(EMPTY_PRODUCT_IMAGE_STATE)
    if (productImageInputRef.current) {
      productImageInputRef.current.value = ''
    }
  }

  const revokeLocalPreview = () => {
    const local = productImage.localImage
    if (local) {
      URL.revokeObjectURL(local.previewUrl)
    }
  }

  const handleDialogClose = () => {
    if (editingType === 'product' && productImage.uploading) {
      return
    }
    if (editingType === 'product') {
      revokeLocalPreview()
    }
    resetProductImageState()
    setDialogError(null)
    setDialogOpen(false)
  }

  const openProductDialog = (product?: AiProduct) => {
    setDialogTitle(product ? '编辑商品' : '新建商品')
    setDialogForm({
      name: product?.name ?? '',
      description: product?.description ?? '',
      pricing: product?.pricing ?? '',
      priceRedline: product?.priceRedline ?? '',
      link: product?.link ?? '',
    })
    setProductImage({
      persistedAssetId: product?.photoAssetId ?? null,
      persistedPreviewUrl: product?.photo ?? null,
      localImage: null,
      uploading: false,
      progress: 0,
    })
  }

  const getProductPreviewUrl = () => {
    return productImage.localImage?.previewUrl
      ?? productImage.persistedPreviewUrl
      ?? null
  }

  const handleProductImageUpload = async (file: File) => {
    if (!file.type.startsWith('image/')) {
      setDialogError('只能上传图片文件')
      return
    }

    revokeLocalPreview()
    setDialogError(null)
    const previewUrl = URL.createObjectURL(file)
    setProductImage((current) => ({
      ...current,
      localImage: null,
      uploading: true,
      progress: 0,
    }))

    try {
      const presign = await generateAiProductImagePresign(file)
      await uploadAiProductImageToCos(presign, file, (progress) => {
        setProductImage((current) => ({ ...current, progress }))
      })
      setProductImage((current) => ({
        ...current,
        localImage: {
          objectKey: presign.objectKey,
          originalFilename: file.name,
          previewUrl,
        },
        uploading: false,
        progress: 100,
      }))
    } catch (error) {
      URL.revokeObjectURL(previewUrl)
      setProductImage((current) => ({
        ...current,
        localImage: null,
        uploading: false,
        progress: 0,
      }))
      setDialogError(error instanceof Error ? error.message : '图片上传失败')
    }
  }

  const handleProductImageFileChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) {
      return
    }
    void handleProductImageUpload(file)
  }

  const handleRemoveProductImage = () => {
    revokeLocalPreview()
    setProductImage((current) => ({
      ...current,
      persistedAssetId: null,
      persistedPreviewUrl: null,
      localImage: null,
      uploading: false,
      progress: 0,
    }))
  }

  const handleDialogSave = async () => {
    if (!editingType) return

    if (editingType === 'product') {
      setDialogSaving(true)
      setDialogError(null)
      try {
        const localImage = productImage.localImage
        const payload = {
          photoAssetId: localImage ? null : productImage.persistedAssetId,
          imageObjectKey: localImage?.objectKey ?? null,
          imageOriginalFilename: localImage?.originalFilename ?? null,
          name: dialogForm.name,
          description: dialogForm.description,
          pricingAmount: parseAmountInput(dialogForm.pricing),
          priceRedlineAmount: parseAmountInput(dialogForm.priceRedline),
          productLink: dialogForm.link,
          triggerKeywords: [] as string[],
        }
        if (editingIndex !== null) {
          const target = productList[editingIndex]
          if (!target) {
            throw new Error('待编辑商品不存在')
          }
          await updateAiProduct(target.id, payload)
        } else {
          await createAiProduct(payload)
        }
        await refreshProducts()
        revokeLocalPreview()
        resetProductImageState()
        setDialogOpen(false)
      } catch (error) {
        setDialogError(error instanceof Error ? error.message : '保存失败')
      } finally {
        setDialogSaving(false)
      }
      return
    }

    if (editingType === 'knowledge' || editingType === 'brand-knowledge') {
      setDialogSaving(true)
      setDialogError(null)
      try {
        const keywords = editingType === 'knowledge'
          ? (dialogForm.keywords || '').split(/[,，、]/).map((k: string) => k.trim()).filter(Boolean)
          : []
        const payload = {
          question: dialogForm.question,
          answer: dialogForm.answer,
          keywords,
          category: dialogForm.category || '未分类',
          enabled: dialogForm.enabled !== 'false',
        }
        if (editingIndex !== null) {
          const target = knowledgeList[editingIndex]
          if (!target) {
            throw new Error('待编辑内容不存在')
          }
          await updateIndustryKnowledge(target.id, payload)
        } else {
          await createIndustryKnowledge(payload)
        }
        await refreshKnowledge()
        setDialogOpen(false)
      } catch (error) {
        setDialogError(error instanceof Error ? error.message : '保存失败')
      } finally {
        setDialogSaving(false)
      }
      return
    }

    if (editingType === 'activity') {
      if (editingIndex !== null) {
        const newData = [...activityData]
        newData[editingIndex] = { name: dialogForm.name, description: dialogForm.description, link: dialogForm.link }
        setActivityData(newData)
      } else {
        setActivityData([...activityData, { name: dialogForm.name, description: dialogForm.description, link: dialogForm.link }])
      }
    }

    if (editingType === 'rule') {
      setDialogSaving(true)
      setDialogError(null)
      try {
        const payload = {
          matchType: dialogForm.matchType as MatchType,
          matchPattern: dialogForm.matchPattern,
          routeTarget: dialogForm.routeTarget as RouteTarget,
          replyContent: dialogForm.routeTarget === 'FIXED_REPLY' ? dialogForm.replyContent : '',
          enabled: true,
        }
        if (editingIndex !== null) {
          const target = ruleList[editingIndex]
          if (!target) {
            throw new Error('待编辑规则不存在')
          }
          await updateRouteRule(target.id, payload)
        } else {
          await createRouteRule(payload)
        }
        await refreshRules()
        setDialogOpen(false)
      } catch (error) {
        setDialogError(error instanceof Error ? error.message : '保存失败')
      } finally {
        setDialogSaving(false)
      }
      return
    }

    setDialogOpen(false)
  }

  const handleDeleteKnowledge = async (index: number) => {
    const target = knowledgeList[index]
    if (!target) {
      return
    }
    try {
      setKnowledgeError(null)
      await deleteIndustryKnowledge(target.id)
      await refreshKnowledge()
    } catch (error) {
      setKnowledgeError(error instanceof Error ? error.message : '删除行业知识失败')
    }
  }

  const handleDeleteProduct = async (index: number) => {
    const target = productList[index]
    if (!target) {
      return
    }
    try {
      setProductError(null)
      await deleteAiProduct(target.id)
      await refreshProducts()
    } catch (error) {
      setProductError(error instanceof Error ? error.message : '删除商品失败')
    }
  }

  const handleDeleteActivity = (index: number) => {
    setActivityData(activityData.filter((_, i) => i !== index))
  }

  const refreshRules = async () => {
    try {
      setRuleError(null)
      const data = await listRouteRules()
      setRuleList(data)
    } catch (error) {
      setRuleError(error instanceof Error ? error.message : '规则加载失败')
      throw error
    }
  }

  const handleDeleteRule = async (index: number) => {
    const target = ruleList[index]
    if (!target) {
      return
    }
    try {
      setRuleError(null)
      await deleteRouteRule(target.id)
      await refreshRules()
    } catch (error) {
      setRuleError(error instanceof Error ? error.message : '删除规则失败')
    }
  }

  const handleDownloadProductTemplate = async () => {
    await downloadExcelTemplate('商品模板.xlsx', ['照片', '商品名称', '商品介绍', '定价', '价格红线', '商品链接'], [
      ['https://cdn.example.com/product-1.jpg', '玻尿酸保湿面膜', '深层补水锁水，适合干燥肌肤', '¥299', '¥199', 'https://beauty.example.com/product/1'],
      ['', '控油洁面乳', '清爽控油，深层清洁毛孔', '¥129', '¥89', 'https://beauty.example.com/product/2'],
    ])
  }

  const handleDownloadActivityTemplate = async () => {
    await downloadExcelTemplate('活动模板.xlsx', ['活动名称', '活动描述', '活动链接'], [
      ['母亲节特惠', '全场护肤品8折起，满500送精美礼盒', 'https://beauty.example.com/activity/mothers-day'],
      ['618大促', '年度最大优惠力度，错过等一年', 'https://beauty.example.com/activity/618'],
    ])
  }

  const handleProductImport = async (file: File) => {
    setImportingProduct(true)
    setProductError(null)
    try {
      await importAiProducts(file)
      await refreshProducts()
    } catch (err) {
      const message = err instanceof AiProductImportRequestError
        ? formatAiProductImportError(err)
        : err instanceof Error ? err.message : '商品导入失败'
      setProductError(message)
    } finally {
      setImportingProduct(false)
    }
  }

  const renderDialogContent = () => {
    if (editingType === 'knowledge' || editingType === 'brand-knowledge') {
      const isBrand = editingType === 'brand-knowledge'
      const categories = isBrand ? BRAND_CATEGORIES : FAQ_CATEGORIES
      return (
        <div className="space-y-4">
          <div>
            <label className="mb-1.5 block text-sm font-medium text-foreground">{isBrand ? '标题' : '标准问题'}</label>
            <input
              type="text"
              value={dialogForm.question}
              onChange={(e) => setDialogForm({ ...dialogForm, question: e.target.value })}
              className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
              placeholder={isBrand ? '如：品牌创立背景和理念' : '如：退换货规则是什么'}
            />
          </div>
          <div>
            <label className="mb-1.5 block text-sm font-medium text-foreground">{isBrand ? '内容' : '回答内容'}</label>
            <textarea
              value={dialogForm.answer}
              onChange={(e) => setDialogForm({ ...dialogForm, answer: e.target.value })}
              className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
              rows={4}
              placeholder={isBrand ? '如：品牌创立于2018年...' : '如：收到商品7天内可申请退换货...'}
            />
          </div>
          {!isBrand && (
            <div>
              <label className="mb-1.5 block text-sm font-medium text-foreground">关键词/相似问法</label>
              <input
                type="text"
                value={dialogForm.keywords}
                onChange={(e) => setDialogForm({ ...dialogForm, keywords: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                placeholder="多个关键词用逗号分隔，如：退换货、退货规则、怎么退货"
              />
              <p className="mt-1 text-xs text-muted-foreground">用于检索匹配，支持逗号、顿号分隔</p>
            </div>
          )}
          <div className="grid grid-cols-2 gap-4">
            <div>
              <label className="mb-1.5 block text-sm font-medium text-foreground">分类</label>
              <select
                value={dialogForm.category}
                onChange={(e) => setDialogForm({ ...dialogForm, category: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
              >
                {categories.map((cat) => (
                  <option key={cat} value={cat}>{cat}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1.5 block text-sm font-medium text-foreground">启用状态</label>
              <select
                value={dialogForm.enabled}
                onChange={(e) => setDialogForm({ ...dialogForm, enabled: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
              >
                <option value="true">启用</option>
                <option value="false">禁用</option>
              </select>
            </div>
          </div>
          {dialogError && (
            <p className="text-sm text-destructive">{dialogError}</p>
          )}
        </div>
      )
    }

    if (editingType === 'rule') {
      const currentRouteTarget = dialogForm.routeTarget || 'TRANSFER_HUMAN'
      return (
        <div className="space-y-4">
          <div>
            <label className="mb-1.5 block text-sm font-medium text-foreground">匹配方式</label>
            <select
              value={dialogForm.matchType || 'KEYWORD'}
              onChange={(e) => setDialogForm({ ...dialogForm, matchType: e.target.value })}
              className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
            >
              <option value="EXACT">精确匹配</option>
              <option value="KEYWORD">关键词匹配</option>
              <option value="REGEX">正则匹配</option>
            </select>
            <p className="mt-1 text-xs text-muted-foreground">
              {dialogForm.matchType === 'EXACT' ? '用户输入完全等于指定文本' : dialogForm.matchType === 'KEYWORD' ? '用户输入包含指定关键词' : '用户输入匹配正则表达式'}
            </p>
          </div>
          <div>
            <label className="mb-1.5 block text-sm font-medium text-foreground">匹配内容</label>
            <input
              type="text"
              value={dialogForm.matchPattern || ''}
              onChange={(e) => setDialogForm({ ...dialogForm, matchPattern: e.target.value })}
              className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
              placeholder={dialogForm.matchType === 'EXACT' ? '如：1' : dialogForm.matchType === 'KEYWORD' ? '如：转人工' : '如：订单号\\s*[A-Za-z0-9]+'}
            />
          </div>
          <div>
            <label className="mb-1.5 block text-sm font-medium text-foreground">路由目标</label>
            <select
              value={currentRouteTarget}
              onChange={(e) => setDialogForm({ ...dialogForm, routeTarget: e.target.value })}
              className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
            >
              <option value="TRANSFER_HUMAN">转人工</option>
              <option value="FIXED_REPLY">固定回复</option>
            </select>
          </div>
          {currentRouteTarget === 'FIXED_REPLY' && (
            <div>
              <label className="mb-1.5 block text-sm font-medium text-foreground">回复内容</label>
              <textarea
                value={dialogForm.replyContent || ''}
                onChange={(e) => setDialogForm({ ...dialogForm, replyContent: e.target.value })}
                className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                rows={3}
                placeholder="输入固定回复的话术内容"
              />
            </div>
          )}
          {dialogError && (
            <p className="text-sm text-destructive">{dialogError}</p>
          )}
        </div>
      )
    }

    return (
      <div className="space-y-4">
        {editingType === 'product' && (
          <div className="grid grid-cols-2 gap-4">
            {/* 左侧：商品图片 */}
            <div>
              <label className="mb-1.5 block text-sm font-medium text-foreground">商品图片</label>
              <input
                ref={productImageInputRef}
                type="file"
                accept="image/*"
                className="hidden"
                onChange={handleProductImageFileChange}
              />
              <div className="relative aspect-[9/16] overflow-hidden rounded-md border border-border/70 bg-muted/20">
                {!getProductPreviewUrl() ? (
                  <button
                    type="button"
                    disabled={productImage.uploading || dialogSaving}
                    onClick={() => productImageInputRef.current?.click()}
                    className="flex h-full w-full flex-col items-center justify-center text-sm text-muted-foreground transition hover:text-foreground disabled:cursor-not-allowed disabled:opacity-60"
                  >
                    <span className="font-medium text-foreground">点击上传图片</span>
                    <span className="mt-1 text-xs text-muted-foreground">支持常见图片格式</span>
                  </button>
                ) : (
                  <>
                    <img src={getProductPreviewUrl() ?? ''} alt="商品图片预览" className="h-full w-full object-cover" />
                    <div className="absolute inset-0 flex items-center justify-center bg-black/40 opacity-0 transition-opacity hover:opacity-100">
                      <div className="flex gap-2">
                        <button
                          type="button"
                          disabled={productImage.uploading || dialogSaving}
                          onClick={() => productImageInputRef.current?.click()}
                          className="rounded-sm bg-white px-3 py-1.5 text-sm font-medium text-foreground hover:bg-muted/80 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          替换
                        </button>
                        <button
                          type="button"
                          disabled={productImage.uploading || dialogSaving}
                          onClick={() => { void handleRemoveProductImage() }}
                          className="rounded-sm bg-white px-3 py-1.5 text-sm font-medium text-destructive hover:bg-muted/80 disabled:cursor-not-allowed disabled:opacity-60"
                        >
                          删除
                        </button>
                      </div>
                    </div>
                  </>
                )}
                {productImage.uploading && (
                  <div className="absolute inset-0 flex flex-col items-center justify-center bg-black/50">
                    <Loader2 className="h-6 w-6 animate-spin text-white" />
                    <span className="mt-2 text-sm text-white">上传中 {productImage.progress}%</span>
                  </div>
                )}
              </div>
            </div>
            {/* 右侧：商品信息 */}
            <div className="space-y-4">
              <div>
                <label className="mb-1.5 block text-sm font-medium text-foreground">名称</label>
                <input
                  type="text"
                  value={dialogForm.name}
                  onChange={(e) => setDialogForm({ ...dialogForm, name: e.target.value })}
                  className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                  placeholder={editingType === 'product' ? '请输入商品名称' : '请输入活动名称'}
                />
              </div>
              <div>
                <label className="mb-1.5 block text-sm font-medium text-foreground">{editingType === 'product' ? '商品介绍' : '活动描述'}</label>
                <textarea
                  value={dialogForm.description}
                  onChange={(e) => setDialogForm({ ...dialogForm, description: e.target.value })}
                  className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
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
                      className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                      placeholder="¥299"
                    />
                  </div>
                  <div>
                    <label className="mb-1.5 block text-sm font-medium text-foreground">价格红线</label>
                    <input
                      type="text"
                      value={dialogForm.priceRedline}
                      onChange={(e) => setDialogForm({ ...dialogForm, priceRedline: e.target.value })}
                      className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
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
                  className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                  placeholder="https://"
                />
              </div>
              {dialogError && (
                <p className="text-sm text-destructive">{dialogError}</p>
              )}
            </div>
          </div>
        )}
      </div>
    )
  }

  const renderContent = () => {
    switch (section) {
      case 'overview':
        return (
          <div className="space-y-4">
            <WecomAccountList
              onBindClick={() => setBindDialogOpen(true)}
              refreshTrigger={accountListRefreshKey}
            />

            {/* 客服 Prompt 配置 */}
            <div className="rounded-xl border border-border/80 bg-white p-4">
              <div className="mb-3 flex items-center gap-2">
                <Brain className="h-5 w-5 text-primary" />
                <p className="text-sm font-semibold text-foreground">客服 Prompt 配置</p>
              </div>
              <p className="mb-3 text-xs text-muted-foreground">
                定义 AI 客服的角色人设、服务风格和回复策略。好的 Prompt 能让 AI 更准确地理解客户需求、把控对话节奏、在合适的时机引导转化。
              </p>
              <textarea
                rows={10}
                value={intentPrompt}
                onChange={(e) => setIntentPrompt(e.target.value)}
                placeholder={"示例：\n你是一位专业的美妆护肤顾问，通过企业微信为顾客提供贴心的一对一服务。\n\n## 角色定位\n你亲切、专业、有耐心，像朋友一样了解顾客的肤质和需求，给出真诚的推荐。\n\n## 核心职责\n1. 解答产品咨询：成分、功效、适用肤质、使用方法、搭配建议\n2. 引导购买转化：根据需求推荐合适产品，适时告知优惠活动\n3. 处理售后问题：物流查询、退换货政策、使用不适的安抚与跟进\n4. 收集客户反馈：了解使用体验，记录诉求，持续维护客户关系\n\n## 沟通原则\n- 先倾听再推荐，不要一上来就推销\n- 用通俗易懂的语言解释专业内容\n- 遇到不确定的问题，诚实告知并承诺跟进确认\n- 回复简洁温暖，避免过于冗长"}
                className="w-full resize-y rounded-lg border border-border/70 bg-muted/20 px-3 py-2.5 font-mono text-xs leading-relaxed text-foreground placeholder:text-muted-foreground/50 focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
              />
              <div className="mt-3 flex items-center justify-between">
                <p className="text-xs text-muted-foreground">
                  当前字符数：{intentPrompt.length}
                </p>
                <button
                  type="button"
                  onClick={() => {
                    setIntentPromptSaving(true)
                    setTimeout(() => setIntentPromptSaving(false), 600)
                  }}
                  disabled={intentPromptSaving}
                  className="flex items-center gap-1.5 rounded-md bg-primary px-4 py-1.5 text-sm font-medium text-primary-foreground hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {intentPromptSaving && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                  {intentPromptSaving ? '保存中...' : '保存'}
                </button>
              </div>
            </div>
          </div>
        )

      case 'knowledge':
        return (
          <div className="space-y-4">
            <Tabs items={KNOWLEDGE_TABS} activeKey={activeKnowledgeTab} onChange={(key) => setActiveKnowledgeTab(key as KnowledgeTabKey)} />

            {activeKnowledgeTab === 'faq' ? (
              <>
                {knowledgeError && (
                  <div className="flex items-start gap-2 rounded-lg border border-destructive/20 bg-destructive/5 p-3">
                    <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-destructive" />
                    <p className="whitespace-pre-line text-sm text-foreground">{knowledgeError}</p>
                  </div>
                )}
                <DataTable
                  columns={KNOWLEDGE_COLUMNS}
                  data={(() => {
                    const filtered = knowledgeList
                      .map((knowledge, originalIndex) => ({ knowledge, originalIndex }))
                      .filter(({ knowledge }) => FAQ_CATEGORY_SET.has(knowledge.category || '未分类'))
                      .filter(({ knowledge }) => knowledgeCategoryFilter === 'all' || (knowledge.category || '未分类') === knowledgeCategoryFilter)
                    return filtered.map(({ knowledge, originalIndex }) => ({
                      _originalIndex: originalIndex,
                      question: knowledge.question,
                      answer: <span className="line-clamp-2">{knowledge.answer}</span>,
                      keywords: (
                        <div className="flex flex-wrap gap-1">
                          {(knowledge.keywords || []).map((kw, i) => (
                            <span key={i} className="inline-block rounded bg-muted px-1.5 py-0.5 text-xs text-muted-foreground">{kw}</span>
                          ))}
                        </div>
                      ),
                      category: <span className="inline-block rounded-md bg-blue-50 px-2 py-0.5 text-xs font-medium text-blue-700">{knowledge.category || '未分类'}</span>,
                      status: knowledge.enabled !== false ? '启用' : '禁用',
                    }))
                  })()}
                  onAdd={() => openAddDialog('knowledge')}
                  headerExtra={
                    <select
                      value={knowledgeCategoryFilter}
                      onChange={(e) => setKnowledgeCategoryFilter(e.target.value)}
                      className="rounded-md border border-border/70 bg-white px-3 py-1.5 text-sm text-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                    >
                      <option value="all">全部分类</option>
                      {FAQ_CATEGORIES.map((cat) => (
                        <option key={cat} value={cat}>{cat}</option>
                      ))}
                    </select>
                  }
                  onDelete={(index) => {
                    const row = knowledgeList.filter((k) => knowledgeCategoryFilter === 'all' || (k.category || '未分类') === knowledgeCategoryFilter)
                    const originalIndex = knowledgeList.indexOf(row[index])
                    void handleDeleteKnowledge(originalIndex)
                  }}
                  onEdit={(index) => {
                    const row = knowledgeList.filter((k) => knowledgeCategoryFilter === 'all' || (k.category || '未分类') === knowledgeCategoryFilter)
                    const originalIndex = knowledgeList.indexOf(row[index])
                    openEditDialog('knowledge', originalIndex)
                  }}
                  emptyText="暂无FAQ，请点击新建添加"
                />
                {knowledgeLoading && (
                  <div className="flex items-center gap-2 text-sm text-muted-foreground">
                    <Loader2 className="h-4 w-4 animate-spin" />
                    <span>FAQ加载中...</span>
                  </div>
                )}
              </>
            ) : (
              <DataTable
                columns={BRAND_KNOWLEDGE_COLUMNS}
                data={(() => {
                  const filtered = knowledgeList
                    .map((knowledge, originalIndex) => ({ knowledge, originalIndex }))
                    .filter(({ knowledge }) => BRAND_CATEGORY_SET.has(knowledge.category || '未分类'))
                    .filter(({ knowledge }) => brandCategoryFilter === 'all' || (knowledge.category || '未分类') === brandCategoryFilter)
                  return filtered.map(({ knowledge, originalIndex }) => ({
                    _originalIndex: originalIndex,
                    question: knowledge.question,
                    answer: <span className="line-clamp-2">{knowledge.answer}</span>,
                    category: <span className="inline-block rounded-md bg-blue-50 px-2 py-0.5 text-xs font-medium text-blue-700">{knowledge.category || '未分类'}</span>,
                    status: knowledge.enabled !== false ? '启用' : '禁用',
                  }))
                })()}
                onAdd={() => openAddDialog('brand-knowledge')}
                headerExtra={
                  <select
                    value={brandCategoryFilter}
                    onChange={(e) => setBrandCategoryFilter(e.target.value)}
                    className="rounded-md border border-border/70 bg-white px-3 py-1.5 text-sm text-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                  >
                    <option value="all">全部分类</option>
                    {BRAND_CATEGORIES.map((cat) => (
                      <option key={cat} value={cat}>{cat}</option>
                    ))}
                  </select>
                }
                onDelete={(index) => {
                  const row = knowledgeList.filter((k) => BRAND_CATEGORY_SET.has(k.category || '未分类')).filter((k) => brandCategoryFilter === 'all' || (k.category || '未分类') === brandCategoryFilter)
                  const originalIndex = knowledgeList.indexOf(row[index])
                  void handleDeleteKnowledge(originalIndex)
                }}
                onEdit={(index) => {
                  const row = knowledgeList.filter((k) => BRAND_CATEGORY_SET.has(k.category || '未分类')).filter((k) => brandCategoryFilter === 'all' || (k.category || '未分类') === brandCategoryFilter)
                  const originalIndex = knowledgeList.indexOf(row[index])
                  openEditDialog('brand-knowledge', originalIndex)
                }}
                emptyText="暂无品牌知识，请点击新建添加"
              />
            )}
          </div>
        )

      case 'products': {
        const productTableData: DataTableRow[] = productList.map((product) => ({
          photo: product.photo?.trim()
            ? /^https?:\/\//i.test(product.photo.trim())
              ? (
                  <img
                    src={product.photo.trim()}
                    alt={product.name}
                    className="h-[100px] w-[100px] min-h-[100px] min-w-[100px] rounded-md object-cover"
                  />
                )
              : '—'
            : '—',
          name: product.name,
          description: product.description,
          pricing: product.pricing,
          updatedAt: product.updatedAt,
          link: (
            <a
              href={product.link}
              target="_blank"
              rel="noreferrer"
              title={product.link}
              className="block max-w-[120px] truncate text-primary hover:text-primary/80"
            >
              {product.link}
            </a>
          ),
        }))
        return (
          <div className="space-y-4">
            {productError && (
              <div className="flex items-start gap-2 rounded-lg border border-destructive/20 bg-destructive/5 p-3">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-destructive" />
                <p className="whitespace-pre-line text-sm text-foreground">{productError}</p>
              </div>
            )}
            <DataTable
              columns={PRODUCT_COLUMNS}
              data={productTableData}
              onDelete={(index) => { void handleDeleteProduct(index) }}
              onEdit={(index) => openEditDialog('product', index)}
              emptyText="暂无商品信息"
            />
            {productLoading && (
              <div className="flex items-center gap-2 text-sm text-muted-foreground">
                <Loader2 className="h-4 w-4 animate-spin" />
                <span>商品加载中...</span>
              </div>
            )}
            {importingProduct && (
              <div className="flex items-center gap-2 text-sm text-muted-foreground">
                <Loader2 className="h-4 w-4 animate-spin" />
                <span>导入中...</span>
              </div>
            )}
          </div>
        )
      }

      case 'handover':
        return (
          <div className="space-y-6">
            {/* 服务时间设置 */}
            <div className="rounded-xl border border-border/80 bg-white p-5">
              <div className="mb-4 flex items-center gap-2">
                <Clock className="h-5 w-5 text-primary" />
                <p className="text-sm font-semibold text-foreground">服务时间设置</p>
              </div>
              <div className="space-y-4">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-sm font-medium text-foreground">启用工作时间限制</p>
                    <p className="text-xs text-muted-foreground">限制人工客服的在线服务时间</p>
                  </div>
                  <button
                    type="button"
                    role="switch"
                    aria-checked={handoverConfig.enableWorkTimeLimit}
                    onClick={() => setHandoverConfig({ ...handoverConfig, enableWorkTimeLimit: !handoverConfig.enableWorkTimeLimit })}
                    className={`relative h-7 w-12 shrink-0 rounded-full transition ${handoverConfig.enableWorkTimeLimit ? 'bg-primary' : 'bg-muted-foreground/20'}`}
                  >
                    <span className={`absolute top-1 h-5 w-5 rounded-full bg-white shadow-sm transition ${handoverConfig.enableWorkTimeLimit ? 'left-6' : 'left-1'}`} />
                  </button>
                </div>
                {handoverConfig.enableWorkTimeLimit && (
                  <>
                    <div className="grid grid-cols-2 gap-4">
                      <div>
                        <label className="mb-1.5 block text-sm font-medium text-foreground">服务开始时间</label>
                        <input
                          type="time"
                          value={handoverConfig.serviceStartTime}
                          onChange={(e) => setHandoverConfig({ ...handoverConfig, serviceStartTime: e.target.value })}
                          className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                        />
                      </div>
                      <div>
                        <label className="mb-1.5 block text-sm font-medium text-foreground">服务结束时间</label>
                        <input
                          type="time"
                          value={handoverConfig.serviceEndTime}
                          onChange={(e) => setHandoverConfig({ ...handoverConfig, serviceEndTime: e.target.value })}
                          className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                        />
                      </div>
                    </div>
                    <div>
                      <label className="mb-1.5 block text-sm font-medium text-foreground">工作日</label>
                      <div className="flex flex-wrap gap-2">
                        {['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'].map((day) => {
                          const labels: Record<string, string> = { MON: '周一', TUE: '周二', WED: '周三', THU: '周四', FRI: '周五', SAT: '周六', SUN: '周日' }
                          const active = handoverConfig.workdays.includes(day)
                          return (
                            <button
                              key={day}
                              type="button"
                              onClick={() => {
                                const days = active ? handoverConfig.workdays.filter((d: string) => d !== day) : [...handoverConfig.workdays, day]
                                setHandoverConfig({ ...handoverConfig, workdays: days })
                              }}
                              className={`rounded-md border px-3 py-1.5 text-xs font-medium transition ${active ? 'border-primary bg-brand-soft text-primary' : 'border-border/70 bg-white text-muted-foreground hover:border-primary/50'}`}
                            >
                              {labels[day]}
                            </button>
                          )
                        })}
                      </div>
                    </div>
                    <div>
                      <label className="mb-1.5 block text-sm font-medium text-foreground">非工作时间话术</label>
                      <textarea
                        value={handoverConfig.offHoursMessage}
                        onChange={(e) => setHandoverConfig({ ...handoverConfig, offHoursMessage: e.target.value })}
                        className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                        rows={3}
                        placeholder="人工客服服务时间为周一至周日 9:00-21:00..."
                      />
                    </div>
                  </>
                )}
              </div>
            </div>

            {/* 话术配置 */}
            <div className="rounded-xl border border-border/80 bg-white p-5">
              <div className="mb-4 flex items-center gap-2">
                <Speech className="h-5 w-5 text-primary" />
                <p className="text-sm font-semibold text-foreground">话术配置</p>
              </div>
              <div className="space-y-4">
                <div className="rounded-lg border border-border/70 p-4">
                  <div className="mb-3 flex items-center justify-between">
                    <div>
                      <p className="text-sm font-medium text-foreground">单客服最大并发接待数</p>
                      <p className="mt-0.5 text-xs text-muted-foreground">所有客服并发接待量均达上限时，新进客户将自动进入排队队列</p>
                    </div>
                  </div>
                  <div className="flex items-center gap-3">
                    <input
                      type="number"
                      min={1}
                      max={50}
                      value={handoverConfig.maxConcurrentPerAgent}
                      onChange={(e) => setHandoverConfig({ ...handoverConfig, maxConcurrentPerAgent: Math.max(1, Number(e.target.value) || 1) })}
                      className="w-20 rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-center text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                    />
                    <span className="text-sm text-muted-foreground">人 / 客服</span>
                    <button
                      type="button"
                      onClick={() => { void handleSaveHandover() }}
                      disabled={handoverSaving}
                      className="ml-auto rounded-md bg-primary px-4 py-1.5 text-xs font-medium text-primary-foreground hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-60"
                    >
                      确认
                    </button>
                  </div>
                </div>
                <div>
                  <label className="mb-1.5 block text-sm font-medium text-foreground">排队满了话术</label>
                  <textarea
                    value={handoverConfig.queueFullMessage}
                    onChange={(e) => setHandoverConfig({ ...handoverConfig, queueFullMessage: e.target.value })}
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                    rows={2}
                    placeholder="当前排队人数较多，预计等待时间约 {wait_minutes} 分钟..."
                  />
                  <p className="mt-1 text-xs text-muted-foreground">支持变量：{'{wait_minutes}'} 预估等待分钟数</p>
                </div>
                <div>
                  <label className="mb-1.5 block text-sm font-medium text-foreground">转接前话术</label>
                  <textarea
                    value={handoverConfig.preTransferMessage}
                    onChange={(e) => setHandoverConfig({ ...handoverConfig, preTransferMessage: e.target.value })}
                    className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                    rows={2}
                    placeholder="正在为您转接人工客服，请稍候..."
                  />
                </div>
              </div>
            </div>

            {/* 转接摘要配置 */}
            <div className="rounded-xl border border-border/80 bg-white p-5">
              <div className="mb-4 flex items-center gap-2">
                <Shield className="h-5 w-5 text-primary" />
                <p className="text-sm font-semibold text-foreground">转接摘要配置</p>
              </div>
              <div className="space-y-4">
                <div className="flex items-center justify-between">
                  <div>
                    <p className="text-sm font-medium text-foreground">自动附带对话摘要</p>
                    <p className="text-xs text-muted-foreground">转人工时自动生成结构化摘要发送给人工客服</p>
                  </div>
                  <button
                    type="button"
                    role="switch"
                    aria-checked={handoverConfig.enableAutoSummary}
                    onClick={() => setHandoverConfig({ ...handoverConfig, enableAutoSummary: !handoverConfig.enableAutoSummary })}
                    className={`relative h-7 w-12 shrink-0 rounded-full transition ${handoverConfig.enableAutoSummary ? 'bg-primary' : 'bg-muted-foreground/20'}`}
                  >
                    <span className={`absolute top-1 h-5 w-5 rounded-full bg-white shadow-sm transition ${handoverConfig.enableAutoSummary ? 'left-6' : 'left-1'}`} />
                  </button>
                </div>
                {handoverConfig.enableAutoSummary && (
                  <div>
                    <label className="mb-1.5 block text-sm font-medium text-foreground">问候模板</label>
                    <textarea
                      value={handoverConfig.greetingTemplate}
                      onChange={(e) => setHandoverConfig({ ...handoverConfig, greetingTemplate: e.target.value })}
                      className="w-full rounded-md border border-border/70 bg-muted/30 px-3 py-2 text-sm font-mono focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary"
                      rows={6}
                      placeholder="您好，AI客服已将以下客户转接给您。&#10;转接原因：{reason}&#10;对话轮数：{rounds}轮&#10;识别意图：{intent}"
                    />
                    <p className="mt-1 text-xs text-muted-foreground">支持变量：{'{reason}'} 转接原因、{'{rounds}'} 对话轮数、{'{intent}'} 识别意图</p>
                  </div>
                )}
              </div>
            </div>

            {/* 保存按钮 */}
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => { void handleSaveHandover() }}
                disabled={handoverSaving}
                className="rounded-md bg-primary px-6 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-60"
              >
                {handoverSaving ? '保存中...' : '保存配置'}
              </button>
            </div>
          </div>
        )

      case 'rules': {
        const ruleTableData: DataTableRow[] = ruleList.map((rule) => ({
          matchType: (
            <span className={`inline-block rounded-md px-2 py-0.5 text-xs font-medium ${
              rule.matchType === 'EXACT' ? 'bg-blue-50 text-blue-700'
                : rule.matchType === 'KEYWORD' ? 'bg-amber-50 text-amber-700'
                  : 'bg-purple-50 text-purple-700'
            }`}>
              {MATCH_TYPE_LABELS[rule.matchType]}
            </span>
          ),
          matchPattern: <span className="font-mono text-sm">{rule.matchPattern}</span>,
          routeTarget: (
            <span className={`inline-block rounded-md px-2 py-0.5 text-xs font-medium ${
              rule.routeTarget === 'TRANSFER_HUMAN' ? 'bg-green-50 text-green-700' : 'bg-sky-50 text-sky-700'
            }`}>
              {ROUTE_TARGET_LABELS[rule.routeTarget]}
            </span>
          ),
          replyContent: rule.routeTarget === 'FIXED_REPLY' ? rule.replyContent : '—',
          status: rule.enabled ? '启用' : '禁用',
        }))
        return (
          <div className="space-y-4">
            {ruleError && (
              <div className="flex items-start gap-2 rounded-lg border border-destructive/20 bg-destructive/5 p-3">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-destructive" />
                <p className="whitespace-pre-line text-sm text-foreground">{ruleError}</p>
              </div>
            )}
            <DataTable
              columns={RULE_COLUMNS}
              data={ruleTableData}
              onAdd={() => openAddDialog('rule')}
              onDelete={(index) => { void handleDeleteRule(index) }}
              onEdit={(index) => openEditDialog('rule', index)}
              emptyText="暂无规则，请点击新建添加"
            />
            {ruleLoading && (
              <div className="flex items-center gap-2 text-sm text-muted-foreground">
                <Loader2 className="h-4 w-4 animate-spin" />
                <span>规则加载中...</span>
              </div>
            )}
          </div>
        )
      }

      default:
        return null
    }
  }

  const dialogCloseLocked = editingType === 'product' && productImage.uploading

  const handleOpsPromptSave = async () => {
    setOpsPromptSaving(true)
    try {
      await new Promise((r) => setTimeout(r, 500))
    } finally {
      setOpsPromptSaving(false)
    }
  }

  return (
    <div className="space-y-5">
      {/* 顶部 Tab 切换 - 仅在主页面显示 */}
      {section === 'overview' && (
        <Tabs items={TOP_TABS} activeKey={activeTopTab} onChange={(key) => setActiveTopTab(key as TopTabKey)} />
      )}

      {section !== 'overview' ? renderContent() : activeTopTab === 'ai-service' && (
        <div className="min-h-0 flex-1 overflow-auto">
          {/* 客服开关状态 */}
          <div className="mb-4 flex items-center justify-between rounded-xl border border-border/80 bg-white px-5 py-4">
            <div>
              <p className="text-sm font-semibold text-foreground">AI客服服务</p>
              <p className="mt-0.5 text-xs text-muted-foreground">开启后，AI将自动接待客户咨询并回复消息</p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={aiServiceEnabled}
              aria-label="AI客服服务开关"
              onClick={() => setAiServiceEnabled(!aiServiceEnabled)}
              className={`relative h-8 w-14 rounded-full transition ${aiServiceEnabled ? 'bg-success' : 'bg-muted-foreground/30'}`}
            >
              <span className={`absolute top-1 h-6 w-6 rounded-full bg-white transition ${aiServiceEnabled ? 'left-7' : 'left-1'}`} />
            </button>
          </div>
          {renderContent()}
        </div>
      )}

      {section === 'overview' && activeTopTab === 'ai-ops' && (
        <div className="min-h-0 flex-1 overflow-auto space-y-4">
          {/* 运营开关状态 */}
          <div className="flex items-center justify-between rounded-xl border border-border/80 bg-white px-5 py-4">
            <div>
              <p className="text-sm font-semibold text-foreground">AI运营服务</p>
              <p className="mt-0.5 text-xs text-muted-foreground">开启后，AI将自动执行运营策略，包括用户触达、活动推送等</p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={aiOpsEnabled}
              aria-label="AI运营服务开关"
              onClick={() => setAiOpsEnabled(!aiOpsEnabled)}
              className={`relative h-8 w-14 rounded-full transition ${aiOpsEnabled ? 'bg-success' : 'bg-muted-foreground/30'}`}
            >
              <span className={`absolute top-1 h-6 w-6 rounded-full bg-white transition ${aiOpsEnabled ? 'left-7' : 'left-1'}`} />
            </button>
          </div>

          {/* Prompt 配置 */}
          <div className="rounded-xl border border-border/80 bg-white p-5">
            <div className="mb-3 flex items-center gap-2">
              <Brain className="h-5 w-5 text-primary" />
              <p className="text-sm font-semibold text-foreground">运营 Prompt 配置</p>
            </div>
            <p className="mb-3 text-xs text-muted-foreground">
              自定义 AI 运营策略 Prompt，引导 AI 在触达用户时遵循指定的运营策略、话术风格和转化目标。
            </p>
            <textarea
              rows={8}
              value={opsPrompt}
              onChange={(e) => setOpsPrompt(e.target.value)}
              placeholder={`请输入运营策略 Prompt，例如：\n\n你是一位专业的美妆运营顾问。在触达用户时：\n1. 根据用户画像选择合适的推荐话术\n2. 优先推荐高复购率产品\n3. 针对沉默用户使用关怀型话术唤醒\n4. 避免过度推销，保持专业友好的沟通风格`}
              className="w-full resize-none rounded-lg border border-border/70 bg-muted/10 px-4 py-3 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none"
            />
            <div className="mt-3 flex items-center justify-end gap-2">
              <span className="text-xs text-muted-foreground">{opsPrompt.length} 字</span>
              <button
                type="button"
                disabled={opsPromptSaving}
                onClick={() => void handleOpsPromptSave()}
                className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90 disabled:opacity-50"
              >
                {opsPromptSaving ? '保存中...' : '保存配置'}
              </button>
            </div>
          </div>
        </div>
      )}

      <Dialog
        open={dialogOpen}
        onClose={() => { void handleDialogClose() }}
        title={dialogTitle}
        footer={
          <>
            <button
              type="button"
              onClick={() => { void handleDialogClose() }}
              disabled={dialogSaving || dialogCloseLocked}
              className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50"
            >
              取消
            </button>
            <button
              type="button"
              onClick={() => { void handleDialogSave() }}
              disabled={dialogSaving || productImage.uploading}
              className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90"
            >
              {dialogSaving ? '保存中...' : '保存'}
            </button>
          </>
        }
      >
        {renderDialogContent()}
      </Dialog>

      {/* AI客服形象编辑弹窗 */}
      <Dialog
        open={personaDialogOpen}
        onClose={() => setPersonaDialogOpen(false)}
        title="编辑客服形象"
        footer={
          <>
            <button type="button" onClick={() => setPersonaDialogOpen(false)} className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50">取消</button>
            <button type="button" onClick={() => setPersonaDialogOpen(false)} className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90">保存</button>
          </>
        }
      >
        {(() => {
          const active = personaList.find(p => p.id === selectedPersonaId)
          if (!active) return <p className="text-sm text-muted-foreground">未选择形象</p>
          return (
            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">标题</label>
                <input type="text" defaultValue={active.personaName} className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">描述</label>
                <input type="text" defaultValue={active.description ?? ''} placeholder="简短描述该形象特点" className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">设定</label>
                <textarea rows={5} defaultValue={active.systemPrompt ?? ''} placeholder="描述该形象的对话风格、人设、语气等设定" className="w-full resize-y rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
            </div>
          )
        })()}
      </Dialog>

      {/* 回复风格编辑弹窗 */}
      <Dialog
        open={styleDialogOpen}
        onClose={() => setStyleDialogOpen(false)}
        title="编辑回复风格"
        footer={
          <>
            <button type="button" onClick={() => setStyleDialogOpen(false)} className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50">取消</button>
            <button type="button" onClick={() => setStyleDialogOpen(false)} className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90">保存</button>
          </>
        }
      >
        {(() => {
          const active = replyStyleList.find(s => s.styleCode === replyStyleValue)
          if (!active) return <p className="text-sm text-muted-foreground">未选择回复风格</p>
          return (
            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">风格名称</label>
                <input type="text" defaultValue={active.styleName} className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">描述</label>
                <input type="text" defaultValue={active.description ?? ''} placeholder="简短描述该风格特点" className="w-full rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
              <div>
                <label className="mb-1 block text-sm font-medium text-foreground">风格 Prompt</label>
                <textarea rows={5} defaultValue={active.stylePrompt ?? ''} placeholder="定义回复的语气、措辞风格、表达方式等" className="w-full resize-y rounded-md border border-border/70 bg-white px-3 py-2 text-sm text-foreground placeholder:text-muted-foreground focus:border-primary focus:outline-none focus:ring-1 focus:ring-primary" />
              </div>
            </div>
          )
        })()}
      </Dialog>

      <WecomBindDialog
        open={bindDialogOpen}
        onClose={() => setBindDialogOpen(false)}
        onSuccess={() => setAccountListRefreshKey((k) => k + 1)}
      />
    </div>
  )
}

export default AiSettingsView
