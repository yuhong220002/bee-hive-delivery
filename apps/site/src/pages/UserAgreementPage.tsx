import { useEffect, useState } from 'react'
import { useLocation } from 'react-router-dom'
import logoLight from '../../logo_v1.png'
import logoDark from '../../logo_dark.png'

type ThemeMode = 'light' | 'dark'
const THEME_STORAGE_KEY = 'xiaoyi-theme'

function getPreferredTheme(): ThemeMode {
  if (typeof window === 'undefined') return 'light'
  const storedTheme = window.localStorage.getItem(THEME_STORAGE_KEY)
  if (storedTheme === 'light' || storedTheme === 'dark') return storedTheme
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
}

function applyTheme(theme: ThemeMode) {
  document.documentElement.classList.toggle('dark', theme === 'dark')
}

function MiniHeader({ theme, logoSrc }: { theme: ThemeMode; logoSrc: string }) {
  return (
    <header className="sticky top-0 z-50 border-b border-border/60 bg-card/75 backdrop-blur-xl">
      <div className="container mx-auto px-4 h-14 flex items-center">
        <a href="/">
          <img src={logoSrc} alt="小翊AI" className="h-8" />
        </a>
      </div>
    </header>
  )
}

const CONTENT = `小翊AI服务协议

甲方
乙方北京化翊科技有限公司

本合同各方经平等自愿协商，根据《中华人民共和国民法典》及相关法规，签订本合同，以兹共同遵守。

1. 服务项目

乙方通过协助部署并提供专用账号的方式，向甲方提供"小翊AI"产品，产品信息如下：

产品名称：小翊AI
功能模块：小翊AI

除小翊AI外，乙方提供的服务项目还包括以下服务：

服务名称：私域运营陪跑
服务介绍：提供从策略诊断到落地的全链路陪跑服务。

服务名称：分销体系搭建
服务介绍：协助甲方搭建与线下实体店深度融合的分销网络。

服务名称：私域复购流程优化
服务介绍：深度诊断复购流程，定制自动化的复购激活策略

服务周期：自______至______，服务期届满后，除一方另有约定外，服务期自动续展。

2. 费用支付

乙方按照固定费用______收取；或按照基础费用+分成费用组成，其中基础费用______，分成费用由甲方客户通过乙方私域运营系统完成复购的，乙方按固定/阶梯比例收取分成费用（具体详见附件）。

乙方指定收款账号：
户名：北京化翊科技有限公司
账号：321150100100354942
开户行：兴业银行北京月坛支行

发票：本合同中约定的价款或交易金额为含税金额。

3. 双方权利义务

乙方应按照约定提供服务，指派专人对接，保证服务质量及响应速度。乙方应保证服务合法合规且不侵犯任何第三方的合法权益。否则应由乙方负责与第三方交涉并承担由此引起的一切法律上和经济上的责任。

为确保产品部署，甲方应指派专人对接AI服务软件的本地化部署工作，根据需求提供相关文件或开放数据接口，因甲方原因导致部署工作未按计划开展，或造成延迟的，不应视为乙方迟延交付。

双方对销售额数据有异议的，以系统后台数据记录为准。甲方承诺已获得个人信息主体授权，不存在侵犯第三方合法权利的情形。双方应严格遵守个人信息保护与数据安全相关的法律法规，发生争议的，由争议方负责解决，另一方予以必要协助。导致另一方遭受损失的，应按实际损失赔偿。

4. 使用须知

本合同及附件所约定服务项目的知识产权均为乙方（或原权利人）所有；乙方向甲方提供任何文件、信息和数据均不构成向甲方转让任何乙方知识产权。

未经乙方事先书面同意，甲方不得采取下列行动，否则视为甲方违约：
· 以任何形式将服务项目转让、许可，出售，出租给任何第三方
· 对服务项目进行修改、翻译，反向工程，反编译，反汇编或制作基于服务项目的派生作品
· 规避服务项目中嵌入的任何用户限制或使用或功能限制
· 去除服务项目中包含的任何专属权通知、标识或标注
· 对构成服务项目任何组成部分的内容进行加框或映射
· 为制作竞争服务项目，或仿制服务项目的任何创意、特征、功能或图像的目的访问服务

甲方不得将服务项目（账号）转让给第三方使用，不得对乙方软件采取反向工程、反编译等非正常使用以外的措施。甲方及甲方用户仅能出于自身工作需要使用；不得将乙方产品/服务及其所产生的内容、成果用于向不特定的第三方提供服务。

甲方或甲方用户应妥善保管账号、密码。如因账号、密码泄露导致第三方不当使用的，乙方不承担责任。

5. 保密

双方应保证对在讨论、签订、履行本合同过程中所获悉的属于对方的且无法自公开渠道的文件及资料（包括但不限于商业秘密，公司计划、运营活动、财务信息、技术信息、经营信息及其他商业秘密）予以保密。未经另一方同意，不得超出本合同约定的目的和范围使用该商业秘密，不得向任何第三方泄露该商业秘密的全部或部分内容。

上述保密义务，在本合同终止或解除之后仍需履行。

6. 违约责任

甲方无理由逾期付款的，每逾期一日，应按逾期金额的万分之五向乙方支付违约金。甲方逾期付款超过15日的乙方有权解除本合同，并要求承担违约责任。

乙方不能正常提供服务的，应采取相应延长使用期限等方式对甲方予以赔偿。乙方不能正常提供服务超过15日的甲方有权解除本合同，并要求退还相应服务费用。

甲方使用乙方服务造成损害时，乙方承担的责任最多不超过服务费用的2倍，但因乙方存在故意或侵害第三方知识产权引起的赔偿除外。违约金不足以弥补损失的，违约方应赔偿守约方全部损失。

7. 其他约定

不可抗力指在本合同签署后发生的、本合同签署时不能预见的、其发生与后果是无法避免或克服的、妨碍任何一方全部或部分履约的所有事件。

确认签约能力：双方确认具备签订及履行本合同的能力与相应资质，并已经获得各自章程规定的授权及利害关系人的同意以签署本合同。

8. 合同联系方式

甲方联系人：______乙方联系人：______
地址：______地址：______
手机：______手机：______
电子邮箱：______电子邮箱：______

通过电子邮箱及其它电子方式送达时，发出之日即视为有效送达。一方变更联系方式，应以书面形式通知对方；否则，该联系方式仍视为有效，由未通知方承担由此而引起的相关责任。

9. 争议解决

本协议及其全部附件的解释、履行等均适用中华人民共和国法律法规。双方对本协议若有争议，应本着友好协商的原则加以解决，如协商不成，可向乙方所在地人民法院提起诉讼。

10. 附则

本协议附件是本协议不可分割的组成部分，具有法律效力。如有未尽事宜，双方协商一致后另行签订补充协议。本协议自甲乙双方盖章之日起生效。本协议一式贰份，甲方执壹份，乙方执壹份，具有同等法律效力。

签订时间：______年______月______日

甲方（盖章）：______
法定代表人或授权代表：______

乙方（盖章）：北京化翊科技有限公司
法定代表人或授权代表：______`

export default function UserAgreementPage() {
  const [theme] = useState<ThemeMode>(getPreferredTheme)
  const activeLogo = theme === 'dark' ? logoDark : logoLight

  useEffect(() => {
    applyTheme(theme)
  }, [theme])

  return (
    <div className="min-h-screen bg-background">
      <MiniHeader theme={theme} logoSrc={activeLogo} />
      <main className="container mx-auto max-w-3xl px-4 py-10">
        <h1 className="text-2xl font-bold text-foreground mb-2">小翊AI服务协议</h1>
        <p className="text-xs text-muted-foreground mb-8">生效日期：2026年3月31日</p>
        <div className="space-y-4 text-sm leading-relaxed text-foreground/80">
          {CONTENT.split('\n\n').map((para, i) => {
            if (para.startsWith('1.') || para.startsWith('2.') || para.startsWith('3.') || para.startsWith('4.') || para.startsWith('5.') || para.startsWith('6.') || para.startsWith('7.') || para.startsWith('8.') || para.startsWith('9.') || para.startsWith('10.')) {
              return <p key={i} className="font-semibold text-foreground mt-6 mb-2">{para}</p>
            }
            if (para.startsWith('·')) {
              return <ul key={i} className="list-disc list-inside space-y-1">{para.split('\n').map((item, j) => <li key={j}>{item.replace('·', '').trim()}</li>)}</ul>
            }
            return <p key={i}>{para}</p>
          })}
        </div>
      </main>
    </div>
  )
}
