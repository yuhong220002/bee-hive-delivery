import type { AiReplyStyle } from '@/lib/aiReplyStyleService'

type ReplyStyleOption = Pick<AiReplyStyle, 'styleCode' | 'styleName' | 'description' | 'stylePrompt'>

type ReplyStyleSelectorProps = {
  options: ReplyStyleOption[]
  value: string | null
  onChange: (styleCode: string | null) => void
  loading?: boolean
  disabled?: boolean
  errorMessage?: string | null
}

function ReplyStyleSelector({
  options,
  value,
  onChange,
  loading = false,
  disabled = false,
  errorMessage = null,
}: ReplyStyleSelectorProps) {
  const activeStyle = options.find((s) => s.styleCode === value)

  if (loading) {
    return (
      <div className="space-y-2">
        <p className="text-sm text-muted-foreground">加载中…</p>
      </div>
    )
  }

  if (errorMessage) {
    return (
      <div className="space-y-2">
        <p className="text-sm text-destructive">{errorMessage}</p>
      </div>
    )
  }

  if (options.length === 0) {
    return (
      <div className="space-y-2">
        <p className="text-sm text-muted-foreground">暂无可用的回复风格</p>
      </div>
    )
  }

  return (
    <div className="space-y-2">
      <div className="flex flex-wrap items-center gap-2">
        {options.map((style) => {
          const isActive = value === style.styleCode
          return (
            <button
              key={style.styleCode}
              type="button"
              disabled={disabled}
              onClick={() => onChange(style.styleCode)}
              className={`shrink-0 rounded-lg border px-3 py-2.5 text-left transition ${
                isActive
                  ? 'border-primary bg-brand-soft text-primary'
                  : 'border-border/70 bg-white text-foreground hover:border-primary/50 hover:bg-muted/50'
              } ${disabled ? 'cursor-not-allowed opacity-50' : ''}`}
            >
              <p className={`text-sm font-semibold ${isActive ? 'text-primary' : 'text-foreground'}`}>
                {style.styleName}
              </p>
              {style.description && (
                <p className={`mt-0.5 text-xs ${isActive ? 'text-primary/70' : 'text-muted-foreground'}`}>
                  {style.description}
                </p>
              )}
            </button>
          )
        })}
      </div>
      {activeStyle?.stylePrompt && (
        <div className="rounded-lg border border-primary/20 bg-primary/5 px-3 py-2">
          <p className="text-xs text-muted-foreground">示例：</p>
          <p className="mt-0.5 text-sm italic text-foreground/80">{activeStyle.stylePrompt}</p>
        </div>
      )}
    </div>
  )
}

export default ReplyStyleSelector
