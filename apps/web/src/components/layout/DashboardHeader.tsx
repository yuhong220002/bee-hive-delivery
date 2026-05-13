import { useEffect, useRef, useState } from 'react'
import { ChevronDown, LogOut } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { clearAuthSession, getAuthorizationHeaders } from '@/lib/auth'
import type { NavItem } from '@/types'
import BrandMark from './BrandMark'

type DashboardHeaderProps = {
  activeItem: NavItem
}

function DashboardHeader({ activeItem }: DashboardHeaderProps) {
  const navigate = useNavigate()
  const [accountOpen, setAccountOpen] = useState(false)
  const accountRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    const handlePointerDown = (event: MouseEvent) => {
      const target = event.target as Node

      if (accountRef.current && !accountRef.current.contains(target)) {
        setAccountOpen(false)
      }
    }

    document.addEventListener('mousedown', handlePointerDown)
    return () => document.removeEventListener('mousedown', handlePointerDown)
  }, [])

  const handleLogout = () => {
    void fetch('/api/admin/v1/auth/logout', {
      method: 'POST',
      headers: getAuthorizationHeaders() as HeadersInit,
    })
    clearAuthSession()
    navigate('/login', { replace: true })
  }

  return (
    <header className="relative mb-2 flex shrink-0 flex-col gap-2 border-b border-border/80 pb-2 md:min-h-[64px] md:pb-2">
      <div className="flex items-center gap-3 md:pr-[340px]">
        <div className="rounded-md bg-brand-soft p-2 md:hidden">
          <BrandMark />
        </div>
        <div>
          <p className="text-[20px] font-semibold leading-7 text-foreground">{activeItem.label}</p>
          <p className="mt-1 text-xs leading-[18px] text-muted-foreground">{activeItem.description}</p>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-2 md:absolute md:right-0 md:top-0 md:flex-nowrap">
        <div ref={accountRef} className="relative">
          <button
            type="button"
            onClick={() => {
              setAccountOpen((current) => !current)
            }}
            className={`flex h-[42px] items-center gap-2 rounded-md border px-2.5 text-left transition ${
              accountOpen ? 'border-primary/25 bg-brand-soft/60' : 'border-border/70 bg-white hover:bg-muted/40'
            }`}
          >
            <div className="flex h-8 w-8 items-center justify-center rounded-md bg-[linear-gradient(135deg,hsl(249_100%_67%),hsl(212_100%_62%),hsl(162_100%_50%))] text-xs font-semibold text-white">
              翊
            </div>
            <div className="pr-2">
              <p className="text-xs font-semibold text-foreground">杭州镜屿美妆</p>
              <p className="text-[11px] text-muted-foreground">系统管理员</p>
            </div>
            <ChevronDown className={`h-3.5 w-3.5 text-muted-foreground transition ${accountOpen ? 'rotate-180' : ''}`} />
          </button>
          {accountOpen ? (
            <div className="absolute right-0 top-[48px] z-20 w-[220px] rounded-lg border border-border/70 bg-white p-2 shadow-card">
              <button
                type="button"
                onClick={() => { setAccountOpen(false); navigate('/profile') }}
                className="w-full rounded-md px-3 py-2 text-left text-[12px] font-medium text-foreground hover:bg-muted/40"
              >
                账号信息
              </button>
              <button
                type="button"
                onClick={() => { setAccountOpen(false); navigate('/permissions') }}
                className="w-full rounded-md px-3 py-2 text-left text-[12px] font-medium text-foreground hover:bg-muted/40"
              >
                权限与安全
              </button>
              <div className="my-1 border-t border-border/70" />
              <button
                type="button"
                onClick={handleLogout}
                className="flex w-full items-center gap-2 rounded-md px-3 py-2 text-left text-[12px] font-medium text-destructive hover:bg-destructive/5"
              >
                <LogOut className="h-4 w-4" />
                退出登录
              </button>
            </div>
          ) : null}
        </div>
      </div>
    </header>
  )
}

export default DashboardHeader
