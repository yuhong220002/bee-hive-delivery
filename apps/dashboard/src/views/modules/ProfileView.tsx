import { useState } from 'react'
import { Eye, EyeOff, Lock, Shield, User } from 'lucide-react'
import Dialog from '@/components/widgets/Dialog'

function ProfileView() {
  const [showPassword, setShowPassword] = useState(false)
  const [dialogOpen, setDialogOpen] = useState(false)

  const userInfo = [
    { label: '当前账号', value: 'young@xiaoyi.ai' },
    { label: '所属组织', value: '杭州镜屿美妆运营中心' },
    { label: '角色权限', value: '系统管理员', badge: 'admin' },
    { label: '安全状态', value: '近7天无异常登录', status: 'safe' },
  ]

  return (
    <div className="space-y-4">
      <div className="rounded-lg border border-border/80 bg-white p-4">
        <div className="mb-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <div className="flex h-10 w-10 items-center justify-center rounded-full bg-primary/10">
              <User className="h-5 w-5 text-primary" />
            </div>
            <div>
              <p className="text-sm font-semibold text-foreground">young@xiaoyi.ai</p>
              <p className="text-xs text-muted-foreground">系统管理员</p>
            </div>
          </div>
          <button
            onClick={() => setDialogOpen(true)}
            className="flex items-center gap-1.5 rounded-md border border-border/70 bg-white px-3 py-1.5 text-xs font-medium text-foreground hover:bg-muted/50"
          >
            <Lock className="h-3.5 w-3.5" />
            修改密码
          </button>
        </div>
        <div className="space-y-2">
          {userInfo.map((item) => (
            <div key={item.label} className="flex items-center justify-between py-1.5">
              <span className="text-xs text-muted-foreground">{item.label}</span>
              <div className="flex items-center gap-2">
                {item.badge && (
                  <span className="rounded-full bg-primary/12 px-2 py-0.5 text-[10px] font-medium text-primary">
                    {item.value}
                  </span>
                )}
                {item.status === 'safe' && (
                  <span className="flex items-center gap-1 text-[10px] text-success">
                    <Shield className="h-3 w-3" />
                    {item.value}
                  </span>
                )}
                {!item.badge && !item.status && (
                  <span className="text-xs font-medium text-foreground">{item.value}</span>
                )}
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="rounded-lg border border-border/80 bg-white p-4">
        <p className="mb-3 text-xs font-semibold text-foreground">权限说明</p>
        <div className="space-y-2">
          <PermissionItem label="全部模块访问" description="可访问所有功能模块和配置" />
          <PermissionItem label="用户管理" description="查看和管理用户信息、标签" />
          <PermissionItem label="AI客服配置" description="配置AI回复风格、知识库、接管规则" />
          <PermissionItem label="运营分析" description="查看运营数据和趋势分析" />
          <PermissionItem label="系统设置" description="组织设置、企微绑定、权限管理" />
        </div>
      </div>

      <div className="rounded-lg border border-border/80 bg-white p-4">
        <p className="mb-3 text-xs font-semibold text-foreground">安全设置</p>
        <div className="space-y-2">
          <SecurityItem label="账号安全" value="正常" status="safe" />
          <SecurityItem label="登录密码" value="已设置" status="safe" />
          <SecurityItem label="两步验证" value="未开启" status="warning" />
          <SecurityItem label="登录日志" value="查看" status="normal" />
        </div>
      </div>

      <Dialog
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        title="修改密码"
        footer={
          <>
            <button
              type="button"
              onClick={() => setDialogOpen(false)}
              className="rounded-md border border-border/70 bg-white px-4 py-2 text-sm font-medium text-foreground hover:bg-muted/50"
            >
              取消
            </button>
            <button
              type="button"
              onClick={() => setDialogOpen(false)}
              className="rounded-md bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90"
            >
              确认修改
            </button>
          </>
        }
      >
        <div className="space-y-4">
          <div className="space-y-1.5">
            <label className="text-xs font-medium text-muted-foreground">当前密码</label>
            <div className="relative">
              <input
                type={showPassword ? 'text' : 'password'}
                placeholder="请输入当前密码"
                className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none"
              />
              <button
                type="button"
                onClick={() => setShowPassword(!showPassword)}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground hover:text-foreground"
              >
                {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
              </button>
            </div>
          </div>
          <div className="space-y-1.5">
            <label className="text-xs font-medium text-muted-foreground">新密码</label>
            <input
              type="password"
              placeholder="请输入新密码"
              className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none"
            />
          </div>
          <div className="space-y-1.5">
            <label className="text-xs font-medium text-muted-foreground">确认新密码</label>
            <input
              type="password"
              placeholder="请再次输入新密码"
              className="w-full rounded-lg border border-border/70 bg-muted/30 px-3 py-2 text-sm focus:border-primary focus:outline-none"
            />
          </div>
        </div>
      </Dialog>
    </div>
  )
}

function PermissionItem({ label, description }: { label: string; description: string }) {
  return (
    <div className="flex items-center justify-between rounded-md bg-muted/30 px-3 py-2">
      <div>
        <p className="text-xs font-medium text-foreground">{label}</p>
        <p className="text-[10px] text-muted-foreground">{description}</p>
      </div>
      <Shield className="h-4 w-4 text-success" />
    </div>
  )
}

function SecurityItem({ label, value, status }: { label: string; value: string; status: 'safe' | 'warning' | 'normal' }) {
  return (
    <div className="flex items-center justify-between rounded-md bg-muted/30 px-3 py-2">
      <span className="text-xs text-foreground">{label}</span>
      <div className="flex items-center gap-2">
        <span className={`text-xs ${status === 'warning' ? 'text-warning' : status === 'safe' ? 'text-success' : 'text-muted-foreground'}`}>
          {value}
        </span>
        {status === 'safe' && <Shield className="h-3 w-3 text-success" />}
        {status === 'warning' && <Lock className="h-3 w-3 text-warning" />}
      </div>
    </div>
  )
}

export default ProfileView
