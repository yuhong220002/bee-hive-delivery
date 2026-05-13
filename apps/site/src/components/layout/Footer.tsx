import { Link } from 'react-router-dom'
import { Mail, MapPin } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { NAV_ITEMS } from '@/data/content'

interface FooterProps {
  logoSrc: string
}

export default function Footer({ logoSrc }: FooterProps) {
  return (
    <footer className="bg-background text-foreground transition-colors duration-300">
      <section className="bg-gradient-hero">
        <div className="container mx-auto px-4 md:px-8 py-16 text-center">
          <h2 className="text-h1 text-primary-foreground mb-4">准备好降本增效了吗？</h2>
          <p className="text-body-lg text-primary-foreground/82 mb-8 max-w-xl mx-auto">
            立即申请免费试用，让小翊AI帮您实现24小时智能私域运营
          </p>
          <Link to="/trial">
            <Button variant="hero" size="xl">立即免费试用</Button>
          </Link>
        </div>
      </section>

      <div className="border-t border-border bg-gradient-subtle">
        <div className="container mx-auto px-4 md:px-8 py-12">
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-8">
            <div className="lg:col-span-1">
              <Link to="/" className="inline-flex items-center mb-4">
                <img src={logoSrc} alt="小翊AI" className="h-10 w-auto" />
              </Link>
              <p className="text-sm text-muted-foreground leading-relaxed">
                专注美妆行业私域运营AI解决方案，帮助商家降低人力成本、提升转化效率。
              </p>
            </div>

            <div>
              <h4 className="text-sm font-semibold text-foreground mb-4">快速导航</h4>
              <ul className="space-y-2">
                {NAV_ITEMS.map((item) => (
                  <li key={item.href}>
                    <Link to={item.href} className="text-sm text-muted-foreground hover:text-primary transition-colors">
                      {item.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>

            <div>
              <h4 className="text-sm font-semibold text-foreground mb-4">联系我们</h4>
              <ul className="space-y-3">
                <li className="flex items-center gap-2 text-sm text-muted-foreground">
                  <Mail className="w-4 h-4 shrink-0 text-primary" />
                  business@xiaoyi.ai
                </li>
                <li className="flex items-center gap-2 text-sm text-muted-foreground">
                  <Mail className="w-4 h-4 shrink-0 text-primary" />
                  support@xiaoyi.ai
                </li>
                <li className="flex items-start gap-2 text-sm text-muted-foreground">
                  <MapPin className="w-4 h-4 shrink-0 mt-0.5 text-primary" />
                  北京市朝阳区龙辉大厦12016
                </li>
              </ul>
            </div>

            <div>
              <h4 className="text-sm font-semibold text-foreground mb-4">关注我们</h4>
              <div className="w-32 rounded-2xl bg-white p-2 shadow-card ring-1 ring-border">
                <img src="/images/wecom-qr.png" alt="企业微信二维码" className="w-full h-auto rounded-xl" />
              </div>
              <p className="mt-3 text-[11px] text-muted-foreground">企微客服</p>
            </div>
          </div>

          <div className="mt-12 pt-6 border-t border-border flex flex-col md:flex-row items-center justify-between gap-4">
            <p className="text-xs text-muted-foreground">
              © 2026 小翊AI. All rights reserved.
            </p>
            <div className="flex items-center gap-4">
              <a href="#" className="text-xs text-muted-foreground hover:text-primary transition-colors">隐私政策</a>
              <a href="#" className="text-xs text-muted-foreground hover:text-primary transition-colors">用户协议</a>
              <span className="text-xs text-muted-foreground/70">ICP备案号预留</span>
            </div>
          </div>
        </div>
      </div>
    </footer>
  )
}
