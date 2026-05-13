import { Link } from 'react-router-dom'
import { Sparkles, Mail, MapPin, ArrowRight, Heart, Shield, Target, Rocket } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'

const VALUES = [
  { icon: Heart, title: '用户至上', desc: '一切以帮助商家降本增效为出发点' },
  { icon: Shield, title: '安全可靠', desc: '严格遵守数据安全法规，保护客户隐私' },
  { icon: Target, title: '专注美妆', desc: '深耕美妆行业，提供最懂行业的AI方案' },
  { icon: Rocket, title: '持续进化', desc: 'AI模型持续优化，越用越聪明' },
]

export default function About() {
  return (
    <div className="pt-24 pb-16">
      {/* Hero */}
      <section className="py-16 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8 text-center">
          <h1 className="text-h1 text-foreground mb-3">关于我们</h1>
          <p className="text-body-lg text-muted-foreground max-w-xl mx-auto">
            专注美妆行业，让每一位商家都能用上AI
          </p>
        </div>
      </section>

      {/* Company Introduction */}
      <section className="py-20">
        <div className="container mx-auto px-4 md:px-8">
          <div className="max-w-3xl mx-auto">
            <div className="flex items-center gap-3 mb-6">
              <div className="w-12 h-12 rounded-xl bg-gradient-primary flex items-center justify-center">
                <Sparkles className="w-6 h-6 text-primary-foreground" />
              </div>
              <div>
                <h2 className="text-h2 text-foreground">小翊AI</h2>
                <p className="text-sm text-muted-foreground">美妆私域运营AI解决方案</p>
              </div>
            </div>
            <div className="space-y-4 text-body text-muted-foreground leading-relaxed">
              <p>
                小翊AI专注于为美妆行业提供智能化私域运营解决方案。我们深知美妆商家在私域运营中面临的人力成本高、夜间客户流失、运营效率低等核心痛点，因此打造了一套AI驱动的全方位运营工具。
              </p>
              <p>
                我们的AI客服能够24小时在线值守，自动回复客户咨询、精准推荐产品、智能管理社群，帮助商家实现降本增效。从美妆实体店到私域团购团长，从新锐品牌到电商小店，我们为不同类型的商家提供针对性的解决方案。
              </p>
              <p>
                团队由资深AI工程师和美妆行业专家组成，确保产品既有前沿的技术能力，又深度理解行业需求。我们的愿景是：让每一位美妆商家都能享受到AI带来的效率革命。
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* Values */}
      <section className="py-16 bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8">
          <h2 className="text-h2 text-foreground text-center mb-10">我们的价值观</h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6 max-w-4xl mx-auto">
            {VALUES.map((v, i) => {
              const Icon = v.icon
              return (
                <Card key={i} className="border-0 shadow-card text-center hover:shadow-elevated transition-all duration-300 hover:-translate-y-1">
                  <CardContent className="p-6">
                    <div className="w-12 h-12 rounded-xl bg-primary/5 flex items-center justify-center mx-auto mb-4">
                      <Icon className="w-6 h-6 text-primary" />
                    </div>
                    <h3 className="text-base font-semibold text-foreground mb-1">{v.title}</h3>
                    <p className="text-sm text-muted-foreground">{v.desc}</p>
                  </CardContent>
                </Card>
              )
            })}
          </div>
        </div>
      </section>

      {/* Contact */}
      <section className="py-20">
        <div className="container mx-auto px-4 md:px-8">
          <div className="max-w-2xl mx-auto">
            <h2 className="text-h2 text-foreground text-center mb-10">联系我们</h2>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
              <Card className="border-0 shadow-card">
                <CardContent className="p-6">
                  <h3 className="text-base font-semibold text-foreground mb-4">商务合作</h3>
                  <div className="space-y-3">
                    <div className="flex items-center gap-3">
                      <Mail className="w-4 h-4 text-primary" />
                      <span className="text-sm text-muted-foreground">business@xiaoyi.ai</span>
                    </div>
                  </div>
                </CardContent>
              </Card>
              <Card className="border-0 shadow-card">
                <CardContent className="p-6">
                  <h3 className="text-base font-semibold text-foreground mb-4">客服咨询</h3>
                  <div className="space-y-3">
                    <div className="flex items-center gap-3">
                      <Mail className="w-4 h-4 text-primary" />
                      <span className="text-sm text-muted-foreground">support@xiaoyi.ai</span>
                    </div>
                  </div>
                </CardContent>
              </Card>
            </div>
            <div className="mt-6">
              <Card className="border-0 shadow-card">
                <CardContent className="p-6">
                  <div className="flex items-start gap-3">
                    <MapPin className="w-4 h-4 text-primary mt-0.5" />
                    <div>
                      <h3 className="text-base font-semibold text-foreground mb-1">公司地址</h3>
                      <p className="text-sm text-muted-foreground">北京市朝阳区龙辉大厦12016</p>
                    </div>
                  </div>
                </CardContent>
              </Card>
            </div>

            <div className="text-center mt-10">
              <Link to="/trial">
                <Button variant="gradient" size="lg" className="gap-2">
                  立即免费试用 <ArrowRight className="w-4 h-4" />
                </Button>
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  )
}
