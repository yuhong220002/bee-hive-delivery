// 小翊AI 官网内容数据

export const NAV_ITEMS = [
  { label: '首页', href: '/' },
  { label: '功能介绍', href: '/features' },
  { label: '解决方案', href: '/solutions' },
  { label: '客户案例', href: '/cases' },
  { label: '分销合作', href: '/partner' },
  { label: '关于我们', href: '/about' },
]

export const SELLING_POINTS = [
  { number: 70, suffix: '%', label: '人力成本节省', desc: 'AI替代重复咨询工作' },
  { number: 24, suffix: 'h', label: '全天候在线', desc: '夜间咨询不再丢失' },
  { number: 3, suffix: '倍', label: '人效提升', desc: '自动标签精准运营' },
  { number: 5, suffix: '分钟', label: '极速上手', desc: '无需下载一键集成' },
]

export const TRIAL_STEPS = [
  { step: 1, title: '提交申请', desc: '填写基本信息，一键提交试用申请' },
  { step: 2, title: '专属对接', desc: 'AI客服1分钟内添加您的企微' },
  { step: 3, title: '开始使用', desc: '回复"试用"即可获取指南和教程' },
]

export const CASE_PREVIEWS = [
  {
    id: 1,
    tag: '美妆实体店',
    name: '某知名美妆集合店',
    painPoint: '夜间咨询流失率高达60%',
    result: '使用3个月后：夜间流失率降至15%，月省人力成本1.2万',
    detail: {
      background: '5家门店，30人社群，主营国际大牌+国货精品',
      process: [
        '第1周：接入AI客服，配置基础话术',
        '第2周：训练AI学习历史问答',
        '第3周：全面切换，人工仅处理复杂问题',
      ],
      metrics: [
        { label: '月省人力成本', value: '1.2万元' },
        { label: '流失率下降', value: '60% → 15%' },
        { label: '复购率提升', value: '18% → 35%' },
        { label: '客服团队', value: '5人 → 2人' },
      ],
      quote: '接入小翊AI后，终于不用熬夜回复客户了，团队效率提升明显',
      author: '店主 L 女士',
    },
  },
  {
    id: 2,
    tag: '私域团购',
    name: '社区美妆团购团长',
    painPoint: '同时服务10+社群，回复不过来',
    result: '接入后客服响应速度提升5倍，月GMV增长40%',
    detail: {
      background: '社区团购团长，管理12个社群，3000+用户',
      process: [
        '第1周：接入AI自动回复，配置团购话术模板',
        '第2周：打通订单状态自动同步',
        '第3周：启用社群活跃工具，自动发送促销信息',
      ],
      metrics: [
        { label: '响应速度提升', value: '5倍' },
        { label: '月GMV增长', value: '40%' },
        { label: '重复问题处理', value: '减少85%' },
        { label: '日均节省时间', value: '4小时' },
      ],
      quote: '以前每天回复到凌晨，现在AI自动处理大部分问题，终于有时间做运营了',
      author: '团长 张女士',
    },
  },
  {
    id: 3,
    tag: '品牌',
    name: '某新锐国货美妆品牌',
    painPoint: '私域用户活跃度低，复购转化难',
    result: '社群活跃度提升120%，3个月私域GMV突破50万',
    detail: {
      background: '新锐国货品牌，线上私域用户5000+，SKU 200+',
      process: [
        '第1周：部署AI客服，接入产品知识库',
        '第2周：配置用户分层策略，个性化推荐',
        '第3周：启动自动化运营流程',
      ],
      metrics: [
        { label: '社群活跃度', value: '提升120%' },
        { label: '私域GMV', value: '突破50万/季' },
        { label: '用户标签准确率', value: '92%' },
        { label: '人力投入', value: '减少60%' },
      ],
      quote: '小翊AI帮我们实现了千人千面的精准运营，ROI远超预期',
      author: '品牌主理人 陈先生',
    },
  },
  {
    id: 4,
    tag: 'KOL/KOC',
    name: '美妆带货达人「小C」',
    painPoint: '粉丝私信太多回复不过来，错失带货转化黄金期',
    result: '用AI处理粉丝咨询，单场直播带货GMV提升65%',
    detail: {
      background: '小红书/抖音双平台美妆达人，私域粉丝8万，月均GMV 30万',
      process: [
        '第1周：接入AI私信客服，配置产品FAQ话术',
        '第2周：训练AI学习爆款产品讲解要点',
        '第3周：AI自动引导粉丝进入带货页面，人工仅做深度答疑',
      ],
      metrics: [
        { label: '私信回复率', value: '35% → 98%' },
        { label: '单场直播GMV', value: '提升65%' },
        { label: '日均节省回复时间', value: '3小时' },
        { label: '粉丝转化率', value: '提升28%' },
      ],
      quote: '以前私信根本回不完，现在AI帮我把意向客户都筛选出来了，带货效率翻倍',
      author: '美妆博主 小C',
    },
  },
  {
    id: 5,
    tag: 'KOL/KOC',
    name: '素人KOC「阿雅」',
    painPoint: '粉丝5000不算多，但咨询量已超出精力',
    result: '借助AI实现精准种草，月副业收入从2000增至8500',
    detail: {
      background: '小红书素人博主，专注平价美妆测评，私域粉丝5000，开通小清单带货3个月',
      process: [
        '第1周：配置AI自动回复，专注种草笔记产出',
        '第2周：AI根据粉丝肤质推荐合适产品',
        '第3周：AI辅助生成个性化测评回复，提升粉丝信任度',
      ],
      metrics: [
        { label: '月副业收入', value: '2000 → 8500元' },
        { label: '带货成交额', value: '月增320%' },
        { label: '粉丝活跃度', value: '提升45%' },
        { label: '每日运营时间', value: '减少2小时' },
      ],
      quote: '没想到KOC也能靠AI把带货做起来，现在副业收入已经超过主业了',
      author: '素人博主 阿雅',
    },
  },
]

export const FAQS = [
  {
    q: '小翊AI适合什么类型的商家？',
    a: '小翊AI主要服务美妆行业商家，包括实体店、私域团购团长、小众美妆品牌和电商小店主。只要您有私域运营需求，我们都能提供针对性的解决方案。',
  },
  {
    q: '接入需要多长时间？',
    a: '极速5分钟即可完成基础接入。我们提供企业微信一键对接，无需下载任何APP。专属客服会在1分钟内添加您的企微，手把手指导上线。',
  },
  {
    q: '如何收费？',
    a: '我们提供免费试用期，让您先体验效果再决定。正式版本按月订阅，根据客服坐席数和功能模块灵活选择，最低每月仅需几百元。',
  },
  {
    q: '数据安全如何保障？',
    a: '我们采用HTTPS加密传输、数据脱敏处理，严格遵守《个人信息保护法》。所有数据仅用于为您提供服务，绝不与第三方共享。',
  },
  {
    q: '夜间AI客服准确率如何？',
    a: '经过持续优化，AI客服对常见问题的回复准确率达到95%以上。遇到复杂问题会自动转人工处理，确保客户体验不受影响。',
  },
  {
    q: '能否支持多个社群同时管理？',
    a: '完全支持。小翊AI可以同时管理数十个社群，自动回复、订单同步、活跃维护一站式搞定，让您从繁琐的重复工作中解放出来。',
  },
]

export const FEATURES_DATA = [
  {
    title: 'AI 智能客服',
    subtitle: '24小时在线，永不休息',
    items: ['自动回复客户咨询', '夜间值守不丢客', '多轮对话理解意图', '智能话术推荐'],
    icon: 'bot' as const,
  },
  {
    title: '私域运营助手',
    subtitle: '精细化运营提效利器',
    items: ['社群自动化管理', '活动智能推送', '用户分层精准触达', '复购提醒自动跟进'],
    icon: 'users' as const,
  },
  {
    title: '数据看板',
    subtitle: '数据驱动科学决策',
    items: ['人力成本节省统计', '转化率提升数据', 'ROI 实时分析', '多维度数据报表'],
    icon: 'chart' as const,
  },
  {
    title: '一键集成',
    subtitle: '5分钟极速上手',
    items: ['企业微信无缝对接', '无需下载任何APP', '可视化配置界面', '专属客服全程指导'],
    icon: 'zap' as const,
  },
]

export const SOLUTIONS_DATA = [
  {
    id: 'retail',
    title: '美妆实体店私域解决方案',
    target: '有实体门店的美妆商家',
    painPoints: ['店员下班后客户咨询无人回复', '人工跟进效率低，易出错', '客户数据分散，难以精细化运营'],
    solutions: ['AI客服24小时值守，夜间咨询不丢失', '自动标签客户，精准推荐产品', '一体化管理，提升人效3倍'],
    deliverables: ['AI客服系统账号', '专属话术库配置', '1对1上线培训'],
    color: 'primary' as const,
  },
  {
    id: 'group-buy',
    title: '美妆私域团购解决方案',
    target: '社区团购团长、私域代购',
    painPoints: ['同时服务多个社群，回复不过来', '重复问题多，占用大量时间', '订单跟踪混乱，易漏单'],
    solutions: ['AI自动回复常见问题', '订单状态自动同步', '社群活跃工具包'],
    deliverables: ['AI客服系统账号', '团购话术模板', '订单管理工具'],
    color: 'secondary' as const,
  },
  {
    id: 'brand',
    title: '美妆品牌解决方案',
    target: '小众美妆品牌、电商小店',
    painPoints: ['私域用户活跃度低', '转化链路长，流失严重', '缺乏精细化运营能力'],
    solutions: ['智能用户分层和个性化触达', '自动化营销流程', '数据驱动的精准运营'],
    deliverables: ['AI客服系统账号', '品牌话术定制', '数据分析看板'],
    color: 'trust' as const,
  },
]

export const CHATBOT_QA: Record<string, string> = {
  '如何收费？': '我们提供灵活的订阅方案：\n\n🌟 基础版：￥399/月，含1个AI客服坐席\n💎 专业版：￥899/月，含3个坐席+数据看板\n👑 旗舰版：￥1,999/月，无限坐席+全功能\n\n现在申请试用可享7天免费体验！',
  '多久能上手？': '极速上手！\n\n⚡ 5分钟完成基础接入\n📱 企业微信一键对接\n🎓 专属客服1对1指导\n📖 完整操作教程+视频\n\n大部分商家当天就能正式使用！',
  '适合哪些商家？': '小翊AI专为美妆行业设计：\n\n💄 美妆实体店 — 解决夜间丢客问题\n🛒 私域团购团长 — 多社群高效管理\n✨ 美妆品牌方 — 精细化私域运营\n🏪 电商小店主 — 降本增效\n\n只要您有私域运营需求，我们都能帮到您！',
  '有成功案例吗？': '当然有！以下是部分内测商家的真实数据：\n\n📊 某美妆集合店：夜间流失率从60%降至15%\n📈 社区团购团长：月GMV增长40%\n💰 国货品牌：3个月私域GMV突破50万\n\n更多案例可以查看"客户案例"页面了解详情。',
  '试用是免费的吗？': '是的！\n\n🎁 提交申请后即可获得7天免费试用\n🔑 生成专属邀请码，立即开通\n💬 AI客服1分钟内添加您的企微\n📚 提供完整使用教程\n\n试用期间全功能开放，满意再付费！',
}

export const PARTNER_BENEFITS = [
  { title: '高额返佣', desc: '最高30%佣金比例', icon: 'coins' as const },
  { title: '官方支持', desc: '提供全套营销素材', icon: 'shield' as const },
  { title: '培训赋能', desc: '定期产品培训', icon: 'graduation' as const },
  { title: '区域保护', desc: '独家区域代理权', icon: 'map' as const },
]
