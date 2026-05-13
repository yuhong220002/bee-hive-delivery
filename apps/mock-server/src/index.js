import express from 'express'
import cors from 'cors'
import formidable from 'formidable'
import fs from 'fs'
import * as XLSX from 'xlsx'
import { randomUUID } from 'crypto'
import { WebSocketServer } from 'ws'

const app = express()
const PORT = process.env.PORT || 29000
const DATA_FILE = new URL('../data/store.json', import.meta.url).pathname.replace(/^\/([A-Z]:)/, '$1')

function loadStore() {
  try {
    if (fs.existsSync(DATA_FILE)) {
      const raw = fs.readFileSync(DATA_FILE, 'utf-8')
      return JSON.parse(raw)
    }
  } catch { /* ignore */ }
  return null
}

function saveStore() {
  const dir = new URL('../data', import.meta.url).pathname.replace(/^\/([A-Z]:)/, '$1')
  if (!fs.existsSync(dir)) fs.mkdirSync(dir, { recursive: true })
  fs.writeFileSync(DATA_FILE, JSON.stringify({
    knowledgeItems, aiProducts, routeRules, activities,
    handoverRules, aiAgents, aiReplyStyles, aiToolDefinitions,
    agentToolGrants, apiConfigs,
  }, null, 2), 'utf-8')
}

let saveTimer = null
function scheduleSave() {
  if (saveTimer) return
  saveTimer = setTimeout(() => { saveTimer = null; saveStore() }, 1000)
}

const saved = loadStore()

// ─── Trust nginx proxy ────────────────────────────────────────────────────────
app.set('trust proxy', 1)

// ─── CORS ────────────────────────────────────────────────────────────────────
app.use(cors({
  origin: '*',
  methods: ['GET', 'POST', 'PUT', 'DELETE', 'PATCH', 'OPTIONS'],
  allowedHeaders: ['Content-Type', 'Authorization', 'X-Tenant-Id', 'X-Real-IP'],
  credentials: false,
}))

app.options('*', (_req, res) => {
  res.sendStatus(200)
})

app.use(express.json())

// Auto-persist data on mutating API responses
app.use((req, res, next) => {
  const originalJson = res.json.bind(res)
  res.json = (body) => {
    if (req.method !== 'GET' && req.method !== 'OPTIONS' && req.method !== 'HEAD') {
      if (body?.code === 0) scheduleSave()
    }
    return originalJson(body)
  }
  next()
})

// ─── In-memory stores ────────────────────────────────────────────────────────
const smsStore = {}
const inviteCodes = new Set(['XYAI6K', 'TEST01', 'DEBUG2'])
const users = {} // phone → { password, companyName, name }

// ─── Inbox / Message Management stores ──────────────────────────────────────

// 会话状态枚举
const InboxQueueType = { AI_QUEUE: 'AI_QUEUE', MANUAL_QUEUE: 'MANUAL_QUEUE', BLACKLIST: 'BLACKLIST' }
const InboxServiceMode = { AI: 'AI', MANUAL: 'MANUAL' }
const InboxConversationType = { PRIVATE: 'PRIVATE', GROUP: 'GROUP' }
const ChatMessageDirection = { INBOUND: 'INBOUND', OUTBOUND: 'OUTBOUND' }
const ChatSenderRole = { CUSTOMER: 'CUSTOMER', AI: 'AI', AGENT: 'AGENT', SYSTEM: 'SYSTEM' }
const ChatMessageType = { TEXT: 'TEXT', IMAGE: 'IMAGE', VOICE: 'VOICE', VIDEO: 'VIDEO', LINK: 'LINK', RECALL: 'RECALL', SYSTEM: 'SYSTEM', UNKNOWN: 'UNKNOWN' }
const InboxSendAttemptStatus = { PENDING: 'PENDING', ACCEPTED: 'ACCEPTED', SENT: 'SENT', FAILED: 'FAILED' }

// 客户画像
const customerProfiles = {
  'cust_001': {
    customerKey: 'cust_001',
    name: '李小姐',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Lili',
    phone: '13800138001',
    email: 'lili@example.com',
    source: 'WECOM',
    tags: ['潜在客户', '高意向'],
    createdAt: '2026-01-15T10:00:00Z',
    updatedAt: '2026-04-10T14:30:00Z',
  },
  'cust_002': {
    customerKey: 'cust_002',
    name: '王太太',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Wang',
    phone: '13900139002',
    email: 'wang@example.com',
    source: 'WECOM',
    tags: ['VIP客户', '复购用户'],
    createdAt: '2026-02-01T09:00:00Z',
    updatedAt: '2026-04-09T16:45:00Z',
  },
  'cust_003': {
    customerKey: 'cust_003',
    name: '张女士',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Zhang',
    phone: '13700137003',
    email: 'zhang@example.com',
    source: 'YOUZAN',
    tags: ['新客户'],
    createdAt: '2026-03-20T11:30:00Z',
    updatedAt: '2026-04-08T10:15:00Z',
  },
  'cust_004': {
    customerKey: 'cust_004',
    name: '刘经理',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Liu',
    phone: '13600136004',
    email: 'liujanr@example.com',
    source: 'WECOM',
    tags: ['企业客户', '高价值'],
    createdAt: '2026-01-05T08:00:00Z',
    updatedAt: '2026-04-11T09:00:00Z',
  },
  'cust_005': {
    customerKey: 'cust_005',
    name: '陈小姐',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Chen',
    phone: '13500135005',
    email: 'chen@example.com',
    source: 'YOUZAN',
    tags: ['沉默客户'],
    createdAt: '2025-12-01T14:00:00Z',
    updatedAt: '2026-03-15T17:30:00Z',
  },
}

// 消息数据
const messagesStore = {
  'conv_001': [
    {
      id: 'msg_001_001',
      conversationKey: 'conv_001',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '李小姐',
      messageType: ChatMessageType.TEXT,
      textContent: '请问这款玻尿酸精华液适合敏感肌使用吗？',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000 * 5,
      recalled: false,
    },
    {
      id: 'msg_001_002',
      conversationKey: 'conv_001',
      direction: ChatMessageDirection.OUTBOUND,
      senderRole: ChatSenderRole.AI,
      senderName: '专业顾问小美',
      messageType: ChatMessageType.TEXT,
      textContent: '您好！这款玻尿酸精华液含有低分子透明质酸和泛醇成分，配方温和，特别适合敏感肌使用。建议您在使用前先在耳后做局部测试哦~',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000 * 4.5,
      recalled: false,
    },
    {
      id: 'msg_001_003',
      conversationKey: 'conv_001',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '李小姐',
      messageType: ChatMessageType.TEXT,
      textContent: '好的，那我先买一瓶试试。有什么优惠吗？',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000 * 4,
      recalled: false,
    },
    {
      id: 'msg_001_004',
      conversationKey: 'conv_001',
      direction: ChatMessageDirection.OUTBOUND,
      senderRole: ChatSenderRole.AGENT,
      senderName: '客服小雅',
      messageType: ChatMessageType.TEXT,
      textContent: '您好！目前正值春季护肤季，全场满300减50，还能叠加会员折扣，非常划算哦！我帮您申请了一张专属80元优惠券，点击链接领取：https://beauty.example.com/coupon/abc123',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000 * 3.5,
      recalled: false,
    },
  ],
  'conv_002': [
    {
      id: 'msg_002_001',
      conversationKey: 'conv_002',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '王太太',
      messageType: ChatMessageType.TEXT,
      textContent: '我之前买的面膜用完了，想再买一些',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000 * 2,
      recalled: false,
    },
    {
      id: 'msg_002_002',
      conversationKey: 'conv_002',
      direction: ChatMessageDirection.OUTBOUND,
      senderRole: ChatSenderRole.AI,
      senderName: '专业顾问小美',
      messageType: ChatMessageType.TEXT,
      textContent: '您好王太太！很高兴您喜欢我们的胶原蛋白面膜。您是尊贵的VIP会员，可以享受双倍积分和专属折扣。请问您需要购买几盒呢？',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000 * 1.8,
      recalled: false,
    },
  ],
  'conv_003': [
    {
      id: 'msg_003_001',
      conversationKey: 'conv_003',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '张女士',
      messageType: ChatMessageType.TEXT,
      textContent: '产品收到后包装有破损，怎么处理？',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000 * 1,
      recalled: false,
    },
  ],
  'conv_004': [
    {
      id: 'msg_004_001',
      conversationKey: 'conv_004',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '刘经理',
      messageType: ChatMessageType.TEXT,
      textContent: '我们公司想团购一批护肤品作为员工福利，有优惠吗？',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 7200000,
      recalled: false,
    },
    {
      id: 'msg_004_002',
      conversationKey: 'conv_004',
      direction: ChatMessageDirection.OUTBOUND,
      senderRole: ChatSenderRole.AI,
      senderName: '专业顾问小美',
      messageType: ChatMessageType.TEXT,
      textContent: '您好刘经理！很高兴为您服务。企业团购我们可以提供专属折扣和定制包装服务。请问您大概需要多少数量的产品呢？我帮您做个方案。',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000 * 1.5,
      recalled: false,
    },
    {
      id: 'msg_004_003',
      conversationKey: 'conv_004',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '刘经理',
      messageType: ChatMessageType.TEXT,
      textContent: '大约50份左右，有什么套餐推荐吗？',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 3600000,
      recalled: false,
    },
  ],
  'conv_005': [
    {
      id: 'msg_005_001',
      conversationKey: 'conv_005',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '陈小姐',
      messageType: ChatMessageType.TEXT,
      textContent: 'hello',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 86400000 * 3,
      recalled: false,
    },
    {
      id: 'msg_005_002',
      conversationKey: 'conv_005',
      direction: ChatMessageDirection.OUTBOUND,
      senderRole: ChatSenderRole.AI,
      senderName: '专业顾问小美',
      messageType: ChatMessageType.TEXT,
      textContent: '您好！有什么可以帮您的吗？',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 86400000 * 3 + 60000,
      recalled: false,
    },
    {
      id: 'msg_005_003',
      conversationKey: 'conv_005',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '陈小姐',
      messageType: ChatMessageType.TEXT,
      textContent: '想问问你们的面霜',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 86400000 * 2,
      recalled: false,
    },
    {
      id: 'msg_005_004',
      conversationKey: 'conv_005',
      direction: ChatMessageDirection.OUTBOUND,
      senderRole: ChatSenderRole.AI,
      senderName: '专业顾问小美',
      messageType: ChatMessageType.TEXT,
      textContent: '好的！请问您想了解哪款面霜呢？我们有玻尿酸保湿面霜、视黄醇抗皱面霜等多个系列。',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 86400000 * 2 + 60000,
      recalled: false,
    },
    {
      id: 'msg_005_005',
      conversationKey: 'conv_005',
      direction: ChatMessageDirection.INBOUND,
      senderRole: ChatSenderRole.CUSTOMER,
      senderName: '陈小姐',
      messageType: ChatMessageType.TEXT,
      textContent: '抗皱的多少钱',
      structuredContentJson: null,
      mediaJson: null,
      occurredAt: Date.now() - 86400000,
      recalled: false,
    },
  ],
}

// 会话数据
const conversationsStore = {
  'conv_001': {
    id: 'conv_001',
    conversationKey: 'conv_001',
    customerKey: 'cust_001',
    chatId: 'wecom_001',
    botId: 'bot_001',
    conversationType: InboxConversationType.PRIVATE,
    title: '李小姐',
    subtitle: '玻尿酸精华液咨询',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Lili',
    lastMessageId: 'msg_001_004',
    lastMessageAt: Date.now() - 3600000 * 3.5,
    lastMessagePreview: '您好！目前正值春季护肤季...',
    unreadCount: 0,
    pinned: false,
    serviceMode: InboxServiceMode.AI,
    queueType: InboxQueueType.AI_QUEUE,
    riskFlagsJson: null,
    intentFlagsJson: '["product_inquiry","purchase_intent"]',
    assignedAgentId: null,
    manualTakeoverUntil: null,
  },
  'conv_002': {
    id: 'conv_002',
    conversationKey: 'conv_002',
    customerKey: 'cust_002',
    chatId: 'wecom_002',
    botId: 'bot_001',
    conversationType: InboxConversationType.PRIVATE,
    title: '王太太',
    subtitle: '面膜复购咨询',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Wang',
    lastMessageId: 'msg_002_002',
    lastMessageAt: Date.now() - 3600000 * 1.8,
    lastMessagePreview: '您好王太太！很高兴您喜欢我们的...',
    unreadCount: 1,
    pinned: true,
    serviceMode: InboxServiceMode.AI,
    queueType: InboxQueueType.AI_QUEUE,
    riskFlagsJson: null,
    intentFlagsJson: '["repeat_purchase"]',
    assignedAgentId: null,
    manualTakeoverUntil: null,
  },
  'conv_003': {
    id: 'conv_003',
    conversationKey: 'conv_003',
    customerKey: 'cust_003',
    chatId: 'wecom_003',
    botId: 'bot_001',
    conversationType: InboxConversationType.PRIVATE,
    title: '张女士',
    subtitle: '产品包装问题',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Zhang',
    lastMessageId: 'msg_003_001',
    lastMessageAt: Date.now() - 3600000,
    lastMessagePreview: '产品收到后包装有破损，怎么处理？',
    unreadCount: 1,
    pinned: false,
    serviceMode: InboxServiceMode.MANUAL,
    queueType: InboxQueueType.MANUAL_QUEUE,
    riskFlagsJson: '["complaint"]',
    intentFlagsJson: '["complaint"]',
    assignedAgentId: 'admin',
    manualTakeoverUntil: null,
  },
  'conv_004': {
    id: 'conv_004',
    conversationKey: 'conv_004',
    customerKey: 'cust_004',
    chatId: 'wecom_004',
    botId: 'bot_001',
    conversationType: InboxConversationType.PRIVATE,
    title: '刘经理',
    subtitle: '企业团购咨询',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Liu',
    lastMessageId: 'msg_004_003',
    lastMessageAt: Date.now() - 3600000,
    lastMessagePreview: '大约50份左右，有什么套餐推荐吗？',
    unreadCount: 0,
    pinned: false,
    serviceMode: InboxServiceMode.AI,
    queueType: InboxQueueType.AI_QUEUE,
    riskFlagsJson: null,
    intentFlagsJson: '["high_value_intent"]',
    assignedAgentId: null,
    manualTakeoverUntil: null,
  },
  'conv_005': {
    id: 'conv_005',
    conversationKey: 'conv_005',
    customerKey: 'cust_005',
    chatId: 'wecom_005',
    botId: 'bot_001',
    conversationType: InboxConversationType.PRIVATE,
    title: '陈小姐',
    subtitle: '面霜咨询',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Chen',
    lastMessageId: 'msg_005_005',
    lastMessageAt: Date.now() - 86400000,
    lastMessagePreview: '抗皱的多少钱',
    unreadCount: 0,
    pinned: false,
    serviceMode: InboxServiceMode.AI,
    queueType: InboxQueueType.AI_QUEUE,
    riskFlagsJson: null,
    intentFlagsJson: '["product_inquiry"]',
    assignedAgentId: null,
    manualTakeoverUntil: null,
  },
  'conv_006': {
    id: 'conv_006',
    conversationKey: 'conv_006',
    customerKey: 'cust_006',
    chatId: 'wecom_006',
    botId: 'bot_002',
    conversationType: InboxConversationType.PRIVATE,
    title: '孙女士',
    subtitle: '水光针疗程咨询',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Sun',
    lastMessageId: 'msg_006_002',
    lastMessageAt: Date.now() - 3600000 * 0.5,
    lastMessagePreview: '水光针一个疗程几次？有什么优惠吗？',
    unreadCount: 2,
    pinned: false,
    serviceMode: InboxServiceMode.AI,
    queueType: InboxQueueType.AI_QUEUE,
    riskFlagsJson: null,
    intentFlagsJson: '["product_inquiry","purchase_intent"]',
    assignedAgentId: null,
    manualTakeoverUntil: null,
  },
  'conv_007': {
    id: 'conv_007',
    conversationKey: 'conv_007',
    customerKey: 'cust_007',
    chatId: 'wecom_007',
    botId: 'bot_002',
    conversationType: InboxConversationType.PRIVATE,
    title: '周先生',
    subtitle: '男士护肤咨询',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Zhou',
    lastMessageId: 'msg_007_001',
    lastMessageAt: Date.now() - 3600000 * 2,
    lastMessagePreview: '有适合油性皮肤的洗面奶推荐吗？',
    unreadCount: 1,
    pinned: false,
    serviceMode: InboxServiceMode.AI,
    queueType: InboxQueueType.AI_QUEUE,
    riskFlagsJson: null,
    intentFlagsJson: '["product_inquiry"]',
    assignedAgentId: null,
    manualTakeoverUntil: null,
  },
  'conv_008': {
    id: 'conv_008',
    conversationKey: 'conv_008',
    customerKey: 'cust_008',
    chatId: 'wecom_008',
    botId: 'bot_003',
    conversationType: InboxConversationType.PRIVATE,
    title: '吴姐',
    subtitle: '眼霜过敏反馈',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Wu',
    lastMessageId: 'msg_008_002',
    lastMessageAt: Date.now() - 3600000 * 5,
    lastMessagePreview: '用了之后眼周发红，可以退换吗？',
    unreadCount: 0,
    pinned: false,
    serviceMode: InboxServiceMode.MANUAL,
    queueType: InboxQueueType.MANUAL_QUEUE,
    riskFlagsJson: '["complaint","allergy"]',
    intentFlagsJson: '["complaint"]',
    assignedAgentId: 'admin',
    manualTakeoverUntil: null,
  },
}

// 状态变更日志
const stateLogsStore = {
  'conv_001': [
    { id: 'log_001_001', conversationKey: 'conv_001', previousState: null, newState: 'AI_QUEUE', reason: '新会话分配', operatorId: 'system', createdAt: Date.now() - 3600000 * 5 },
    { id: 'log_001_002', conversationKey: 'conv_001', previousState: 'AI_QUEUE', newState: 'AI_QUEUE', reason: 'AI自动回复', operatorId: 'system', createdAt: Date.now() - 3600000 * 4.5 },
    { id: 'log_001_003', conversationKey: 'conv_001', previousState: 'AI_QUEUE', newState: 'MANUAL_QUEUE', reason: '转人工', operatorId: 'admin', createdAt: Date.now() - 3600000 * 3.8 },
  ],
  'conv_002': [
    { id: 'log_002_001', conversationKey: 'conv_002', previousState: null, newState: 'AI_QUEUE', reason: '新会话分配', operatorId: 'system', createdAt: Date.now() - 3600000 * 2 },
  ],
  'conv_003': [
    { id: 'log_003_001', conversationKey: 'conv_003', previousState: null, newState: 'MANUAL_QUEUE', reason: '新会话分配', operatorId: 'system', createdAt: Date.now() - 3600000 },
    { id: 'log_003_002', conversationKey: 'conv_003', previousState: 'MANUAL_QUEUE', newState: 'MANUAL_QUEUE', reason: '投诉标记', operatorId: 'system', createdAt: Date.now() - 3600000 * 0.9 },
  ],
  'conv_004': [
    { id: 'log_004_001', conversationKey: 'conv_004', previousState: null, newState: 'AI_QUEUE', reason: '新会话分配', operatorId: 'system', createdAt: Date.now() - 7200000 },
  ],
  'conv_005': [
    { id: 'log_005_001', conversationKey: 'conv_005', previousState: null, newState: 'AI_QUEUE', reason: '新会话分配', operatorId: 'system', createdAt: Date.now() - 86400000 * 3 },
    { id: 'log_005_002', conversationKey: 'conv_005', previousState: 'AI_QUEUE', newState: 'AI_QUEUE', reason: '超时未回复', operatorId: 'system', createdAt: Date.now() - 86400000 },
  ],
}

// 发送记录
const sendAttemptsStore = {}

// AI personas
const aiPersonas = [
  {
    id: 'persona_001',
    tenantId: 'tenant_demo',
    personaCode: 'PROFESSIONAL',
    personaName: '专业顾问',
    systemPrompt: '你是一名专业的美容顾问，具有丰富的化妆品知识，能够准确回答客户关于产品成分、功效、使用方法等问题。',
    temperature: 0.7,
    maxTokens: 2000,
    maxHistoryMessages: 20,
    status: 'ENABLED',
    description: '专业严谨的品牌客服形象',
    createdTime: '2024-01-15T10:00:00Z',
    updatedTime: '2024-03-01T10:00:00Z',
  },
  {
    id: 'persona_002',
    tenantId: 'tenant_demo',
    personaCode: 'FRIENDLY',
    personaName: '贴心闺蜜',
    systemPrompt: '你是一位热情友好的美容顾问，像闺蜜一样与客户交流，语气亲切温暖，善于分享护肤心得。',
    temperature: 0.9,
    maxTokens: 1500,
    maxHistoryMessages: 15,
    status: 'ENABLED',
    description: '亲切温暖的闺蜜型客服',
    createdTime: '2024-01-15T10:00:00Z',
    updatedTime: '2024-02-20T10:00:00Z',
  },
  {
    id: 'persona_003',
    tenantId: 'tenant_demo',
    personaCode: 'EFFICIENT',
    personaName: '高效助手',
    systemPrompt: '你是一名高效的客服助手，回复简洁直接，快速解决客户问题，不啰嗦。',
    temperature: 0.5,
    maxTokens: 1000,
    maxHistoryMessages: 10,
    status: 'DISABLED',
    description: '简洁高效的问题解决者',
    createdTime: '2024-01-20T10:00:00Z',
    updatedTime: '2024-01-20T10:00:00Z',
  },
]

// AI products
const aiProducts = saved?.aiProducts ?? [
  {
    id: 'prod_001',
    photoAssetId: null,
    photo: 'https://placehold.co/200x360/e2e8f0/64748b?text=Serum',
    name: '玻尿酸保湿精华液',
    description: '深层补水锁水，含有高浓度透明质酸和烟酰胺成分，适合干燥肌肤使用',
    pricing: '¥299',
    priceRedline: '¥199',
    creator: '管理员',
    updatedAt: '2026-04-01',
    link: 'https://beauty.example.com/product/serum-500ml',
    triggerKeywords: ['保湿', '补水', '精华', '玻尿酸'],
    status: 'ACTIVE',
    source: 'MANUAL',
  },
  {
    id: 'prod_002',
    photoAssetId: null,
    photo: 'https://placehold.co/200x360/e2e8f0/64748b?text=Cleanser',
    name: '控油洁面乳',
    description: '清爽控油配方，深层清洁毛孔，调节肌肤水油平衡',
    pricing: '¥129',
    priceRedline: '¥89',
    creator: '管理员',
    updatedAt: '2026-04-02',
    link: 'https://beauty.example.com/product/cleanser-100g',
    triggerKeywords: ['洁面', '控油', '清洁'],
    status: 'ACTIVE',
    source: 'MANUAL',
  },
  {
    id: 'prod_003',
    photoAssetId: null,
    photo: 'https://placehold.co/200x360/e2e8f0/64748b?text=Mask',
    name: '胶原蛋白面膜套装',
    description: '医美术后可用，含丰富胶原蛋白，密集修护肌肤，提升肌肤弹性',
    pricing: '¥399',
    priceRedline: '¥299',
    creator: '批量导入',
    updatedAt: '2026-03-28',
    link: 'https://beauty.example.com/product/mask-10pcs',
    triggerKeywords: ['面膜', '胶原', '修护'],
    status: 'ACTIVE',
    source: 'IMPORT',
  },
  {
    id: 'prod_004',
    photoAssetId: null,
    photo: 'https://placehold.co/200x360/e2e8f0/64748b?text=Cream',
    name: '视黄醇抗皱面霜',
    description: '含有0.3%视黄醇复合物，有效抗皱淡纹，改善肌肤老化问题',
    pricing: '¥459',
    priceRedline: '¥359',
    creator: '管理员',
    updatedAt: '2026-03-20',
    link: 'https://beauty.example.com/product/cream-50g',
    triggerKeywords: ['抗皱', '视黄醇', '老化'],
    status: 'INACTIVE',
    source: 'MANUAL',
  },
]

// Knowledge base items
const knowledgeItems = saved?.knowledgeItems ?? [
  {
    id: 'kb_001',
    question: '退换货规则是什么',
    answer: '收到商品7天内可申请退换货，商品需保持原包装完好，不影响二次销售。请在订单详情页点击"申请售后"提交退换货申请，客服将在1个工作日内审核处理。',
    keywords: ['退换货', '退货规则', '怎么退货', '退款'],
    category: '售后政策',
    enabled: true,
    createdAt: '2026-03-01',
    updatedAt: '2026-03-01',
  },
  {
    id: 'kb_002',
    question: '如何查看物流信息',
    answer: '您可以在"我的订单"中找到对应订单，点击"查看物流"即可实时跟踪包裹状态。一般情况下，发货后24小时内会有物流更新。',
    keywords: ['物流', '快递', '配送', '发货', '到哪了'],
    category: '配送相关',
    enabled: true,
    createdAt: '2026-03-01',
    updatedAt: '2026-03-05',
  },
  {
    id: 'kb_003',
    question: '支持哪些支付方式',
    answer: '目前支持微信支付、支付宝、银联卡、信用卡以及花呗分期等多种支付方式，您可以在结算页面自由选择。',
    keywords: ['支付', '付款', '花呗', '信用卡', '怎么付钱'],
    category: '购物指南',
    enabled: true,
    createdAt: '2026-03-01',
    updatedAt: '2026-03-10',
  },
  {
    id: 'kb_004',
    question: '如何使用优惠券',
    answer: '在结算页面点击"使用优惠券"，输入或选择已有的优惠券即可抵扣相应金额。请注意优惠券的使用条件和有效期。',
    keywords: ['优惠券', '折扣', '券', '优惠码'],
    category: '购物指南',
    enabled: false,
    createdAt: '2026-03-01',
    updatedAt: '2026-03-15',
  },
  {
    id: 'kb_005',
    question: '配送范围和运费标准',
    answer: '全国大部分地区均可配送，大陆地区满99元免运费，未满99元收取8元运费。偏远地区可能需要额外运费，具体以下单页面显示为准。',
    keywords: ['运费', '包邮', '免运费', '配送范围'],
    category: '配送相关',
    enabled: true,
    createdAt: '2026-03-20',
    updatedAt: '2026-03-20',
  },
  {
    id: 'kb_006',
    question: '品牌创立背景和理念是什么',
    answer: '我们品牌创立于2018年，秉持"自然科技，肌肤之悦"的理念，致力于将天然植物精粹与现代护肤科技相结合，为亚洲女性提供安全、高效、悦享的护肤体验。',
    keywords: ['品牌故事', '创立', '理念', '背景', '品牌介绍'],
    category: '品牌故事',
    enabled: true,
    createdAt: '2026-01-15',
    updatedAt: '2026-04-01',
  },
  {
    id: 'kb_007',
    question: '核心成分玻尿酸的作用原理',
    answer: '我们采用的是小分子玻尿酸（水解透明质酸），分子量小于10kDa，能够渗透至真皮层。具有三重功效：即时补水锁水、促进胶原蛋白合成、修复皮肤屏障。临床测试显示使用4周后皮肤含水量提升42%。',
    keywords: ['玻尿酸', '透明质酸', '成分', '补水', '保湿'],
    category: '产品知识',
    enabled: true,
    createdAt: '2026-02-10',
    updatedAt: '2026-04-05',
  },
  {
    id: 'kb_008',
    question: '烟酰胺系列适合什么肤质',
    answer: '烟酰胺系列适合油性、混合性及暗沉肌肤。烟酰胺浓度控制在3%-5%，既能有效控油、提亮、淡化痘印，又不会刺激皮肤。敏感肌建议先在耳后做局部测试，无不适再全脸使用。',
    keywords: ['烟酰胺', '肤质', '适合', '油皮', '美白', '提亮'],
    category: '产品知识',
    enabled: true,
    createdAt: '2026-02-20',
    updatedAt: '2026-04-10',
  },
  {
    id: 'kb_009',
    question: '新品抗皱面霜的核心卖点',
    answer: '抗皱面霜采用视黄醇+胜肽双重抗老配方。视黄醇促进细胞更新，六胜肽 relax 表情纹。搭配角鲨烷和神经酰胺修护屏障。质地轻盈不油腻，适合25+初抗老人群。临床测试4周细纹减少27%。',
    keywords: ['抗皱', '面霜', '视黄醇', '胜肽', '新品', '抗老'],
    category: '产品知识',
    enabled: true,
    createdAt: '2026-03-15',
    updatedAt: '2026-04-12',
  },
  {
    id: 'kb_010',
    question: '春季焕新活动详情',
    answer: '春季焕新活动时间为4月1日-4月30日。活动内容：全场满199减30，满399减80；指定套装享7折；新用户首单立减50元。会员额外享双倍积分。部分爆款限量供应，售完即止。',
    keywords: ['活动', '春季', '优惠', '满减', '折扣', '焕新'],
    category: '品牌活动',
    enabled: true,
    createdAt: '2026-04-01',
    updatedAt: '2026-04-01',
  },
  {
    id: 'kb_011',
    question: '会员日有哪些专属权益',
    answer: '每月8号为会员日，权益包括：全场商品9折起、限量试用装免费领取、积分兑换倍率提升至3倍、专属客服一对一咨询。黄金会员及以上还可参加新品优先试用活动。',
    keywords: ['会员日', '权益', '会员', '积分', '专属'],
    category: '品牌活动',
    enabled: true,
    createdAt: '2026-03-01',
    updatedAt: '2026-04-08',
  },
]

// Route rules
const routeRules = saved?.routeRules ?? [
  {
    id: 'rule_001',
    matchType: 'EXACT',
    matchPattern: '1',
    routeTarget: 'TRANSFER_HUMAN',
    replyContent: '',
    enabled: true,
    createdAt: '2026-04-01',
    updatedAt: '2026-04-01',
  },
  {
    id: 'rule_002',
    matchType: 'KEYWORD',
    matchPattern: '转人工',
    routeTarget: 'TRANSFER_HUMAN',
    replyContent: '',
    enabled: true,
    createdAt: '2026-04-02',
    updatedAt: '2026-04-02',
  },
  {
    id: 'rule_003',
    matchType: 'REGEX',
    matchPattern: '订单号\\s*[A-Za-z0-9]+',
    routeTarget: 'FIXED_REPLY',
    replyContent: '您好，已收到您的订单信息，正在为您查询中，请稍候。',
    enabled: true,
    createdAt: '2026-04-03',
    updatedAt: '2026-04-03',
  },
]

// Activities
const activities = saved?.activities ?? [
  {
    id: 'act_001',
    name: '春季护肤季',
    description: '全场满300减50，再送精美护肤小样套装',
    link: 'https://beauty.example.com/activity/spring-sale',
    startDate: '2026-03-01',
    endDate: '2026-04-30',
    status: 'ACTIVE',
  },
  {
    id: 'act_002',
    name: '会员日专享',
    description: '会员双倍积分，专属优惠券限时领取',
    link: 'https://beauty.example.com/activity/vip-day',
    createdAt: '2026-03-10',
    updatedAt: '2026-03-10',
  },
  {
    id: 'act_003',
    name: '新品体验官招募',
    description: '免费申领新品试用装，晒图返全额定金',
    link: 'https://beauty.example.com/activity/tester',
    createdAt: '2026-03-15',
    updatedAt: '2026-03-15',
  },
]

// API Configs (甲方数据接口管理)
const apiConfigs = saved?.apiConfigs ?? [
  {
    id: 'apicfg_001',
    name: '用户数据同步',
    sourceCompany: '爱美客',
    baseUrl: 'https://api.imeik.com/v2/users',
    apiKey: 'am••••1234',
    apiSecret: '••••••••',
    syncFrequency: 'DAILY',
    syncTime: '02:00',
    dataTypes: ['用户数据'],
    lastSyncAt: '2026-05-10 02:00:12',
    lastSyncStatus: 'SUCCESS',
    status: 'ACTIVE',
    remark: '每日凌晨同步用户注册与画像数据',
    createdAt: '2026-04-15 10:00:00',
    updatedAt: '2026-05-10 02:00:12',
  },
  {
    id: 'apicfg_002',
    name: '订单数据同步',
    sourceCompany: '爱美客',
    baseUrl: 'https://api.imeik.com/v2/orders',
    apiKey: 'am••••1234',
    apiSecret: '••••••••',
    syncFrequency: 'DAILY',
    syncTime: '02:30',
    dataTypes: ['订单数据'],
    lastSyncAt: '2026-05-10 02:30:45',
    lastSyncStatus: 'SUCCESS',
    status: 'ACTIVE',
    remark: '同步订单、支付及退款数据',
    createdAt: '2026-04-16 09:00:00',
    updatedAt: '2026-05-10 02:30:45',
  },
  {
    id: 'apicfg_003',
    name: '商品库存同步',
    sourceCompany: '爱美客',
    baseUrl: 'https://api.imeik.com/v2/inventory',
    apiKey: 'am••••1234',
    apiSecret: '••••••••',
    syncFrequency: 'DAILY',
    syncTime: '03:00',
    dataTypes: ['商品数据', '库存数据'],
    lastSyncAt: '2026-05-09 03:00:45',
    lastSyncStatus: 'FAILED',
    status: 'ERROR',
    remark: '库存接口偶尔超时，需要关注',
    createdAt: '2026-04-20 14:30:00',
    updatedAt: '2026-05-09 03:00:45',
  },
  {
    id: 'apicfg_004',
    name: '售后工单拉取',
    sourceCompany: '爱美客',
    baseUrl: 'https://api.imeik.com/v1/after-sale',
    apiKey: 'am••••1234',
    apiSecret: '••••••••',
    syncFrequency: 'HOURLY',
    syncTime: '00:00',
    dataTypes: ['售后数据'],
    lastSyncAt: '2026-05-10 09:00:03',
    lastSyncStatus: 'SUCCESS',
    status: 'ACTIVE',
    remark: '每小时同步售后工单，用于AI客服自动回复',
    createdAt: '2026-04-22 09:15:00',
    updatedAt: '2026-05-10 09:00:03',
  },
  {
    id: 'apicfg_005',
    name: '营销活动数据',
    sourceCompany: '爱美客',
    baseUrl: 'https://api.imeik.com/v2/marketing',
    apiKey: 'am••••1234',
    apiSecret: '••••••••',
    syncFrequency: 'DAILY',
    syncTime: '04:00',
    dataTypes: ['营销数据'],
    lastSyncAt: '2026-05-10 04:00:08',
    lastSyncStatus: 'SUCCESS',
    status: 'ACTIVE',
    remark: '同步优惠券、活动等营销数据',
    createdAt: '2026-04-25 16:00:00',
    updatedAt: '2026-05-10 04:00:08',
  },
  {
    id: 'apicfg_006',
    name: '会员积分同步',
    sourceCompany: '爱美客',
    baseUrl: 'https://api.imeik.com/v2/members/points',
    apiKey: 'am••••5678',
    apiSecret: '••••••••',
    syncFrequency: 'MANUAL',
    syncTime: '00:00',
    dataTypes: ['用户数据'],
    lastSyncAt: null,
    lastSyncStatus: null,
    status: 'INACTIVE',
    remark: '尚未启用，等待正式密钥',
    createdAt: '2026-05-01 11:20:00',
    updatedAt: '2026-05-01 11:20:00',
  },
]

// Handover rules (in-memory, client-side persistence in real app)
const handoverRules = saved?.handoverRules ?? {
  enableWorkTimeLimit: true,
  serviceStartTime: '09:00',
  serviceEndTime: '21:00',
  workdays: ['MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT', 'SUN'],
  offHoursMessage: '人工客服服务时间为周一至周日 9:00-21:00，当前不在服务时间内。请您留言，我们将在服务时间内尽快回复。',
  queueFullMessage: '当前排队人数较多，预计等待时间约 {wait_minutes} 分钟，请您耐心等候。',
  maxConcurrentPerAgent: 5,
  preTransferMessage: '正在为您转接人工客服，请稍候...',
  enableAutoSummary: true,
  greetingTemplate: '您好，AI客服已将以下客户转接给您。\n转接原因：{reason}\n对话轮数：{rounds}轮\n识别意图：{intent}\n请查看完整对话记录了解详情。',
}

// Reply style config
const replyStyles = {} // accountId → { personaId, replyStyle }

const MOCK_USERS = [
  { username: 'admin', password: 'admin123', companyName: '演示公司', name: '管理员' },
  { username: '13800138000', password: '123456', companyName: '测试公司', name: '张三' },
]

setInterval(() => {
  const now = Date.now()
  for (const phone of Object.keys(smsStore)) {
    if (smsStore[phone].expiresAt < now) delete smsStore[phone]
  }
}, 30_000)

// ─── 验证码发送 ─────────────────────────────────────────────────────────────
app.post('/api/auth/sms/send', (req, res) => {
  const { phone } = req.body

  if (!phone || !/^1\d{10}$/.test(phone)) {
    return res.status(400).json({ message: '手机号格式不正确' })
  }

  const code = String(Math.floor(1000 + Math.random() * 9000))
  const expiresAt = Date.now() + 5 * 60 * 1000

  smsStore[phone] = { code, expiresAt }

  console.log(`[SMS] 发送验证码 → ${phone}，验证码：${code}`)

  return res.json({
    success: true,
    message: '验证码已发送',
    code, // 开发模式直接返回，方便调试
  })
})

// ─── 验证码校验 ──────────────────────────────────────────────────────────────
const FIXED_SMS_CODE = '123456'

app.post('/api/auth/sms/verify', (req, res) => {
  const { phone, code } = req.body

  if (!phone || !code) {
    return res.status(400).json({ message: '参数不完整' })
  }

  // 固定调试码 8848 两侧通用
  if (code === FIXED_SMS_CODE) {
    console.log(`[SMS VERIFY] ${phone}，使用固定调试码 ${FIXED_SMS_CODE}`)
    return res.json({ success: true, message: '验证通过' })
  }

  const record = smsStore[phone]
  if (!record) {
    return res.status(400).json({ message: '验证码已过期，请重新获取' })
  }
  if (record.expiresAt < Date.now()) {
    delete smsStore[phone]
    return res.status(400).json({ message: '验证码已过期，请重新获取' })
  }
  if (record.code !== code) {
    return res.status(400).json({ message: '验证码不正确' })
  }

  delete smsStore[phone]
  return res.json({ success: true, message: '验证通过' })
})

// ─── 邀请码校验 ─────────────────────────────────────────────────────────────
app.post('/api/auth/invite/verify', (req, res) => {
  const { inviteCode } = req.body

  if (!inviteCode) {
    return res.status(400).json({ message: '邀请码不能为空' })
  }

  if (!inviteCodes.has(inviteCode.toUpperCase())) {
    return res.status(400).json({ message: '邀请码无效，请先添加客服领取' })
  }

  return res.json({ success: true, message: '邀请码正确' })
})

// ─── 用户注册 ────────────────────────────────────────────────────────────────
app.post('/api/auth/register', (req, res) => {
  const { phone, smsCode, password, inviteCode } = req.body

  if (!phone || !/^1\d{10}$/.test(phone)) return res.status(400).json({ message: '手机号格式不正确' })
  if (!password || password.length < 6) return res.status(400).json({ message: '密码至少6位' })
  if (!inviteCode) return res.status(400).json({ message: '邀请码不能为空' })
  if (!inviteCodes.has(inviteCode.toUpperCase())) return res.status(400).json({ message: '邀请码无效' })
  if (!smsCode) return res.status(400).json({ message: '请先获取验证码' })
  if (smsCode !== FIXED_SMS_CODE) return res.status(400).json({ message: '验证码不正确' })
  if (users[phone]) return res.status(409).json({ message: '该手机号已注册' })

  users[phone] = { password }

  console.log(`[REGISTER] 手机：${phone}`)

  return res.json({
    success: true,
    message: '注册成功',
    data: {
      token: `mock-token-${Date.now()}`,
      user: {
        id: `user_${Date.now()}`,
        username: phone,
        nickname: phone,
        role: 'admin',
        roleId: 'role_admin',
        permissions: ['*'],
        tenantId: `tenant_${Date.now()}`,
      },
    },
  })
})

// ─── 登录 ──────────────────────────────────────────────────────────────────
app.post('/api/admin/v1/auth/login', (req, res) => {
  const { username, password } = req.body

  if (!username || !password) {
    return res.status(400).json({ code: 400, message: '参数不完整' })
  }

  // 查找 mock 用户
  const mockUser = MOCK_USERS.find(u => u.username === username && u.password === password)
  if (mockUser) {
    console.log(`[LOGIN] 用户名：${username}，登录成功`)
    return res.json({
      code: 0,
      message: '登录成功',
      data: {
        token: `mock-token-${Date.now()}`,
        user: {
          id: `mock_${username}`,
          username: username,
          nickname: mockUser.name,
          role: 'admin',
          roleId: 'role_admin',
          permissions: ['*'],
          tenantId: `tenant_${Date.now()}`,
        },
      },
    })
  }

  // 查找注册用户
  const phoneUser = Object.values(users).find(u => u.password === password)
  if (phoneUser && username === phoneUser.phone) {
    console.log(`[LOGIN] 手机号：${username}，登录成功`)
    return res.json({
      code: 0,
      message: '登录成功',
      data: {
        token: `mock-token-${Date.now()}`,
        user: {
          id: `user_${username}`,
          username: username,
          nickname: phoneUser.name,
          role: 'admin',
          roleId: 'role_admin',
          permissions: ['*'],
          tenantId: `tenant_${Date.now()}`,
        },
      },
    })
  }

  console.log(`[LOGIN] 用户名：${username}，密码错误`)
  return res.status(401).json({ code: 401, message: '用户名或密码错误' })
})

// ─── AI personas ────────────────────────────────────────────────────────────
app.get('/api/v1/ai/personas', (_req, res) => {
  console.log(`[AI PERSONAS] 获取AI形象列表，当前共 ${aiPersonas.length} 个`)
  res.json({
    code: 0,
    message: 'success',
    data: aiPersonas,
  })
})

app.post('/api/v1/ai/personas', (req, res) => {
  const { personaName, personaCode, systemPrompt, temperature, maxTokens, maxHistoryMessages, description } = req.body
  if (!personaName || !personaCode) {
    return res.status(400).json({ code: 400, message: 'personaName 和 personaCode 不能为空' })
  }
  const newPersona = {
    id: `persona_${Date.now()}`,
    tenantId: 'tenant_demo',
    personaCode,
    personaName,
    systemPrompt: systemPrompt || null,
    temperature: temperature ?? 0.7,
    maxTokens: maxTokens ?? 2000,
    maxHistoryMessages: maxHistoryMessages ?? 20,
    status: 'ENABLED',
    description: description || null,
    createdTime: new Date().toISOString(),
    updatedTime: new Date().toISOString(),
  }
  aiPersonas.push(newPersona)
  console.log(`[AI PERSONA] 创建新形象：${personaName}（${newPersona.id}）`)
  res.status(201).json({ code: 0, message: '创建成功', data: newPersona })
})

app.get('/api/v1/ai/personas/:personaId', (req, res) => {
  const persona = aiPersonas.find(p => p.id === req.params.personaId)
  if (!persona) {
    return res.status(404).json({ code: 404, message: 'AI形象不存在' })
  }
  res.json({ code: 0, message: 'success', data: persona })
})

app.put('/api/v1/ai/personas/:personaId', (req, res) => {
  const idx = aiPersonas.findIndex(p => p.id === req.params.personaId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: 'AI形象不存在' })
  }
  const { personaName, personaCode, systemPrompt, temperature, maxTokens, maxHistoryMessages, description } = req.body
  const updated = {
    ...aiPersonas[idx],
    personaCode: personaCode ?? aiPersonas[idx].personaCode,
    personaName: personaName ?? aiPersonas[idx].personaName,
    systemPrompt: systemPrompt !== undefined ? systemPrompt : aiPersonas[idx].systemPrompt,
    temperature: temperature ?? aiPersonas[idx].temperature,
    maxTokens: maxTokens ?? aiPersonas[idx].maxTokens,
    maxHistoryMessages: maxHistoryMessages ?? aiPersonas[idx].maxHistoryMessages,
    description: description !== undefined ? description : aiPersonas[idx].description,
    updatedTime: new Date().toISOString(),
  }
  aiPersonas[idx] = updated
  console.log(`[AI PERSONA] 更新形象：${updated.personaName}（${updated.id}）`)
  res.json({ code: 0, message: '更新成功', data: updated })
})

app.patch('/api/v1/ai/personas/:personaId/status', (req, res) => {
  const idx = aiPersonas.findIndex(p => p.id === req.params.personaId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: 'AI形象不存在' })
  }
  const { status } = req.body
  if (!['ENABLED', 'DISABLED'].includes(status)) {
    return res.status(400).json({ code: 400, message: '无效的状态值' })
  }
  aiPersonas[idx] = { ...aiPersonas[idx], status, updatedTime: new Date().toISOString() }
  console.log(`[AI PERSONA] 更新状态：${aiPersonas[idx].personaName} → ${status}`)
  res.json({ code: 0, message: '状态更新成功', data: aiPersonas[idx] })
})

// ─── AI agents CRUD ──────────────────────────────────────────────────────────
const aiAgents = saved?.aiAgents ?? [
  { id: 'agent_001', tenantId: 't_001', agentCode: 'DEFAULT', agentName: '默认客服Agent', personaId: 'persona_001', replyStyleId: 'style_001', status: 'ENABLED', description: '标准客服机器人', createdTime: '2026-01-01', updatedTime: '2026-04-01' },
  { id: 'agent_002', tenantId: 't_001', agentCode: 'VIP', agentName: 'VIP客服Agent', personaId: 'persona_002', replyStyleId: 'style_002', status: 'ENABLED', description: 'VIP客户专属', createdTime: '2026-02-01', updatedTime: '2026-04-01' },
]

const agentToolGrants = saved?.agentToolGrants ?? {}

app.get('/api/v1/ai/agents', (_req, res) => {
  res.json({ code: 0, message: 'success', data: aiAgents })
})

app.get('/api/v1/ai/agents/:agentId', (req, res) => {
  const agent = aiAgents.find(a => a.id === req.params.agentId)
  if (!agent) return res.status(404).json({ code: 404, message: 'Agent不存在' })
  res.json({ code: 0, message: 'success', data: agent })
})

app.post('/api/v1/ai/agents', (req, res) => {
  const { agentCode, agentName, personaId, replyStyleId, description } = req.body
  if (!agentCode || !agentName) return res.status(400).json({ code: 400, message: '参数不完整' })
  const newAgent = { id: `agent_${Date.now()}`, tenantId: 't_001', agentCode, agentName, personaId: personaId || null, replyStyleId: replyStyleId || null, status: 'ENABLED', description: description || null, createdTime: new Date().toISOString().split('T')[0], updatedTime: new Date().toISOString().split('T')[0] }
  aiAgents.push(newAgent)
  res.status(201).json({ code: 0, message: '创建成功', data: newAgent })
})

app.put('/api/v1/ai/agents/:agentId', (req, res) => {
  const idx = aiAgents.findIndex(a => a.id === req.params.agentId)
  if (idx === -1) return res.status(404).json({ code: 404, message: 'Agent不存在' })
  Object.assign(aiAgents[idx], req.body, { updatedAt: new Date().toISOString().split('T')[0] })
  res.json({ code: 0, message: '更新成功', data: aiAgents[idx] })
})

app.patch('/api/v1/ai/agents/:agentId/status', (req, res) => {
  const idx = aiAgents.findIndex(a => a.id === req.params.agentId)
  if (idx === -1) return res.status(404).json({ code: 404, message: 'Agent不存在' })
  aiAgents[idx].status = req.body.status || 'ENABLED'
  res.json({ code: 0, message: '状态更新成功', data: aiAgents[idx] })
})

app.get('/api/v1/ai/agents/:agentId/tool-grants', (req, res) => {
  const grants = agentToolGrants[req.params.agentId] || []
  res.json({ code: 0, message: 'success', data: grants })
})

app.put('/api/v1/ai/agents/:agentId/tool-grants', (req, res) => {
  const { grants } = req.body
  agentToolGrants[req.params.agentId] = grants || []
  res.json({ code: 0, message: '更新成功', data: agentToolGrants[req.params.agentId] })
})

app.delete('/api/v1/ai/agents/:agentId/tool-grants/:toolCode', (req, res) => {
  const grants = agentToolGrants[req.params.agentId] || []
  agentToolGrants[req.params.agentId] = grants.filter(g => g.toolCode !== req.params.toolCode)
  res.json({ code: 0, message: '删除成功', data: null })
})

// ─── AI reply styles CRUD ────────────────────────────────────────────────────
const aiReplyStyles = saved?.aiReplyStyles ?? [
  { id: 'style_001', tenantId: 't_001', styleCode: 'professional', styleName: '专业商务', category: 'SYS_PRESET', description: '专业、严谨的回复风格', status: 'ENABLED', createdTime: '2026-01-01', updatedTime: '2026-01-01' },
  { id: 'style_002', tenantId: 't_001', styleCode: 'warm', styleName: '温暖亲切', category: 'SYS_PRESET', description: '温暖、亲切的回复风格', status: 'ENABLED', createdTime: '2026-01-01', updatedTime: '2026-01-01' },
  { id: 'style_003', tenantId: 't_001', styleCode: 'concise', styleName: '简洁高效', category: 'SYS_PRESET', description: '简洁、直接的回复风格', status: 'DISABLED', createdTime: '2026-01-01', updatedTime: '2026-01-01' },
]

app.get('/api/v1/ai/reply-styles', (_req, res) => {
  res.json({ code: 0, message: 'success', data: aiReplyStyles })
})

app.post('/api/v1/ai/reply-styles', (req, res) => {
  const { styleCode, styleName, description } = req.body
  if (!styleCode || !styleName) return res.status(400).json({ code: 400, message: '参数不完整' })
  const newStyle = { id: `style_${Date.now()}`, tenantId: 't_001', styleCode, styleName, category: 'CUSTOM', description: description || null, status: 'ENABLED', createdTime: new Date().toISOString().split('T')[0], updatedTime: new Date().toISOString().split('T')[0] }
  aiReplyStyles.push(newStyle)
  res.status(201).json({ code: 0, message: '创建成功', data: newStyle })
})

app.get('/api/v1/ai/reply-styles/:styleId', (req, res) => {
  const style = aiReplyStyles.find(s => s.id === req.params.styleId)
  if (!style) return res.status(404).json({ code: 404, message: '回复风格不存在' })
  res.json({ code: 0, message: 'success', data: style })
})

app.put('/api/v1/ai/reply-styles/:styleId', (req, res) => {
  const idx = aiReplyStyles.findIndex(s => s.id === req.params.styleId)
  if (idx === -1) return res.status(404).json({ code: 404, message: '回复风格不存在' })
  Object.assign(aiReplyStyles[idx], req.body, { updatedTime: new Date().toISOString().split('T')[0] })
  res.json({ code: 0, message: '更新成功', data: aiReplyStyles[idx] })
})

app.patch('/api/v1/ai/reply-styles/:styleId/status', (req, res) => {
  const idx = aiReplyStyles.findIndex(s => s.id === req.params.styleId)
  if (idx === -1) return res.status(404).json({ code: 404, message: '回复风格不存在' })
  aiReplyStyles[idx].status = req.body.status || 'ENABLED'
  res.json({ code: 0, message: '状态更新成功', data: aiReplyStyles[idx] })
})

// ─── AI tool definitions CRUD ────────────────────────────────────────────────
const aiToolDefinitions = saved?.aiToolDefinitions ?? [
  { id: 'tool_001', tenantId: 't_001', toolCode: 'SEARCH_KNOWLEDGE', toolName: '知识库搜索', riskLevel: 'LOW', sideEffect: false, inputSchema: null, status: 'ENABLED', description: '搜索行业知识库', createdTime: '2026-01-01', updatedTime: '2026-01-01' },
  { id: 'tool_002', tenantId: 't_001', toolCode: 'QUERY_ORDER', toolName: '查询订单', riskLevel: 'MEDIUM', sideEffect: false, inputSchema: null, status: 'ENABLED', description: '查询用户订单信息', createdTime: '2026-01-01', updatedTime: '2026-01-01' },
  { id: 'tool_003', tenantId: 't_001', toolCode: 'SEND_COUPON', toolName: '发放优惠券', riskLevel: 'HIGH', sideEffect: true, inputSchema: null, status: 'DISABLED', description: '向用户发放优惠券', createdTime: '2026-01-01', updatedTime: '2026-01-01' },
]

app.get('/api/v1/ai/tools', (_req, res) => {
  res.json({ code: 0, message: 'success', data: aiToolDefinitions })
})

app.post('/api/v1/ai/tools', (req, res) => {
  const { toolCode, toolName, riskLevel, sideEffect, description } = req.body
  if (!toolCode || !toolName) return res.status(400).json({ code: 400, message: '参数不完整' })
  const newTool = { id: `tool_${Date.now()}`, tenantId: 't_001', toolCode, toolName, riskLevel: riskLevel || 'LOW', sideEffect: !!sideEffect, inputSchema: null, status: 'ENABLED', description: description || null, createdTime: new Date().toISOString().split('T')[0], updatedTime: new Date().toISOString().split('T')[0] }
  aiToolDefinitions.push(newTool)
  res.status(201).json({ code: 0, message: '创建成功', data: newTool })
})

app.patch('/api/v1/ai/tools/:toolCode/status', (req, res) => {
  const idx = aiToolDefinitions.findIndex(t => t.toolCode === req.params.toolCode)
  if (idx === -1) return res.status(404).json({ code: 404, message: '工具不存在' })
  aiToolDefinitions[idx].status = req.body.status || 'ENABLED'
  res.json({ code: 0, message: '状态更新成功', data: aiToolDefinitions[idx] })
})
app.get('/api/admin/v1/ai-products', (req, res) => {
  const { keyword, status } = req.query
  let results = [...aiProducts]
  if (keyword) {
    const kw = keyword.toLowerCase()
    results = results.filter(p =>
      p.name.toLowerCase().includes(kw) ||
      p.description.toLowerCase().includes(kw) ||
      (p.triggerKeywords || []).some(k => k.toLowerCase().includes(kw))
    )
  }
  if (status) {
    results = results.filter(p => p.status === status)
  }
  console.log(`[AI PRODUCTS] 列表查询，共 ${results.length} 条`)
  res.json({ code: 0, message: 'success', data: results })
})

app.get('/api/admin/v1/ai-products/:productId', (req, res) => {
  const product = aiProducts.find(p => p.id === req.params.productId)
  if (!product) {
    return res.status(404).json({ code: 404, message: '商品不存在' })
  }
  res.json({ code: 0, message: 'success', data: product })
})

app.post('/api/admin/v1/ai-products', (req, res) => {
  const { name, description, pricingAmount, priceRedlineAmount, productLink, triggerKeywords } = req.body
  if (!name) {
    return res.status(400).json({ code: 400, message: '商品名称不能为空' })
  }
  const newProduct = {
    id: `prod_${Date.now()}`,
    photoAssetId: null,
    photo: null,
    name,
    description: description || '',
    pricing: pricingAmount ? `¥${Number(pricingAmount).toFixed(0)}` : '¥0',
    priceRedline: priceRedlineAmount ? `¥${Number(priceRedlineAmount).toFixed(0)}` : '¥0',
    creator: '管理员',
    updatedAt: new Date().toISOString().split('T')[0],
    link: productLink || '',
    triggerKeywords: triggerKeywords || [],
    status: 'ACTIVE',
    source: 'MANUAL',
  }
  aiProducts.push(newProduct)
  console.log(`[AI PRODUCT] 创建商品：${name}（${newProduct.id}）`)
  res.status(201).json({ code: 0, message: '创建成功', data: newProduct })
})

app.put('/api/admin/v1/ai-products/:productId', (req, res) => {
  const idx = aiProducts.findIndex(p => p.id === req.params.productId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '商品不存在' })
  }
  const { name, description, pricingAmount, priceRedlineAmount, productLink, triggerKeywords, photoAssetId, imageObjectKey } = req.body
  const updated = {
    ...aiProducts[idx],
    name: name ?? aiProducts[idx].name,
    description: description !== undefined ? description : aiProducts[idx].description,
    pricing: pricingAmount !== undefined ? `¥${Number(pricingAmount).toFixed(0)}` : aiProducts[idx].pricing,
    priceRedline: priceRedlineAmount !== undefined ? `¥${Number(priceRedlineAmount).toFixed(0)}` : aiProducts[idx].priceRedline,
    link: productLink !== undefined ? productLink : aiProducts[idx].link,
    triggerKeywords: triggerKeywords ?? aiProducts[idx].triggerKeywords,
    photoAssetId: photoAssetId !== undefined ? photoAssetId : aiProducts[idx].photoAssetId,
    photo: imageObjectKey ? `https://cdn.example.com/${imageObjectKey}` : aiProducts[idx].photo,
    updatedAt: new Date().toISOString().split('T')[0],
  }
  aiProducts[idx] = updated
  console.log(`[AI PRODUCT] 更新商品：${updated.name}（${updated.id}）`)
  res.json({ code: 0, message: '更新成功', data: updated })
})

app.delete('/api/admin/v1/ai-products/:productId', (req, res) => {
  const idx = aiProducts.findIndex(p => p.id === req.params.productId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '商品不存在' })
  }
  const removed = aiProducts.splice(idx, 1)[0]
  console.log(`[AI PRODUCT] 删除商品：${removed.name}（${removed.id}）`)
  res.json({ code: 0, message: '删除成功', data: null })
})

// ─── AI product image presign ───────────────────────────────────────────────
app.post('/api/admin/v1/ai-products/images/presign', (req, res) => {
  const { filename, contentType, fileSize } = req.body
  if (!filename) {
    return res.status(400).json({ code: 400, message: 'filename 不能为空' })
  }
  const objectKey = `ai-products/${randomUUID()}-${filename}`
  const uploadUrl = `https://cos.mock.example.com/${objectKey}`
  const expireAt = Date.now() + 15 * 60 * 1000
  console.log(`[AI PRODUCT IMAGE] 生成预签名链接：${objectKey}`)
  res.json({
    code: 0,
    message: 'success',
    data: {
      objectKey,
      uploadUrl,
      headers: { 'Content-Type': contentType || 'application/octet-stream' },
      expireAt: Math.floor(expireAt / 1000),
      maxFileSize: fileSize || 5 * 1024 * 1024,
    },
  })
})

// ─── AI products import (correct path) ──────────────────────────────────────
app.post('/api/admin/v1/ai-products/import', async (req, res) => {
  const form = formidable({ maxFileSize: 10 * 1024 * 1024 })
  const [_fields, files] = await form.parse(req)
  const file = files.file?.[0]
  if (!file) return res.status(400).json({ code: 400, message: '未找到上传文件' })

  const buffer = await fs.promises.readFile(file.filepath)
  const workbook = XLSX.read(buffer, { type: 'buffer' })
  const sheet = workbook.Sheets[workbook.SheetNames[0]]
  const rows = XLSX.utils.sheet_to_json(sheet)

  const now = new Date().toISOString().split('T')[0]
  const newItems = []
  const errors = []

  rows.forEach((row, i) => {
    const rowNum = i + 2 // data starts at row 2 (row 1 is header)
    const name = row['商品名称'] || row['name'] || row['商品介绍']
    if (!name) {
      errors.push({ rowNumber: rowNum, field: '商品名称', message: '商品名称不能为空' })
      return
    }
    const item = {
      id: `prod_${Date.now()}_${i}`,
      photoAssetId: null,
      photo: null,
      name,
      description: row['商品介绍'] || row['description'] || '',
      pricing: row['定价'] || row['pricing'] || '¥0',
      priceRedline: row['价格红线'] || row['priceRedline'] || '¥0',
      creator: '批量导入',
      updatedAt: now,
      link: row['商品链接'] || row['link'] || '',
      triggerKeywords: [],
      status: 'ACTIVE',
      source: 'IMPORT',
    }
    newItems.push(item)
    aiProducts.push(item)
  })

  const summary = { totalRows: rows.length, successRows: newItems.length, failedRows: errors.length }
  console.log(`[AI PRODUCTS IMPORT] 共 ${rows.length} 行，成功 ${newItems.length}，失败 ${errors.length}`)
  res.json({
    code: errors.length > 0 ? 400 : 0,
    message: errors.length > 0 ? '部分导入失败' : '导入成功',
    data: { items: newItems, summary, errors },
  })
})

// ─── Knowledge base CRUD ─────────────────────────────────────────────────────
app.get('/api/admin/v1/industry-knowledge', (_req, res) => {
  console.log(`[KNOWLEDGE] 获取知识库列表，当前共 ${knowledgeItems.length} 条`)
  res.json({ code: 0, message: 'success', data: knowledgeItems })
})

app.post('/api/admin/v1/industry-knowledge', (req, res) => {
  const { question, answer, keywords, category, enabled } = req.body
  if (!question || !answer) {
    return res.status(400).json({ code: 400, message: '问题和回答不能为空' })
  }
  const newItem = {
    id: `kb_${Date.now()}`,
    question,
    answer,
    keywords: Array.isArray(keywords) ? keywords : [],
    category: category || '未分类',
    enabled: enabled !== false,
    createdAt: new Date().toISOString().split('T')[0],
    updatedAt: new Date().toISOString().split('T')[0],
  }
  knowledgeItems.push(newItem)
  console.log(`[KNOWLEDGE] 新建条目：${question.substring(0, 20)}...（${newItem.id}）`)
  res.status(201).json({ code: 0, message: '创建成功', data: newItem })
})

app.put('/api/admin/v1/industry-knowledge/:itemId', (req, res) => {
  const idx = knowledgeItems.findIndex(k => k.id === req.params.itemId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '知识库条目不存在' })
  }
  const { question, answer, keywords, category, enabled } = req.body
  const updated = {
    ...knowledgeItems[idx],
    question: question ?? knowledgeItems[idx].question,
    answer: answer ?? knowledgeItems[idx].answer,
    keywords: Array.isArray(keywords) ? keywords : knowledgeItems[idx].keywords,
    category: category !== undefined ? category : knowledgeItems[idx].category,
    enabled: enabled !== undefined ? enabled : knowledgeItems[idx].enabled,
    updatedAt: new Date().toISOString().split('T')[0],
  }
  knowledgeItems[idx] = updated
  console.log(`[KNOWLEDGE] 更新条目：${updated.question.substring(0, 20)}...`)
  res.json({ code: 0, message: '更新成功', data: updated })
})

app.delete('/api/admin/v1/industry-knowledge/:itemId', (req, res) => {
  const idx = knowledgeItems.findIndex(k => k.id === req.params.itemId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '知识库条目不存在' })
  }
  const removed = knowledgeItems.splice(idx, 1)[0]
  console.log(`[KNOWLEDGE] 删除条目：${removed.question.substring(0, 20)}...`)
  res.json({ code: 0, message: '删除成功', data: null })
})

// ─── Activities CRUD ─────────────────────────────────────────────────────────
app.get('/api/admin/v1/activities', (_req, res) => {
  res.json({ code: 0, message: 'success', data: activities })
})

app.post('/api/admin/v1/activities', (req, res) => {
  const { name, description, link } = req.body
  if (!name) {
    return res.status(400).json({ code: 400, message: '活动名称不能为空' })
  }
  const newAct = {
    id: `act_${Date.now()}`,
    name,
    description: description || '',
    link: link || '',
    createdAt: new Date().toISOString().split('T')[0],
    updatedAt: new Date().toISOString().split('T')[0],
  }
  activities.push(newAct)
  res.status(201).json({ code: 0, message: '创建成功', data: newAct })
})

app.put('/api/admin/v1/activities/:activityId', (req, res) => {
  const idx = activities.findIndex(a => a.id === req.params.activityId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '活动不存在' })
  }
  const { name, description, link } = req.body
  activities[idx] = {
    ...activities[idx],
    name: name ?? activities[idx].name,
    description: description !== undefined ? description : activities[idx].description,
    link: link !== undefined ? link : activities[idx].link,
    updatedAt: new Date().toISOString().split('T')[0],
  }
  res.json({ code: 0, message: '更新成功', data: activities[idx] })
})

app.delete('/api/admin/v1/activities/:activityId', (req, res) => {
  const idx = activities.findIndex(a => a.id === req.params.activityId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '活动不存在' })
  }
  activities.splice(idx, 1)
  res.json({ code: 0, message: '删除成功', data: null })
})

// ─── Handover rules ──────────────────────────────────────────────────────────
app.get('/api/admin/v1/ai/handover-rules', (_req, res) => {
  res.json({ code: 0, message: 'success', data: handoverRules })
})

app.put('/api/admin/v1/ai/handover-rules', (req, res) => {
  const { explicitRequest, complaintIntent, nightPriority, minResponseDelay, maxSessionRound } = req.body
  Object.assign(handoverRules, {
    ...(explicitRequest !== undefined && { explicitRequest }),
    ...(complaintIntent !== undefined && { complaintIntent }),
    ...(nightPriority !== undefined && { nightPriority }),
    ...(minResponseDelay !== undefined && { minResponseDelay }),
    ...(maxSessionRound !== undefined && { maxSessionRound }),
  })
  console.log('[HANDOVER] 规则已更新', handoverRules)
  res.json({ code: 0, message: '更新成功', data: handoverRules })
})

// ─── Route rules ──────────────────────────────────────────────────────────────
app.get('/api/admin/v1/route-rules', (_req, res) => {
  res.json({ code: 0, message: 'success', data: routeRules })
})

app.post('/api/admin/v1/route-rules', (req, res) => {
  const { matchType, matchPattern, routeTarget, replyContent, enabled } = req.body
  if (!matchType || !matchPattern || !routeTarget) {
    return res.status(400).json({ code: 400, message: '匹配方式、匹配内容和路由目标不能为空' })
  }
  const newRule = {
    id: `rule_${Date.now()}`,
    matchType,
    matchPattern,
    routeTarget,
    replyContent: replyContent || '',
    enabled: enabled !== false,
    createdAt: new Date().toISOString().split('T')[0],
    updatedAt: new Date().toISOString().split('T')[0],
  }
  routeRules.push(newRule)
  res.status(201).json({ code: 0, message: '创建成功', data: newRule })
})

app.put('/api/admin/v1/route-rules/:ruleId', (req, res) => {
  const idx = routeRules.findIndex(r => r.id === req.params.ruleId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '规则不存在' })
  }
  const { matchType, matchPattern, routeTarget, replyContent, enabled } = req.body
  routeRules[idx] = {
    ...routeRules[idx],
    ...(matchType !== undefined && { matchType }),
    ...(matchPattern !== undefined && { matchPattern }),
    ...(routeTarget !== undefined && { routeTarget }),
    ...(replyContent !== undefined && { replyContent }),
    ...(enabled !== undefined && { enabled }),
    updatedAt: new Date().toISOString().split('T')[0],
  }
  res.json({ code: 0, message: '更新成功', data: routeRules[idx] })
})

app.delete('/api/admin/v1/route-rules/:ruleId', (req, res) => {
  const idx = routeRules.findIndex(r => r.id === req.params.ruleId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '规则不存在' })
  }
  routeRules.splice(idx, 1)
  res.json({ code: 0, message: '删除成功', data: null })
})

// ─── API Configs (甲方数据接口管理) ───────────────────────────────────────────
app.get('/api/admin/v1/api-configs', (_req, res) => {
  res.json({ code: 0, message: 'success', data: apiConfigs })
})

app.post('/api/admin/v1/api-configs', (req, res) => {
  const { name, sourceCompany, baseUrl, apiKey, apiSecret, syncFrequency, syncTime, dataTypes, status, remark } = req.body
  if (!name || !sourceCompany || !baseUrl) {
    return res.status(400).json({ code: 400, message: '接口名称、甲方公司和接口地址不能为空' })
  }
  const now = new Date().toISOString().replace('T', ' ').split('.')[0]
  const newCfg = {
    id: `apicfg_${Date.now()}`,
    name,
    sourceCompany,
    baseUrl,
    apiKey: apiKey || '',
    apiSecret: apiSecret || '',
    syncFrequency: syncFrequency || 'DAILY',
    syncTime: syncTime || '02:00',
    dataTypes: Array.isArray(dataTypes) ? dataTypes : [],
    lastSyncAt: null,
    lastSyncStatus: null,
    status: status || 'ACTIVE',
    remark: remark || '',
    createdAt: now,
    updatedAt: now,
  }
  apiConfigs.push(newCfg)
  res.status(201).json({ code: 0, message: '创建成功', data: newCfg })
})

app.put('/api/admin/v1/api-configs/:cfgId', (req, res) => {
  const idx = apiConfigs.findIndex(c => c.id === req.params.cfgId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '接口配置不存在' })
  }
  const { name, sourceCompany, baseUrl, apiKey, apiSecret, syncFrequency, syncTime, dataTypes, status, remark } = req.body
  const now = new Date().toISOString().replace('T', ' ').split('.')[0]
  apiConfigs[idx] = {
    ...apiConfigs[idx],
    ...(name !== undefined && { name }),
    ...(sourceCompany !== undefined && { sourceCompany }),
    ...(baseUrl !== undefined && { baseUrl }),
    ...(apiKey !== undefined && { apiKey }),
    ...(apiSecret !== undefined && { apiSecret }),
    ...(syncFrequency !== undefined && { syncFrequency }),
    ...(syncTime !== undefined && { syncTime }),
    ...(dataTypes !== undefined && { dataTypes }),
    ...(status !== undefined && { status }),
    ...(remark !== undefined && { remark }),
    updatedAt: now,
  }
  res.json({ code: 0, message: '更新成功', data: apiConfigs[idx] })
})

app.delete('/api/admin/v1/api-configs/:cfgId', (req, res) => {
  const idx = apiConfigs.findIndex(c => c.id === req.params.cfgId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '接口配置不存在' })
  }
  apiConfigs.splice(idx, 1)
  res.json({ code: 0, message: '删除成功', data: null })
})

app.post('/api/admin/v1/api-configs/:cfgId/test', (req, res) => {
  const cfg = apiConfigs.find(c => c.id === req.params.cfgId)
  if (!cfg) {
    return res.status(404).json({ code: 404, message: '接口配置不存在' })
  }
  const latency = Math.floor(Math.random() * 300) + 50
  setTimeout(() => {
    res.json({ code: 0, message: 'success', data: { success: true, message: `连接 ${cfg.name} 成功`, latencyMs: latency } })
  }, latency)
})

app.post('/api/admin/v1/api-configs/:cfgId/sync', (req, res) => {
  const idx = apiConfigs.findIndex(c => c.id === req.params.cfgId)
  if (idx === -1) {
    return res.status(404).json({ code: 404, message: '接口配置不存在' })
  }
  const now = new Date().toISOString().replace('T', ' ').split('.')[0]
  apiConfigs[idx].lastSyncAt = now
  apiConfigs[idx].lastSyncStatus = 'SUCCESS'
  apiConfigs[idx].updatedAt = now
  res.json({ code: 0, message: 'success', data: { success: true, message: `已触发 ${apiConfigs[idx].name} 同步` } })
})

app.get('/api/admin/v1/wecom/config/:accountId', (req, res) => {
  const config = replyStyles[req.params.accountId] || { personaId: null, replyStyle: 'business' }
  res.json({ code: 0, message: 'success', data: config })
})

app.put('/api/admin/v1/wecom/config/:accountId', (req, res) => {
  const { personaId, replyStyle } = req.body
  const accountId = req.params.accountId
  replyStyles[accountId] = {
    personaId: personaId !== undefined ? personaId : replyStyles[accountId]?.personaId,
    replyStyle: replyStyle || replyStyles[accountId]?.replyStyle || 'business',
  }
  console.log(`[WECOM CONFIG] 账号 ${accountId} 配置已更新：`, replyStyles[accountId])
  res.json({ code: 0, message: '更新成功', data: { success: true } })
})

// ─── 知识库导入 ─────────────────────────────────────────────────────────────
app.post('/api/admin/v1/industry-knowledge/import', async (req, res) => {
  const form = formidable({ maxFileSize: 10 * 1024 * 1024 })
  const [_fields, files] = await form.parse(req)
  const file = files.file?.[0]
  if (!file) return res.status(400).json({ code: 400, message: '未找到上传文件' })

  const filename = file.originalFilename || 'unknown'
  const buffer = await fs.promises.readFile(file.filepath)
  const workbook = XLSX.read(buffer, { type: 'buffer' })
  const sheet = workbook.Sheets[workbook.SheetNames[0]]
  const data = XLSX.utils.sheet_to_json(sheet)

  console.log(`[KNOWLEDGE IMPORT] 文件：${filename}，共 ${data.length} 条记录`)
  res.json({ code: 0, message: '导入成功', data })
})

// ─── 商品导入 ────────────────────────────────────────────────────────────────
app.post('/api/admin/v1/products/import', async (req, res) => {
  const form = formidable({ maxFileSize: 10 * 1024 * 1024 })
  const [_fields, files] = await form.parse(req)
  const file = files.file?.[0]
  if (!file) return res.status(400).json({ code: 400, message: '未找到上传文件' })

  const filename = file.originalFilename || 'unknown'
  const buffer = await fs.promises.readFile(file.filepath)
  const workbook = XLSX.read(buffer, { type: 'buffer' })
  const sheet = workbook.Sheets[workbook.SheetNames[0]]
  const rows = XLSX.utils.sheet_to_json(sheet)

  const now = new Date().toISOString().split('T')[0]
  const enriched = rows.map((item) => ({ ...item, creator: '批量导入', updatedAt: now }))

  console.log(`[PRODUCTS IMPORT] 文件：${filename}，共 ${enriched.length} 条记录`)
  res.json({ code: 0, message: '导入成功', data: enriched })
})

// ─── 健康检查 ────────────────────────────────────────────────────────────────
app.get('/health', (_req, res) => {
  res.json({ status: 'ok', timestamp: new Date().toISOString() })
})

// ─── 企业微信账号管理 ────────────────────────────────────────────────────────

// 模拟企业微信账号数据
const wechatAccounts = [
  {
    id: '69b049aa0b43a2aad10288cd',
    name: '韩怡莉',
    avatar: '',
    alias: 'beauty_angel',
    accountId: 'bot_001',
    onlineStatus: 'online',
    managedAccount: {
      name: 'hanyiliu',
      userId: '1688858231731944',
    },
    boundAt: '2024-03-15T10:30:00Z',
    lastActiveAt: '2026-04-09T14:22:00Z',
  },
  {
    id: '7a2f58bb1c54b3bce21399de',
    name: '赵心怡',
    avatar: '',
    alias: 'skin_care_zhao',
    accountId: 'bot_002',
    onlineStatus: 'online',
    managedAccount: {
      name: 'zhaoxinyi',
      userId: '1688858231731945',
    },
    boundAt: '2024-06-20T08:15:00Z',
    lastActiveAt: '2026-04-10T09:30:00Z',
  },
  {
    id: '8b3e69cc2d65c4cdf32400ef',
    name: '林小曼',
    avatar: '',
    alias: 'beauty_lin',
    accountId: 'bot_003',
    onlineStatus: 'offline',
    managedAccount: {
      name: 'linxiaoman',
      userId: '1688858231731946',
    },
    boundAt: '2025-01-08T14:00:00Z',
    lastActiveAt: '2026-03-28T16:45:00Z',
  },
]

// 获取企业微信账号列表
app.get("/api/admin/v1/wecom/accounts", (_req, res) => {
  // 模拟随机失败（开发阶段可注释掉）
  // if (Math.random() < 0.3) {
  //   return res.status(500).json({ code: 500, message: '服务暂不可用，请稍后重试' })
  // }

  console.log(`[WECHAT] 获取账号列表，当前共 ${wechatAccounts.length} 个账号`);
  res.json({
    code: 0,
    message: "success",
    data: wechatAccounts,
  });
});

// 绑定企业微信账号
app.post("/api/admin/v1/wecom/bind", (req, res) => {
  // 模拟随机失败
  // if (Math.random() < 0.3) {
  //   return res.status(500).json({ code: 500, message: '绑定失败，请稍后重试' })
  // }

  const { code } = req.body;

  if (!code) {
    return res.status(400).json({ code: 400, message: "授权码不能为空" });
  }

  // 模拟创建新账号
  const newAccount = {
    id: `${Date.now().toString(16)}${Math.floor(Math.random() * 0xffffff).toString(16).padStart(6, '0')}`,
    name: `新账号_${Math.floor(Math.random() * 1000)}`,
    avatar: "",
    alias: "",
    onlineStatus: "offline",
    boundAt: new Date().toISOString(),
    lastActiveAt: null,
  };

  wechatAccounts.push(newAccount);

  console.log(`[WECHAT] 绑定新账号：${newAccount.name}（${newAccount.id}）`);

  res.json({
    code: 0,
    message: "绑定成功",
    data: {
      success: true,
      account: newAccount,
    },
  });
});

// 解绑企业微信账号
app.post('/api/admin/v1/wechat/unbind', (req, res) => {
  // 模拟随机失败
  // if (Math.random() < 0.3) {
  //   return res.status(500).json({ code: 500, message: '解绑失败，请稍后重试' })
  // }

  const { accountId } = req.body

  if (!accountId) {
    return res.status(400).json({ code: 400, message: '账号ID不能为空' })
  }

  const index = wechatAccounts.findIndex(a => a.id === accountId)
  if (index === -1) {
    return res.status(404).json({ code: 404, message: '账号不存在' })
  }

  const removed = wechatAccounts.splice(index, 1)[0]

  console.log(`[WECHAT] 解绑账号：${removed.name}（${removed.id}）`)

  res.json({
    code: 0,
    message: '解绑成功',
    data: {
      success: true,
    },
  })
})

// ─── 使用统计 ────────────────────────────────────────────────────────────────

// 生成日期范围内的每日数据
function generateDailyStats(startDate, endDate) {
  const stats = []
  const start = new Date(startDate)
  const end = new Date(endDate)

  for (let d = new Date(end); d.getTime() >= start.getTime(); d.setDate(d.getDate() - 1)) {
    const dateStr = d.toISOString().split('T')[0]
    stats.push({
      date: dateStr,
      users: Math.floor(Math.random() * 150) + 100,
      messages: Math.floor(Math.random() * 2000) + 500,
    })
  }
  return stats
}

const allDailyStats = generateDailyStats('2026-03-01', '2026-04-10')

// 获取使用统计汇总
app.get('/api/admin/v1/usage/stats', (_req, res) => {
  const today = new Date().toISOString().split('T')[0]
  const todayStat = allDailyStats.find(s => s.date === today) || { users: 0, messages: 0 }

  const monthStart = today.substring(0, 7) + '-01'
  const monthStats = allDailyStats.filter(s => s.date >= monthStart)
  const monthMessages = monthStats.reduce((sum, s) => sum + s.messages, 0)

  res.json({
    code: 0,
    message: 'success',
    data: {
      todayMessages: { used: todayStat.messages, limit: 2000 },
      monthMessages: { used: monthMessages, limit: 50000 },
      avgMessages: Math.round(monthMessages / (monthStats.length || 1)),
    },
  })
})

// 获取每日明细（分页）
app.get('/api/admin/v1/usage/daily', (req, res) => {
  const page = parseInt(req.query.page) || 1
  const pageSize = parseInt(req.query.pageSize) || 7
  const startIndex = (page - 1) * pageSize
  const endIndex = startIndex + pageSize

  const total = allDailyStats.length
  const data = allDailyStats.slice(startIndex, endIndex)

  res.json({
    code: 0,
    message: 'success',
    data: {
      list: data,
      total,
      page,
      pageSize,
      totalPages: Math.ceil(total / pageSize),
    },
  })
})

// ─── 消息管理 / 会话列表 ───────────────────────────────────────────────────────
app.get('/api/v1/inbox/conversations', (req, res) => {
  const { page = 0, size = 20, queueType, serviceMode, intentFlagged, riskFlagged, keyword } = req.query

  let results = Object.values(conversationsStore)

  // 过滤条件
  if (queueType) {
    results = results.filter(c => c.queueType === queueType)
  }
  if (serviceMode) {
    results = results.filter(c => c.serviceMode === serviceMode)
  }
  if (intentFlagged !== undefined) {
    results = results.filter(c => intentFlagged === 'true' ? c.intentFlagsJson !== null : c.intentFlagsJson === null)
  }
  if (riskFlagged !== undefined) {
    results = results.filter(c => riskFlagged === 'true' ? c.riskFlagsJson !== null : c.riskFlagsJson === null)
  }
  if (keyword) {
    const kw = keyword.toLowerCase()
    results = results.filter(c =>
      c.title.toLowerCase().includes(kw) ||
      c.subtitle.toLowerCase().includes(kw) ||
      (c.lastMessagePreview && c.lastMessagePreview.toLowerCase().includes(kw))
    )
  }

  // 排序：置顶优先，然后按最后消息时间倒序
  results.sort((a, b) => {
    if (a.pinned !== b.pinned) return b.pinned ? 1 : -1
    return (b.lastMessageAt || 0) - (a.lastMessageAt || 0)
  })

  const total = results.length
  const startIndex = parseInt(page) * parseInt(size)
  const endIndex = startIndex + parseInt(size)
  const items = results.slice(startIndex, endIndex)

  console.log(`[INBOX] 获取会话列表，当前共 ${total} 个会话`)

  res.json({
    code: 0,
    message: 'success',
    data: {
      content: items,
      page: parseInt(page),
      size: parseInt(size),
      totalElements: total,
      totalPages: Math.ceil(total / parseInt(size)),
    },
  })
})

// ─── 消息管理 / 会话详情 ───────────────────────────────────────────────────────
app.get('/api/v1/inbox/conversations/:conversationKey', (req, res) => {
  const { conversationKey } = req.params
  const conversation = conversationsStore[conversationKey]

  if (!conversation) {
    return res.status(404).json({ code: 404, message: '会话不存在' })
  }

  res.json({ code: 0, message: 'success', data: conversation })
})

// ─── 消息管理 / 消息列表 ───────────────────────────────────────────────────────
app.get('/api/v1/inbox/conversations/:conversationKey/messages', (req, res) => {
  const { conversationKey } = req.params
  const { page = 0, size = 20 } = req.query

  const messages = messagesStore[conversationKey] || []

  // 排序：按时间正序
  messages.sort((a, b) => (a.occurredAt || 0) - (b.occurredAt || 0))

  const total = messages.length
  const startIndex = parseInt(page) * parseInt(size)
  const endIndex = startIndex + parseInt(size)
  const items = messages.slice(startIndex, endIndex)
  const hasMore = endIndex < total

  console.log(`[INBOX] 获取消息列表，conversation=${conversationKey}，共 ${total} 条`)

  res.json({
    code: 0,
    message: 'success',
    data: { items, hasMore },
  })
})

// ─── 消息管理 / 发送消息 ───────────────────────────────────────────────────────
app.post('/api/v1/inbox/conversations/:conversationKey/messages', (req, res) => {
  const { conversationKey } = req.params
  const idempotencyKey = req.headers['idempotency-key']
  const { text } = req.body

  if (!text || text.trim() === '') {
    return res.status(400).json({ code: 400, message: '发送内容不能为空' })
  }
  if (!idempotencyKey) {
    return res.status(400).json({ code: 400, message: 'Idempotency-Key 不能为空' })
  }

  const conversation = conversationsStore[conversationKey]
  if (!conversation) {
    return res.status(404).json({ code: 404, message: '会话不存在' })
  }

  // 检查幂等性
  const existingAttempt = Object.values(sendAttemptsStore).find(
    a => a.conversationKey === conversationKey && a.idempotencyKey === idempotencyKey
  )
  if (existingAttempt) {
    console.log(`[INBOX] 消息已发送（幂等），conversation=${conversationKey}, key=${idempotencyKey}`)
    return res.json({
      code: 0,
      message: '消息发送成功',
      data: existingAttempt,
    })
  }

  const now = Date.now()
  const attemptId = `attempt_${now}_${Math.random().toString(36).substring(2, 8)}`
  const messageId = `msg_${now}`

  const newMessage = {
    id: messageId,
    conversationKey,
    direction: ChatMessageDirection.OUTBOUND,
    senderRole: ChatSenderRole.AGENT,
    senderName: '客服小雅',
    messageType: ChatMessageType.TEXT,
    textContent: text,
    structuredContentJson: null,
    mediaJson: null,
    occurredAt: now,
    recalled: false,
  }

  if (!messagesStore[conversationKey]) {
    messagesStore[conversationKey] = []
  }
  messagesStore[conversationKey].push(newMessage)

  const sendAttempt = {
    attemptId,
    conversationKey,
    idempotencyKey,
    status: InboxSendAttemptStatus.SENT,
    providerRequestId: `req_${now}`,
    providerMessageId: `wecom_msg_${now}`,
    chatMessageId: messageId,
    failureCode: null,
    failureMessage: null,
    acceptedAt: now,
    sentAt: now,
  }

  sendAttemptsStore[attemptId] = sendAttempt

  // 更新会话最后消息
  conversation.lastMessageId = messageId
  conversation.lastMessageAt = now
  conversation.lastMessagePreview = text.length > 50 ? text.substring(0, 50) + '...' : text
  conversation.unreadCount = 0

  console.log(`[INBOX] 发送消息，conversation=${conversationKey}，messageId=${messageId}`)

  res.json({
    code: 0,
    message: '消息发送成功',
    data: sendAttempt,
  })
})

// ─── 消息管理 / 客户画像 ───────────────────────────────────────────────────────
app.get('/api/v1/inbox/conversations/:conversationKey/customer-profile', (req, res) => {
  const { conversationKey } = req.params
  const conversation = conversationsStore[conversationKey]

  if (!conversation) {
    return res.status(404).json({ code: 404, message: '会话不存在' })
  }

  const profile = customerProfiles[conversation.customerKey]
  if (!profile) {
    return res.status(404).json({ code: 404, message: '客户画像不存在' })
  }

  res.json({ code: 0, message: 'success', data: profile })
})

// ─── 消息管理 / 状态变更日志 ───────────────────────────────────────────────────
app.get('/api/v1/inbox/conversations/:conversationKey/state-logs', (req, res) => {
  const { conversationKey } = req.params
  const logs = stateLogsStore[conversationKey] || []

  logs.sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))

  res.json({ code: 0, message: 'success', data: logs })
})

// ─── 消息管理 / 标记已读 ───────────────────────────────────────────────────────
app.patch('/api/v1/inbox/conversations/:conversationKey/read', (req, res) => {
  const { conversationKey } = req.params
  const conversation = conversationsStore[conversationKey]

  if (!conversation) {
    return res.status(404).json({ code: 404, message: '会话不存在' })
  }

  conversation.unreadCount = 0
  console.log(`[INBOX] 标记已读，conversation=${conversationKey}`)

  res.json({ code: 0, message: '未读已清零', data: conversation })
})

// ─── 消息管理 / 接管会话 ───────────────────────────────────────────────────────
app.patch('/api/v1/inbox/conversations/:conversationKey/takeover', (req, res) => {
  const { conversationKey } = req.params
  const { manualTakeoverUntil, reason } = req.body || {}
  const conversation = conversationsStore[conversationKey]

  if (!conversation) {
    return res.status(404).json({ code: 404, message: '会话不存在' })
  }

  conversation.serviceMode = InboxServiceMode.MANUAL
  conversation.queueType = InboxQueueType.MANUAL_QUEUE
  conversation.assignedAgentId = 'admin'
  conversation.manualTakeoverUntil = manualTakeoverUntil ? new Date(manualTakeoverUntil).getTime() : null

  // 记录日志
  if (!stateLogsStore[conversationKey]) stateLogsStore[conversationKey] = []
  stateLogsStore[conversationKey].push({
    id: `log_${Date.now()}`,
    conversationKey,
    previousState: InboxQueueType.AI_QUEUE,
    newState: InboxQueueType.MANUAL_QUEUE,
    reason: reason || '人工接管',
    operatorId: 'admin',
    createdAt: Date.now(),
  })

  console.log(`[INBOX] 接管会话，conversation=${conversationKey}`)

  res.json({ code: 0, message: '接管成功', data: conversation })
})

// ─── 消息管理 / 释放会话 ───────────────────────────────────────────────────────
app.patch('/api/v1/inbox/conversations/:conversationKey/release', (req, res) => {
  const { conversationKey } = req.params
  const { reason } = req.body || {}
  const conversation = conversationsStore[conversationKey]

  if (!conversation) {
    return res.status(404).json({ code: 404, message: '会话不存在' })
  }

  conversation.serviceMode = InboxServiceMode.AI
  conversation.queueType = InboxQueueType.AI_QUEUE
  conversation.assignedAgentId = null
  conversation.manualTakeoverUntil = null

  // 记录日志
  if (!stateLogsStore[conversationKey]) stateLogsStore[conversationKey] = []
  stateLogsStore[conversationKey].push({
    id: `log_${Date.now()}`,
    conversationKey,
    previousState: InboxQueueType.MANUAL_QUEUE,
    newState: InboxQueueType.AI_QUEUE,
    reason: reason || '释放会话',
    operatorId: 'admin',
    createdAt: Date.now(),
  })

  console.log(`[INBOX] 释放会话，conversation=${conversationKey}`)

  res.json({ code: 0, message: '释放成功', data: conversation })
})

// ─── 消息管理 / 置顶会话 ───────────────────────────────────────────────────────
app.patch('/api/v1/inbox/conversations/:conversationKey/pin', (req, res) => {
  const { conversationKey } = req.params
  const { pinned, reason } = req.body || {}
  const conversation = conversationsStore[conversationKey]

  if (!conversation) {
    return res.status(404).json({ code: 404, message: '会话不存在' })
  }
  if (pinned === undefined || pinned === null) {
    return res.status(400).json({ code: 400, message: 'pinned不能为空' })
  }

  conversation.pinned = pinned

  console.log(`[INBOX] 置顶状态更新，conversation=${conversationKey}, pinned=${pinned}`)

  res.json({ code: 0, message: '状态更新成功', data: conversation })
})

// ─── 消息管理 / 黑名单 ───────────────────────────────────────────────────────
app.patch('/api/v1/inbox/conversations/:conversationKey/blacklist', (req, res) => {
  const { conversationKey } = req.params
  const { blacklisted, reason } = req.body || {}
  const conversation = conversationsStore[conversationKey]

  if (!conversation) {
    return res.status(404).json({ code: 404, message: '会话不存在' })
  }
  if (blacklisted === undefined || blacklisted === null) {
    return res.status(400).json({ code: 400, message: 'blacklisted不能为空' })
  }

  if (blacklisted) {
    conversation.queueType = InboxQueueType.BLACKLIST
  } else {
    conversation.queueType = InboxQueueType.AI_QUEUE
  }

  // 记录日志
  if (!stateLogsStore[conversationKey]) stateLogsStore[conversationKey] = []
  stateLogsStore[conversationKey].push({
    id: `log_${Date.now()}`,
    conversationKey,
    previousState: conversation.queueType,
    newState: blacklisted ? InboxQueueType.BLACKLIST : InboxQueueType.AI_QUEUE,
    reason: reason || (blacklisted ? '加入黑名单' : '移出黑名单'),
    operatorId: 'admin',
    createdAt: Date.now(),
  })

  console.log(`[INBOX] 黑名单状态更新，conversation=${conversationKey}, blacklisted=${blacklisted}`)

  res.json({ code: 0, message: '状态更新成功', data: conversation })
})

// ─── 总览统计 ──────────────────────────────────────────
app.get('/api/admin/v1/overview/stats', (req, res) => {
  res.json({
    code: 0,
    data: {
      todayConversations: { value: 328, unit: '个', trend: 12.5 },
      aiAutoReplyRate: { value: 87.3, unit: '%', trend: 3.2 },
      avgResponseTime: { value: 1.2, unit: '秒', trend: -18 },
      transferRate: { value: 12.7, unit: '%', trend: -1.8 },
    },
  })
})

const server = app.listen(PORT, () => {
  console.log(`\n🚀 Mock Server running at http://localhost:${PORT}`)
  console.log(`   ── Auth ─────────────────────────────────────────────`)
  console.log(`   POST /api/admin/v1/auth/login        登录`)
  console.log(`   POST /api/auth/sms/send              发送验证码`)
  console.log(`   POST /api/auth/sms/verify            校验验证码`)
  console.log(`   POST /api/auth/invite/verify         校验邀请码`)
  console.log(`   POST /api/auth/register              注册`)
  console.log(`   ── AI 客服 ─────────────────────────────────────────`)
  console.log(`   GET  /api/v1/ai/personas             AI形象列表`)
  console.log(`   POST /api/v1/ai/personas             创建AI形象`)
  console.log(`   GET  /api/v1/ai/personas/:id         AI形象详情`)
  console.log(`   PUT  /api/v1/ai/personas/:id         更新AI形象`)
  console.log(`   PATCH /api/v1/ai/personas/:id/status  更新AI形象状态`)
  console.log(`   GET  /api/admin/v1/ai-products              商品列表`)
  console.log(`   POST /api/admin/v1/ai-products              创建商品`)
  console.log(`   GET  /api/admin/v1/ai-products/:id          商品详情`)
  console.log(`   PUT  /api/admin/v1/ai-products/:id          更新商品`)
  console.log(`   DELETE /api/admin/v1/ai-products/:id        删除商品`)
  console.log(`   POST /api/admin/v1/ai-products/images/presign  图片预签名`)
  console.log(`   POST /api/admin/v1/ai-products/import       商品批量导入`)
  console.log(`   GET  /api/admin/v1/knowledge               知识库列表`)
  console.log(`   POST /api/admin/v1/knowledge               新建知识库条目`)
  console.log(`   PUT  /api/admin/v1/knowledge/:id           更新知识库条目`)
  console.log(`   DELETE /api/admin/v1/knowledge/:id         删除知识库条目`)
  console.log(`   POST /api/admin/v1/knowledge/import        知识库导入`)
  console.log(`   GET  /api/admin/v1/activities              活动列表`)
  console.log(`   POST /api/admin/v1/activities              新建活动`)
  console.log(`   PUT  /api/admin/v1/activities/:id          更新活动`)
  console.log(`   DELETE /api/admin/v1/activities/:id         删除活动`)
  console.log(`   GET  /api/admin/v1/ai/handover-rules       获取接管规则`)
  console.log(`   PUT  /api/admin/v1/ai/handover-rules       更新接管规则`)
  console.log(`   GET  /api/admin/v1/route-rules             规则匹配列表`)
  console.log(`   POST /api/admin/v1/route-rules             创建规则`)
  console.log(`   PUT  /api/admin/v1/route-rules/:id         更新规则`)
  console.log(`   DELETE /api/admin/v1/route-rules/:id       删除规则`)
  console.log(`   ── API管理 ────────────────────────────────────────`)
  console.log(`   GET    /api/admin/v1/api-configs           接口配置列表`)
  console.log(`   POST   /api/admin/v1/api-configs           创建接口`)
  console.log(`   PUT    /api/admin/v1/api-configs/:id       更新接口`)
  console.log(`   DELETE /api/admin/v1/api-configs/:id       删除接口`)
  console.log(`   POST   /api/admin/v1/api-configs/:id/test  测试连接`)
  console.log(`   POST   /api/admin/v1/api-configs/:id/sync  手动同步`)
  console.log(`   ── 企业微信 ────────────────────────────────────────`)
  console.log(`   GET  /api/admin/v1/wecom/accounts          账号列表`)
  console.log(`   POST /api/admin/v1/wecom/bind              绑定账号`)
  console.log(`   POST /api/admin/v1/wechat/unbind           解绑账号`)
  console.log(`   GET  /api/admin/v1/wecom/config/:id        账号配置`)
  console.log(`   PUT  /api/admin/v1/wecom/config/:id        更新账号配置`)
  console.log(`   ── 统计 ───────────────────────────────────────────`)
  console.log(`   GET  /api/admin/v1/usage/stats              使用统计汇总`)
  console.log(`   GET  /api/admin/v1/usage/daily              每日明细(分页)`)
  console.log(`   ── 消息管理 / 会话 ───────────────────────────────`)
  console.log(`   GET  /api/v1/inbox/conversations           会话列表`)
  console.log(`   GET  /api/v1/inbox/conversations/:key      会话详情`)
  console.log(`   GET  /api/v1/inbox/conversations/:key/messages   消息列表`)
  console.log(`   POST /api/v1/inbox/conversations/:key/messages   发送消息`)
  console.log(`   GET  /api/v1/inbox/conversations/:key/customer-profile 客户画像`)
  console.log(`   GET  /api/v1/inbox/conversations/:key/state-logs 状态日志`)
  console.log(`   PATCH /api/v1/inbox/conversations/:key/read       标记已读`)
  console.log(`   PATCH /api/v1/inbox/conversations/:key/takeover   接管会话`)
  console.log(`   PATCH /api/v1/inbox/conversations/:key/release   释放会话`)
  console.log(`   PATCH /api/v1/inbox/conversations/:key/pin        置顶会话`)
  console.log(`   PATCH /api/v1/inbox/conversations/:key/blacklist  黑名单`)
  console.log(`   GET  /health                               健康检查\n`)
  console.log(`   登录账号：admin / admin123`)
  console.log(`   登录账号：13800138000 / 123456（需先注册）`)
  console.log(`   有效邀请码：XYAI6K  TEST01  DEBUG2`)
  console.log(`   固定验证码：${FIXED_SMS_CODE}\n`)
  console.log(`   ── WebSocket (Inbox) ──────────────────────────────`)
  console.log(`   ws://localhost:${PORT}/api/messages\n`)
})

// ─── WebSocket Inbox Server ──────────────────────────────────────────────────
const wss = new WebSocketServer({ noServer: true })

server.on('upgrade', (request, socket, head) => {
  if (request.url === '/api/messages') {
    wss.handleUpgrade(request, socket, head, (ws) => {
      wss.emit('connection', ws, request)
    })
  } else {
    socket.destroy()
  }
})

const MOCK_INBOX_USER = { id: 'user_001', username: 'admin', tenantId: 't_001' }
const MOCK_CUSTOMER_PROFILES = {
  cust_001: { displayName: '李小姐', avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Lili', tags: 'VIP,美妆爱好者', level: '黄金会员', mood: '积极', intent: '购买意向', stage: '考虑中', status: '活跃' },
  cust_002: { displayName: '王太太', avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Wang', tags: '复购客户', level: '白金会员', mood: '满意', intent: '复购', stage: '决策', status: '活跃' },
  cust_003: { displayName: '张女士', avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Zhang', tags: '投诉风险', level: '普通会员', mood: '不满', intent: '售后', stage: '售后', status: '需关注' },
  cust_004: { displayName: '刘先生', avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Liu', tags: '新客户', level: '普通会员', mood: '好奇', intent: '咨询', stage: '了解', status: '活跃' },
  cust_005: { displayName: '赵女士', avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Zhao', tags: '高意向', level: '黄金会员', mood: '期待', intent: '购买', stage: '决策', status: '活跃' },
  cust_006: { displayName: '孙女士', avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Sun', tags: '新客,高消费潜力', level: '银卡会员', mood: '期待', intent: '购买', stage: '考虑中', status: '活跃' },
  cust_007: { displayName: '周先生', avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Zhou', tags: '男性用户', level: '普通会员', mood: '好奇', intent: '咨询', stage: '了解', status: '活跃' },
  cust_008: { displayName: '吴姐', avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Wu', tags: '过敏反馈,投诉', level: '黄金会员', mood: '不满', intent: '售后', stage: '售后', status: '需关注' },
}

const MOCK_SIDEBAR_INSIGHTS = {
  conv_001: JSON.stringify({
    summary: '该客户对玻尿酸精华液表现出较强的购买意向，已多次询问价格和功效。客户为黄金会员，消费能力较好，建议推荐正装并搭配小样赠品促成转化。',
    mood: '积极',
    intent: '购买意向',
    stage: '考虑中',
    riskFlags: [],
    reasonQuotes: ['效果怎么样', '多少钱一瓶', '有没有活动'],
  }),
  conv_002: JSON.stringify({
    summary: '白金会员复购意向明确，之前购买过补水面膜系列并给出好评。建议推荐同系列新品或搭配套装，配合会员专属折扣提高客单价。',
    mood: '满意',
    intent: '复购',
    stage: '决策',
    riskFlags: [],
    reasonQuotes: ['上次买的面膜很好用', '有什么新品推荐'],
  }),
  conv_003: JSON.stringify({
    summary: '客户收到的产品包装破损，情绪较为不满，已明确提出售后诉求。建议尽快安抚情绪并提供退换货方案，避免投诉升级。',
    mood: '不满',
    intent: '售后',
    stage: '售后',
    riskFlags: ['投诉风险', '负面情绪'],
    reasonQuotes: ['包装都破了', '这怎么用', '要求退换'],
  }),
  conv_004: JSON.stringify({
    summary: '企业客户团购咨询，需求量约50份，属于高价值意向客户。建议提供团购优惠方案并安排专人跟进，同时推荐搭配产品提高客单价。',
    mood: '好奇',
    intent: '咨询',
    stage: '了解',
    riskFlags: [],
    reasonQuotes: ['大约50份左右', '有什么套餐推荐'],
  }),
  conv_005: JSON.stringify({
    summary: '客户关注抗皱面霜价格，处于价格比较阶段。建议突出产品性价比和独特成分优势，可适当提供试用装体验机会降低决策门槛。',
    mood: '期待',
    intent: '购买',
    stage: '决策',
    riskFlags: [],
    reasonQuotes: ['抗皱的多少钱', '和XX品牌比怎么样'],
  }),
  conv_006: JSON.stringify({
    summary: '新客户首次咨询水光针疗程，表现出较强的购买意向。建议详细介绍疗程方案和效果对比，提供首单优惠促进首次转化。',
    mood: '期待',
    intent: '购买',
    stage: '考虑中',
    riskFlags: [],
    reasonQuotes: ['水光针一个疗程几次', '有什么优惠吗'],
  }),
  conv_007: JSON.stringify({
    summary: '男性客户咨询护肤品，较为少见。语气直接，对产品功效关注度高。建议推荐简洁的护肤方案，避免过多营销话术。',
    mood: '好奇',
    intent: '咨询',
    stage: '了解',
    riskFlags: [],
    reasonQuotes: ['适合油性皮肤的洗面奶', '有没有男士专用的'],
  }),
  conv_008: JSON.stringify({
    summary: '黄金会员反馈眼霜过敏，情绪不满，存在投诉升级风险。建议立即致歉并提供退换货+过敏补偿方案，同时建议转人工客服跟进处理。',
    mood: '不满',
    intent: '售后',
    stage: '售后',
    riskFlags: ['投诉风险', '过敏反馈', '负面情绪'],
    reasonQuotes: ['用了之后眼周发红', '可以退换吗', '以前从没过敏过'],
  }),
}

const MOCK_SIDEBAR_SUGGESTIONS = {
  conv_001: JSON.stringify([
    { text: '这款玻尿酸精华液是我们家的明星产品，含有三重玻尿酸成分，补水锁水效果特别好。现在下单还送同款小样两份，您可以先体验一下~', toneLabel: '专业推荐', useWhen: '客户询问产品功效时', notFor: '客户明确表示不需要时' },
    { text: '您眼光真好！这款是今年的爆款，现在春季活动价只要298元，比日常价优惠了80元，非常适合您~', toneLabel: '热情促销', useWhen: '客户询问价格时', notFor: '客户对价格不敏感时' },
    { text: '我看您是咱们的黄金会员，现在下单可以额外享受95折优惠，还能累计双倍积分哦~', toneLabel: '会员关怀', useWhen: '确认客户为会员时', notFor: '非会员客户' },
  ]),
  conv_002: JSON.stringify([
    { text: '王太太您好呀！感谢您一直以来的支持~ 我们新出了玻尿酸面膜升级版，比您之前用的补水效果提升了30%，会员价只要268元/盒', toneLabel: '亲切关怀', useWhen: '老客户复购时', notFor: '新客户首次咨询' },
    { text: '给您推荐一个超值套装：面膜3盒+精华液1瓶，原价1200，会员专享价只要888元，相当于打了7折~', toneLabel: '套装推荐', useWhen: '客户有复购意向时', notFor: '客户只关注单品' },
  ]),
  conv_003: JSON.stringify([
    { text: '非常抱歉给您带来了不好的体验，我们非常重视您的问题。我现在就帮您安排换货，新的产品会加急为您发出，预计明天就能到。', toneLabel: '诚恳致歉', useWhen: '客户投诉产品问题时', notFor: '一般性咨询' },
    { text: '为了表达我们的歉意，换货的同时我们会额外送您一份修护小样套装，希望能稍作弥补~', toneLabel: '补偿方案', useWhen: '客户情绪缓和后', notFor: '客户情绪仍激动时' },
  ]),
  conv_004: JSON.stringify([
    { text: '刘经理您好！50份的量我们可以提供企业团购价，比零售价优惠25%，而且可以刻制公司LOGO定制包装，非常适合商务送礼~', toneLabel: '商务专业', useWhen: '企业客户团购咨询', notFor: '个人消费者' },
    { text: '我再给您推荐一个热门搭配方案：护肤品礼盒+定制手提袋，整套下来均价只要158元/份，性价比很高，您可以参考一下', toneLabel: '方案推荐', useWhen: '客户需要方案时', notFor: '客户已确定需求' },
  ]),
  conv_005: JSON.stringify([
    { text: '这款抗皱面霜含有视黄醇+胜肽双重抗老成分，临床测试4周细纹减少27%。现在新品上市体验价358元，还送同款旅行装~', toneLabel: '专业推荐', useWhen: '客户关注功效和价格', notFor: '客户对成分不感兴趣' },
  ]),
  conv_006: JSON.stringify([
    { text: '水光针一个标准疗程是3次，每次间隔2-4周。我们现在的首疗程优惠价是2980元/3次，比单次购买省了将近1000元~', toneLabel: '专业解答', useWhen: '客户询问疗程方案', notFor: '客户尚未了解基础信息' },
    { text: '新客户首次到店还可以免费做一次皮肤检测，我们的专业顾问会根据您的皮肤状况定制个性化方案，您看什么时候方便来体验一下？', toneLabel: '邀约到店', useWhen: '客户表现出到店意向', notFor: '纯线上咨询' },
  ]),
  conv_007: JSON.stringify([
    { text: '推荐您试试我们的男士控油洁面乳，氨基酸配方温和不紧绷，特别适合油性肌肤日常使用，洗完脸清爽不干燥~', toneLabel: '简洁专业', useWhen: '男性客户咨询控油', notFor: '干性肌肤客户' },
    { text: '我们还有男士护肤三件套：洁面+爽肤水+保湿乳，整套搭配使用效果更好，日常价只要299元', toneLabel: '套装推荐', useWhen: '客户对单品感兴趣', notFor: '客户预算有限' },
  ]),
  conv_008: JSON.stringify([
    { text: '吴姐真的非常抱歉！我们马上为您安排退货退款，同时赠送您一张200元无门槛补偿券，稍后会有专人联系您确认处理方案~', toneLabel: '紧急致歉', useWhen: '客户过敏投诉', notFor: '一般咨询' },
    { text: '我们非常重视产品质量安全，可以先把正在使用的眼霜批号发给我们，我们会安排品控部门核查。同时建议您暂停使用，注意观察皮肤状况~', toneLabel: '专业关切', useWhen: '跟进过敏情况', notFor: '客户情绪未缓和' },
  ]),
}

function sendWsAck(ws, clientCommandId, status, message, payload) {
  ws.send(JSON.stringify({ type: 'ack', clientCommandId, status, message, errorCode: null, payload }))
}

function sendWsEvent(ws, eventType, cursor, payload) {
  ws.send(JSON.stringify({ type: 'event', eventType, eventId: `evt_${Date.now()}`, cursor: String(cursor), timestamp: Date.now(), relatedClientCommandId: null, payload }))
}

let wsCursor = 100

wss.on('connection', (ws) => {
  console.log('[WS INBOX] 客户端已连接')

  ws.on('message', (raw) => {
    let msg
    try { msg = JSON.parse(raw) } catch { return }
    const { type, clientCommandId, payload } = msg
    console.log(`[WS INBOX] 收到命令: ${type}`)

    switch (type) {
      case 'authenticate':
        sendWsAck(ws, clientCommandId, 200, 'ok', { user: MOCK_INBOX_USER })
        console.log('[WS INBOX] 认证成功')
        break

      case 'resume':
        sendWsAck(ws, clientCommandId, 200, 'ok', { cursor: payload?.cursor || '0', replayedCount: 0 })
        break

      case 'fetch_conversations': {
        let results = Object.values(conversationsStore)
        if (payload?.botId) results = results.filter(c => c.botId === payload.botId)
        if (payload?.serviceMode === 'MANUAL') results = results.filter(c => c.serviceMode === 'MANUAL')
        if (payload?.intentFlagged) results = results.filter(c => c.intentFlagsJson && JSON.parse(c.intentFlagsJson).length > 0)
        if (payload?.riskFlagged) results = results.filter(c => c.riskFlagsJson)
        results.sort((a, b) => {
          if (a.pinned !== b.pinned) return b.pinned ? 1 : -1
          return b.lastMessageAt - a.lastMessageAt
        })
        const page = payload?.page ?? 0
        const size = payload?.size ?? 20
        const paged = results.slice(page * size, (page + 1) * size)
        sendWsAck(ws, clientCommandId, 200, 'ok', {
          content: paged,
          pageable: { number: page, size },
          pageNumber: page, size, totalSize: results.length, totalPages: Math.ceil(results.length / size),
          numberOfElements: paged.length, empty: paged.length === 0,
        })
        break
      }

      case 'fetch_conversation_detail': {
        const conv = conversationsStore[payload?.conversationKey]
        if (!conv) { sendWsAck(ws, clientCommandId, 404, '会话不存在', null); break }
        sendWsAck(ws, clientCommandId, 200, 'ok', conv)
        break
      }

      case 'fetch_messages': {
        const key = payload?.conversationKey
        const msgs = messagesStore[key] || []
        sendWsAck(ws, clientCommandId, 200, 'ok', { items: msgs, hasMore: false })
        break
      }

      case 'fetch_sidebar_snapshot': {
        const key = payload?.conversationKey
        const conv = conversationsStore[key]
        const profile = (conv && MOCK_CUSTOMER_PROFILES[conv.customerKey]) || { displayName: '未知客户', avatar: null, tags: null, level: null, mood: null, intent: null, stage: null, status: null }
        const insightPayload = (key && MOCK_SIDEBAR_INSIGHTS[key]) || JSON.stringify({ summary: '该客户近期多次咨询产品信息，购买意向较强。', mood: null, intent: null, stage: null, riskFlags: [], reasonQuotes: [] })
        const suggestionPayload = (key && MOCK_SIDEBAR_SUGGESTIONS[key]) || JSON.stringify(['好的，我帮您查一下~'])
        sendWsAck(ws, clientCommandId, 200, 'ok', {
          profile,
          insight: { state: 'ready', payload: insightPayload },
          suggestedReplies: { state: 'ready', payload: suggestionPayload },
          status: { conversationKey: key, customerKey: conv?.customerKey || '', claimState: conv?.serviceMode === 'MANUAL' ? 'claimed' : 'unclaimed', insightRevisionKey: 'rev_001', suggestionRevisionKey: 'srev_001', failureReason: null, generatedAt: Date.now(), lastTriggeredAt: Date.now(), expiresAt: Date.now() + 300000 },
        })
        break
      }

      case 'mark_read': {
        const conv = conversationsStore[payload?.conversationKey]
        if (conv) conv.unreadCount = 0
        sendWsAck(ws, clientCommandId, 200, 'ok', conv || null)
        break
      }

      case 'takeover_conversation': {
        const conv = conversationsStore[payload?.conversationKey]
        if (conv) {
          conv.serviceMode = 'MANUAL'
          conv.assignedAgentId = 'user_001'
          conv.manualTakeoverUntil = Date.now() + 3600000
        }
        sendWsAck(ws, clientCommandId, 200, 'ok', conv)
        if (conv) sendWsEvent(ws, 'conversation_updated', ++wsCursor, { conversationKey: conv.conversationKey, conversation: conv })
        break
      }

      case 'release_conversation': {
        const conv = conversationsStore[payload?.conversationKey]
        if (conv) {
          conv.serviceMode = 'AI'
          conv.assignedAgentId = null
          conv.manualTakeoverUntil = null
        }
        sendWsAck(ws, clientCommandId, 200, 'ok', conv)
        if (conv) sendWsEvent(ws, 'conversation_updated', ++wsCursor, { conversationKey: conv.conversationKey, conversation: conv })
        break
      }

      case 'pin_conversation': {
        const conv = conversationsStore[payload?.conversationKey]
        if (conv) conv.pinned = !!payload?.pinned
        sendWsAck(ws, clientCommandId, 200, 'ok', conv)
        if (conv) sendWsEvent(ws, 'conversation_updated', ++wsCursor, { conversationKey: conv.conversationKey, conversation: conv })
        break
      }

      case 'blacklist_conversation':
        sendWsAck(ws, clientCommandId, 200, 'ok', conversationsStore[payload?.conversationKey] || null)
        break

      case 'send_message': {
        const key = payload?.conversationKey
        const conv = conversationsStore[key]
        const newMsg = {
          id: `msg_${Date.now()}`,
          conversationKey: key,
          direction: 'OUTBOUND',
          senderRole: 'AGENT',
          senderName: '管理员',
          messageType: 'TEXT',
          textContent: payload?.text,
          structuredContentJson: null,
          mediaJson: null,
          occurredAt: Date.now(),
          recalled: false,
        }
        if (!messagesStore[key]) messagesStore[key] = []
        messagesStore[key].push(newMsg)
        if (conv) {
          conv.lastMessageId = newMsg.id
          conv.lastMessageAt = newMsg.occurredAt
          conv.lastMessagePreview = newMsg.textContent
        }
        const attempt = {
          attemptId: `attempt_${Date.now()}`,
          conversationKey: key,
          idempotencyKey: payload?.idempotencyKey,
          status: 'ACCEPTED',
          providerRequestId: null, providerMessageId: null, chatMessageId: newMsg.id,
          failureCode: null, failureMessage: null,
          acceptedAt: Date.now(), sentAt: Date.now(),
        }
        sendWsAck(ws, clientCommandId, 200, 'ok', attempt)
        sendWsEvent(ws, 'message_created', ++wsCursor, { conversationKey: key, messageId: newMsg.id, message: newMsg })
        sendWsEvent(ws, 'message_send_status_changed', ++wsCursor, { conversationKey: key, attemptId: attempt.attemptId, messageId: newMsg.id, attempt: { ...attempt, status: 'SENT' } })
        if (conv) sendWsEvent(ws, 'conversation_updated', ++wsCursor, { conversationKey: conv.conversationKey, conversation: conv })
        break
      }

      case 'refresh_sidebar_insight': {
        const key = payload?.conversationKey
        sendWsAck(ws, clientCommandId, 200, 'ok', { conversationKey: key, insightRevisionKey: `rev_${Date.now()}`, suggestionRevisionKey: null, generatedAt: Date.now() })
        setTimeout(() => {
          sendWsEvent(ws, 'sidebar_ready', ++wsCursor, {
            conversationKey: key,
            insightStatus: 'ready', suggestionStatus: 'ready',
            insightRevisionKey: `rev_${Date.now()}`, suggestionRevisionKey: `srev_${Date.now()}`, generatedAt: Date.now(),
          })
        }, 500)
        break
      }

      case 'refresh_sidebar_suggestions': {
        const key = payload?.conversationKey
        sendWsAck(ws, clientCommandId, 200, 'ok', { conversationKey: key, insightRevisionKey: null, suggestionRevisionKey: `srev_${Date.now()}`, generatedAt: Date.now() })
        setTimeout(() => {
          sendWsEvent(ws, 'sidebar_ready', ++wsCursor, {
            conversationKey: key,
            insightStatus: 'ready', suggestionStatus: 'ready',
            insightRevisionKey: `rev_${Date.now()}`, suggestionRevisionKey: `srev_${Date.now()}`, generatedAt: Date.now(),
          })
        }, 500)
        break
      }

      default:
        sendWsAck(ws, clientCommandId, 400, `未知命令: ${type}`, null)
    }
  })

  ws.on('close', () => console.log('[WS INBOX] 客户端已断开'))
  ws.on('error', (err) => console.error('[WS INBOX] 错误:', err.message))
})
