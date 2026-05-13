import { useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { Menu, Moon, Sun, X } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { NAV_ITEMS } from '@/data/content'
import { cn } from '@/lib/utils'

interface HeaderProps {
  theme: 'light' | 'dark'
  logoSrc: string
  onToggleTheme: () => void
}

export default function Header({ theme, logoSrc, onToggleTheme }: HeaderProps) {
  const [mobileOpen, setMobileOpen] = useState(false)
  const location = useLocation()

  return (
    <header className="fixed top-0 left-0 right-0 z-50 border-b border-border/60 bg-card/75 backdrop-blur-xl supports-[backdrop-filter]:bg-card/60">
      <div className="container mx-auto px-4 md:px-8">
        <div className="flex items-center justify-between h-16">
          <Link to="/" className="flex items-center">
            <img
              src={logoSrc}
              alt="小翊AI"
              className={cn('w-auto', theme === 'dark' ? 'h-12 md:h-14' : 'h-9 md:h-10')}
            />
          </Link>

          <nav className="hidden lg:flex items-center gap-1">
            {NAV_ITEMS.map((item) => (
              <Link
                key={item.href}
                to={item.href}
                className={cn(
                  'px-3.5 py-2 rounded-lg text-sm font-medium transition-colors duration-200',
                  location.pathname === item.href
                    ? 'bg-primary/10 text-primary'
                    : 'text-muted-foreground hover:bg-accent hover:text-foreground'
                )}
              >
                {item.label}
              </Link>
            ))}
          </nav>

          <div className="hidden lg:flex items-center gap-3">
            <button
              type="button"
              aria-label={theme === 'light' ? '切换到深色模式' : '切换到浅色模式'}
              onClick={onToggleTheme}
              className="inline-flex h-10 w-10 items-center justify-center rounded-lg border border-border bg-background/70 text-muted-foreground transition-colors hover:text-foreground hover:border-primary/30"
            >
              {theme === 'light' ? <Moon className="w-4.5 h-4.5" /> : <Sun className="w-4.5 h-4.5" />}
            </button>
            <Link to="/trial">
              <Button variant="gradient" size="default">免费试用</Button>
            </Link>
          </div>

          <div className="lg:hidden flex items-center gap-2">
            <button
              type="button"
              aria-label={theme === 'light' ? '切换到深色模式' : '切换到浅色模式'}
              onClick={onToggleTheme}
              className="inline-flex h-10 w-10 items-center justify-center rounded-lg border border-border bg-background/70 text-muted-foreground transition-colors hover:text-foreground"
            >
              {theme === 'light' ? <Moon className="w-4.5 h-4.5" /> : <Sun className="w-4.5 h-4.5" />}
            </button>
            <button
              className="p-2 rounded-lg hover:bg-accent transition-colors"
              onClick={() => setMobileOpen(!mobileOpen)}
            >
              {mobileOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
            </button>
          </div>
        </div>
      </div>

      {mobileOpen && (
        <div className="lg:hidden border-t border-border bg-card animate-fade-in">
          <nav className="container mx-auto px-4 py-4 space-y-1">
            {NAV_ITEMS.map((item) => (
              <Link
                key={item.href}
                to={item.href}
                className={cn(
                  'block px-4 py-2.5 rounded-lg text-sm font-medium transition-colors',
                  location.pathname === item.href
                    ? 'bg-primary/10 text-primary'
                    : 'text-muted-foreground hover:bg-accent hover:text-foreground'
                )}
                onClick={() => setMobileOpen(false)}
              >
                {item.label}
              </Link>
            ))}
            <div className="pt-3 px-4">
              <Link to="/trial" onClick={() => setMobileOpen(false)}>
                <Button variant="gradient" className="w-full">免费试用</Button>
              </Link>
            </div>
          </nav>
        </div>
      )}
    </header>
  )
}
