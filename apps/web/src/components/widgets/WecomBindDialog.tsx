import { useEffect } from 'react'
import { MessageSquare, AlertCircle, Info } from 'lucide-react'
import Dialog from './Dialog'

type WecomBindDialogProps = {
  open: boolean
  onClose: () => void
  onSuccess?: () => void
}

function WecomBindDialog({ open, onClose, onSuccess }: WecomBindDialogProps) {
  useEffect(() => {
    if (open) {
      // reset state if needed
    }
  }, [open])

  const handleConfirm = () => {
    onSuccess?.()
    onClose()
  }

  return (
    <Dialog
      open={open}
      onClose={onClose}
      title="绑定企业微信账号"
      footer={
        <button
          type="button"
          onClick={handleConfirm}
          className="rounded-md bg-primary px-6 py-2 text-sm font-medium text-primary-foreground hover:bg-primary/90"
        >
          确认
        </button>
      }
    >
      <div className="space-y-5">
        {/* 顶部说明 */}
        <div className="flex items-start gap-3 rounded-lg bg-primary/5 p-4">
          <MessageSquare className="h-5 w-5 shrink-0 text-primary mt-0.5" />
          <div>
            <p className="text-sm font-medium text-foreground">绑定企业微信</p>
            <p className="mt-1 text-xs text-muted-foreground leading-relaxed">
              绑定的企业微信将被 AI 接管，作为您的专属客服助手，自动接待客户咨询、智能推荐产品、精准打标客户，实现24小时不间断服务。
            </p>
          </div>
        </div>

        {/* 席位资源提示 */}
        <div className="flex items-start gap-3 rounded-lg border border-warning/30 bg-warning/5 p-3">
          <Info className="h-4 w-4 shrink-0 text-warning mt-0.5" />
          <div>
            <p className="text-sm font-medium text-foreground">席位资源提醒</p>
            <p className="mt-0.5 text-xs text-muted-foreground">
              绑定企业微信账号需要消耗套餐内席位资源，当前席位：<span className="font-semibold text-foreground">1/1</span>
            </p>
          </div>
        </div>

        {/* 客服协助 */}
        <div className="flex items-start gap-3 rounded-lg border border-border/60 bg-muted/20 p-3">
          <div className="flex h-20 w-20 shrink-0 items-center justify-center rounded-lg border border-border/50 bg-white">
            <img
              src="/images/wecom-qr.png"
              alt="企业微信客服"
              className="h-full w-full rounded-lg object-contain"
              onError={(e) => {
                ;(e.target as HTMLImageElement).style.display = 'none'
              }}
            />
          </div>
          <div className="flex-1">
            <p className="text-sm font-medium text-foreground">绑定 AI 企微助手</p>
            <p className="mt-1 text-xs text-muted-foreground leading-relaxed">
              请联系小翊专属客服协助您处理
            </p>
          </div>
        </div>

        {/* 重要提醒 */}
        <div className="flex items-start gap-3 rounded-lg border border-destructive/30 bg-destructive/5 p-3">
          <AlertCircle className="h-4 w-4 shrink-0 text-destructive mt-0.5" />
          <div>
            <p className="text-sm font-medium text-destructive">重要提醒</p>
            <p className="mt-0.5 text-xs text-destructive/80 leading-relaxed">
              请勿在 iPad、PC、Mac 等电脑上登录该绑定的企业微信账号，以免运行异常。账号仅限在企业微信手机 App 上使用。
            </p>
          </div>
        </div>
      </div>
    </Dialog>
  )
}

export default WecomBindDialog
