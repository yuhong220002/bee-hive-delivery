import type { ChatSession, KpiCard, MessageRow, TagRow, UserSegment } from '@/types/dashboard'

export const KPI_CARDS: KpiCard[] = [
  { label: '今日会话量', value: '12,480', delta: '+18.5%', tone: 'success' },
  { label: 'AI接待率', value: '86.8%', delta: '+6.2%', tone: 'success' },
  { label: '待人工接管', value: '39', delta: '-12.4%', tone: 'warning' },
  { label: '7日转化金额', value: '¥92,750', delta: '+24.8%', tone: 'success' },
]

export const MESSAGE_ROWS: MessageRow[] = [
  { name: '夜间补水咨询', channel: '企微私聊', owner: 'AI优先', status: '待跟进', priority: '高' },
  { name: '会员复购提醒', channel: '社群触达', owner: '运营组', status: '已发送', priority: '中' },
  { name: '积分兑换问题', channel: '企微私聊', owner: '人工客服', status: '处理中', priority: '高' },
  { name: '新品试用邀约', channel: '企业微信', owner: 'AI优先', status: '已完成', priority: '低' },
]

export const USER_SEGMENTS: UserSegment[] = [
  { label: '高活跃会员', count: 1320, color: 'bg-primary' },
  { label: '待唤醒用户', count: 860, color: 'bg-secondary' },
  { label: '新进线索', count: 425, color: 'bg-success' },
]

export const TAG_ROWS: TagRow[] = [
  { name: '高客单价', hits: '2,430', group: '消费力', trend: '+12%' },
  { name: '敏感肌偏好', hits: '1,386', group: '肤质', trend: '+8%' },
  { name: '直播转化', hits: '932', group: '来源', trend: '+24%' },
  { name: '7日沉默', hits: '605', group: '活跃度', trend: '-3%' },
]

export const PENDING_ITEMS: [string, string, string][] = [
  ['夜间高意向用户待人工接管', '消息管理', '高优先'],
  ['敏感肌标签规则待确认', '标签管理', '今日完成'],
  ['会员沉默用户批次待触达', '运营分析', '明日开始'],
]

export const WEEKDAY_BARS = [52, 74, 64, 93, 82, 68, 88]
export const WEEKDAY_LABELS = ['一', '二', '三', '四', '五', '六', '日']

export const OVERVIEW_SUGGESTIONS: [string, string][] = [
  ['补充“夜间转人工规则”', '当前 23:00-01:00 的人工接管率提升明显，建议细化 VIP 规则。'],
  ['提高沉默用户唤醒频次', '7 日沉默用户增长 12%，建议启用晚间优惠券触达。'],
  ['整理敏感肌标签文案', '标签命中高但话术表现不稳定，建议统一知识库表达。'],
]

export const ANALYTICS_STATS: [string, string][] = [
  ['触达成功率', '72.4%'],
  ['转化提升', '+16.8%'],
  ['复购回访率', '39.6%'],
]

export const ROLE_DESCRIPTIONS: [string, string][] = [
  ['系统管理员', '拥有全部模块权限和组织设置权限'],
  ['运营专员', '可访问 AI 运营、总览，不能调整系统权限'],
  ['客服主管', '可访问 AI 客服、总览，具备人工接管策略配置权限'],
]

export const CHAT_SESSIONS: ChatSession[] = [
  {
    id: 'chem-group',
    title: '化测工作群',
    subtitle: 'Amy谢慧: [视频号] 首席数据...',
    time: '16:38',
    unread: 7,
    pinned: true,
    serviceMode: 'ai',
    customerName: 'Amy谢慧',
    customerAvatar: 'A',
    badges: ['highIntent'],
    customerProfile: {
      name: 'Amy谢慧',
      level: '高价值客户',
      city: '北京',
      tags: ['直播转化', '高客单', '对政策类内容敏感'],
      status: '跟进中',
      mood: '积极',
      intent: '想了解数字营销培训方案',
      stage: '意向转化',
    },
    orderProfile: {
      recommended: ['小翊私域运营方案', 'AI客服进阶包'],
      purchased: ['企业微信陪跑服务'],
      intended: ['短视频获客课程', '智能知识库包'],
    },
    messages: [
      { id: 'm1', sender: 'Amy谢慧', role: 'customer', time: '16:31', type: 'image', content: '会场物料照片', meta: '展会现场 · 图片消息' },
      { id: 'm2', sender: 'Amy谢慧', role: 'customer', time: '16:36', type: 'video', content: '国家数据局划定总结 人工智能演进的五大新趋势', meta: '视频号卡片 · ResGov' },
      { id: 'm3', sender: '小翊AI客服', role: 'ai', time: '16:37', type: 'text', content: '已识别到你对“人工智能演进趋势”和“培训落地”比较关注，我可以先整理一版课程大纲给你。' },
      { id: 'm4', sender: 'Amy谢慧', role: 'customer', time: '16:38', type: 'text', content: '可以，顺便把适合企微私域团队的课程组合也发我。' },
    ],
  },
  {
    id: 'jinfeng',
    title: '金锋',
    subtitle: '好',
    time: '11:15',
    serviceMode: 'manual',
    pinned: true,
    customerName: '金锋',
    customerAvatar: '金',
    badges: ['manual', 'highRisk'],
    customerProfile: {
      name: '金锋',
      level: '重点跟进',
      city: '上海',
      tags: ['人工接待', '复购客户', '售后咨询'],
      status: '人工处理中',
      mood: '平稳',
      intent: '确认售后处理进度',
      stage: '售后维护',
    },
    orderProfile: {
      recommended: ['售后升级包'],
      purchased: ['年度运营服务', '企微客服开通'],
      intended: ['复购权益包'],
    },
    messages: [
      { id: 'j1', sender: '金锋', role: 'customer', time: '11:12', type: 'text', content: '昨天提的售后问题有进展吗？' },
      { id: 'j2', sender: '人工客服 赵楠', role: 'agent', time: '11:13', type: 'text', content: '已经帮你提交加急，预计今天 18:00 前给到处理结果。' },
      { id: 'j3', sender: '金锋', role: 'customer', time: '11:15', type: 'text', content: '好' },
    ],
  },
  {
    id: 'thirteen-middle',
    title: '十三中（95届）一班',
    subtitle: '[2条] 华涛: 1863433161...',
    time: '05:46',
    unread: 2,
    serviceMode: 'ai',
    customerName: '华涛',
    customerAvatar: '华',
    badges: ['highIntent'],
    customerProfile: {
      name: '华涛',
      level: '新线索',
      city: '太原',
      tags: ['社群咨询', '价格敏感'],
      status: 'AI接待中',
      mood: '中性',
      intent: '咨询社群转化方案报价',
      stage: '线索识别',
    },
    orderProfile: {
      recommended: ['社群转化模板包'],
      purchased: [],
      intended: ['试用邀请码'],
    },
    messages: [
      { id: 's1', sender: '华涛', role: 'customer', time: '05:41', type: 'text', content: '你们做社群自动回复吗？' },
      { id: 's2', sender: '小翊AI客服', role: 'ai', time: '05:42', type: 'text', content: '支持，能根据标签、活跃度和最近行为自动生成回复策略。' },
    ],
  },
  {
    id: 'broken-chat',
    title: '折叠的聊天',
    subtitle: '赵师兄的AI邦修圈 👍',
    time: '昨天',
    serviceMode: 'manual',
    customerName: '赵师兄',
    customerAvatar: '赵',
    badges: ['manual'],
    customerProfile: {
      name: '赵师兄',
      level: '合作客户',
      city: '杭州',
      tags: ['人工接待', '合作伙伴'],
      status: '人工跟进',
      mood: '积极',
      intent: '讨论联合活动方案',
      stage: '合作推进',
    },
    orderProfile: {
      recommended: ['联合运营方案'],
      purchased: ['分销合作服务'],
      intended: ['渠道联名活动包'],
    },
    messages: [
      { id: 'b1', sender: '赵师兄', role: 'customer', time: '昨天 15:22', type: 'text', content: '下周活动素材我这边先整理一版。' },
      { id: 'b2', sender: '人工客服 林檬', role: 'agent', time: '昨天 15:26', type: 'text', content: '收到，我同步把 landing page 结构给你。' },
    ],
  },
]
