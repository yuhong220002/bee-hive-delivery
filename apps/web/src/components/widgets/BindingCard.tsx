import { AlertCircle, CheckCircle, MessageSquare } from 'lucide-react'

type BindingStatus = 'bound' | 'unbound'

type BindingCardProps = {
  status: BindingStatus
  account?: string
  onBind?: () => void
  onUnbind?: () => void
}

function BindingCard({ status, account, onBind, onUnbind }: BindingCardProps) {
  const isBound = status === 'bound'

  return (
    <div className="rounded-xl border border-border/80 bg-white p-4">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className={`flex h-10 w-10 items-center justify-center rounded-lg ${isBound ? 'bg-success/12 text-success' : 'bg-muted text-muted-foreground'}`}>
            <MessageSquare className="h-5 w-5" />
          </div>
          <div>
            <p className="text-sm font-semibold text-foreground">企业微信账号</p>
            {isBound && account ? (
              <p className="mt-0.5 text-xs text-muted-foreground">{account}</p>
            ) : (
              <p className="mt-0.5 text-xs text-muted-foreground">绑定后可使用企业微信接待客户</p>
            )}
          </div>
        </div>

        <div className="flex items-center gap-2">
          {isBound ? (
            <>
              <div className="flex items-center gap-1.5 rounded-full bg-success/12 px-3 py-1.5 text-sm font-medium text-success">
                <CheckCircle className="h-4 w-4" />
                已绑定
              </div>
              {onUnbind && (
                <button
                  type="button"
                  onClick={onUnbind}
                  className="text-sm text-muted-foreground hover:text-destructive"
                >
                  解绑
                </button>
              )}
            </>
          ) : (
            <button
              type="button"
              onClick={onBind}
              className="flex items-center gap-1.5 rounded-full bg-primary px-4 py-1.5 text-sm font-medium text-primary-foreground hover:bg-primary/90"
            >
              <AlertCircle className="h-4 w-4" />
              立即绑定
            </button>
          )}
        </div>
      </div>
    </div>
  )
}

export default BindingCard
