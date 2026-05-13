import type { ChatSession, KpiCard, MessageRow, TagRow, UserSegment } from '@/types/dashboard'

export const KPI_CARDS: KpiCard[] = [
  { label: '客服待处理会话', value: '128', delta: '-6.4%', tone: 'success' },
  { label: '活动执行中', value: '23', delta: '+4.1%', tone: 'success' },
  { label: '策略异常待复盘', value: '7', delta: '+2', tone: 'warning' },
  { label: '经营风险提示', value: '3', delta: '-1', tone: 'success' },
]

export const MESSAGE_ROWS: MessageRow[] = [
  { name: '填充下颌新品咨询', channel: '企业微信', owner: 'AI客服', status: '高优先跟进', priority: '高' },
  { name: '医美机构活动触达回访', channel: '短信触达', owner: '运营组', status: '已触达', priority: '中' },
  { name: '订单核销异常确认', channel: '客服工单', owner: '人工客服', status: '处理中', priority: '高' },
  { name: '策略 AB Test 结果复核', channel: '策略工作台', owner: '策略组', status: '待复盘', priority: '中' },
]

export const USER_SEGMENTS: UserSegment[] = [
  { label: '高潜机构', count: 368, color: 'bg-primary' },
  { label: '待激活客户', count: 912, color: 'bg-secondary' },
  { label: '复购重点客户', count: 246, color: 'bg-success' },
]

export const TAG_ROWS: TagRow[] = [
  { name: '玻尿酸高意向', hits: '3,240', group: '产品偏好', trend: '+15%' },
  { name: '医美机构重点客户', hits: '1,182', group: '客户分层', trend: '+6%' },
  { name: '核销异常风险', hits: '86', group: '风险识别', trend: '+12%' },
  { name: '活动高响应人群', hits: '928', group: '活动反馈', trend: '+9%' },
]

export const PENDING_ITEMS: [string, string, string][] = [
  ['高价值机构咨询待人工确认', '消息管理', '客服优先'],
  ['华东区域活动文案待审批', '活动管理', '今日完成'],
  ['A/B 策略异常需复盘', '策略分析', '管理关注'],
  ['库存波动影响经营目标', '经营分析', '需判断'],
]

export const WEEKDAY_BARS = [68, 74, 72, 89, 81, 77, 84]
export const WEEKDAY_LABELS = ['一', '二', '三', '四', '五', '六', '日']

export const OVERVIEW_SUGGESTIONS: [string, string][] = [
  ['提高“核销异常”人工兜底阈值', '近 3 日异常工单集中于订单状态不一致场景，建议缩短 AI 自动应答范围。'],
  ['拆分华北活动人群策略', '当前同一活动在人群 A 和人群 B 的打开率差异明显，建议独立策略分桶。'],
  ['经营预警加入库存因素', '本周风险更多来自供给侧波动，建议经营分析增加 ERP 库存联动说明。'],
]

export const ANALYTICS_STATS: [string, string][] = [
  ['触达成功率', '79.2%'],
  ['活动转化提升', '+12.6%'],
  ['高潜人群响应率', '43.8%'],
]

export const ROLE_DESCRIPTIONS: [string, string][] = [
  ['业务管理员', '可访问全部业务域并维护系统配置和权限'], 
  ['客服主管', '可访问总览、AI客服和部分系统只读信息'],
  ['运营负责人', '可访问 AI运营、AI策略与总览摘要'],
  ['策略分析师', '可访问 AI策略、AI操盘手与相关只读经营数据'],
]

export const CAMPAIGN_STATUS: [string, string][] = [
  ['活动执行中', '23 个'],
  ['待审批活动', '6 个'],
  ['待补文案', '4 个'],
  ['待确认人群包', '3 个'],
]

export const STRATEGY_SUMMARY: [string, string][] = [
  ['本周活动汇总', '31 场'],
  ['AB Test 进行中', '8 组'],
  ['异常策略', '7 个'],
  ['优质策略沉淀', '12 条'],
]

export const OPERATOR_SUMMARY: [string, string][] = [
  ['核心经营指标达成率', '91.4%'],
  ['供给侧风险项', '2 项'],
  ['订单异常率', '1.8%'],
  ['待决策事项', '5 项'],
]

export const SETTINGS_ITEMS: [string, string][] = [
  ['AI 配置', '维护模型策略、回复规则和风险阈值'],
  ['知识配置', '维护知识来源、更新频率和引用范围'],
  ['接口配置', '查看 CRM、ERP、标签、订单、BI 与触达系统接入状态'],
  ['规则配置', '维护转人工、活动审批、异常识别和日志规则'],
]

export const ACCOUNT_OVERVIEW: [string, string][] = [
  ['当前账号', 'amk-admin@imeik.com'],
  ['所属组织', '爱美客企业级 AI 应用平台主管理组'],
  ['岗位', '业务管理员'],
  ['安全状态', '最近 30 天无高风险登录'],
]

export const CHAT_SESSIONS: ChatSession[] = [
  {
    id: 'amk-north',
    title: '华北核心机构群',
    subtitle: '王经理：下周院内活动需要再补一版话术',
    time: '16:42',
    unread: 5,
    pinned: true,
    serviceMode: 'ai',
    customerName: '王经理',
    customerAvatar: '王',
    badges: ['highIntent'],
    customerProfile: {
      name: '王经理',
      level: '高潜机构',
      city: '北京',
      tags: ['玻尿酸高意向', '活动高响应', '重点维护机构'],
      status: 'AI接待中',
      mood: '积极',
      intent: '确认院内活动支持方案',
      stage: '方案确认',
    },
    orderProfile: {
      recommended: ['活动物料支持包', '机构复购激励方案'],
      purchased: ['渠道合作服务'],
      intended: ['医生培训会支持包'],
    },
    messages: [
      { id: 'amk1', sender: '王经理', role: 'customer', time: '16:39', type: 'text', content: '下周活动需要一版更偏医生沟通的文案。' },
      { id: 'amk2', sender: '爱美客AI客服', role: 'ai', time: '16:40', type: 'text', content: '已识别为活动支持咨询，我可以先给出医生沟通版和机构执行版两套草稿。' },
      { id: 'amk3', sender: '王经理', role: 'customer', time: '16:42', type: 'text', content: '先给医生沟通版，强调安全性和临床价值。' },
    ],
  },
  {
    id: 'amk-order',
    title: '核销异常跟进',
    subtitle: '赵老师：订单状态和核销状态不一致',
    time: '14:08',
    unread: 2,
    serviceMode: 'manual',
    customerName: '赵老师',
    customerAvatar: '赵',
    badges: ['manual', 'highRisk'],
    customerProfile: {
      name: '赵老师',
      level: '重点客户',
      city: '上海',
      tags: ['核销异常风险', '人工介入'],
      status: '人工处理中',
      mood: '紧急',
      intent: '确认核销异常原因',
      stage: '问题处理',
    },
    orderProfile: {
      recommended: ['异常排查工单'],
      purchased: ['订单履约服务'],
      intended: ['售后保障说明'],
    },
    messages: [
      { id: 'ord1', sender: '赵老师', role: 'customer', time: '14:03', type: 'text', content: '订单显示已支付，但核销系统还没更新。' },
      { id: 'ord2', sender: '人工客服 李晨', role: 'agent', time: '14:05', type: 'text', content: '已经帮您查询订单流转和核销状态，正在同步后台处理。' },
      { id: 'ord3', sender: '赵老师', role: 'customer', time: '14:08', type: 'text', content: '好的，麻烦尽快。' },
    ],
  },
  {
    id: 'amk-strategy',
    title: '策略组复盘群',
    subtitle: '周分析：AB Test 第 2 组转化明显偏低',
    time: '昨天',
    serviceMode: 'ai',
    customerName: '周分析',
    customerAvatar: '周',
    badges: ['highRisk'],
    customerProfile: {
      name: '周分析',
      level: '内部策略协同',
      city: '杭州',
      tags: ['AB Test', '策略复盘'],
      status: '待复盘',
      mood: '中性',
      intent: '确认策略分桶结果',
      stage: '复盘分析',
    },
    orderProfile: {
      recommended: ['策略复盘模板'],
      purchased: [],
      intended: ['活动策略总览'],
    },
    messages: [
      { id: 'st1', sender: '周分析', role: 'customer', time: '昨天 18:21', type: 'text', content: '第二组打开率还可以，但最终转化明显偏低。' },
      { id: 'st2', sender: '爱美客AI客服', role: 'ai', time: '昨天 18:23', type: 'text', content: '建议优先检查文案承诺与落地页内容是否一致，并对比人群标签分布差异。' },
    ],
  },
]
