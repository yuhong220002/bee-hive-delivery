type ReplyStyle = 'business' | 'friendly' | 'cold'

type ReplyStyleSelectorProps = {
  value: ReplyStyle
  onChange: (style: ReplyStyle) => void
}

const REPLY_STYLES: Array<{ key: ReplyStyle; label: string; description: string }> = [
  { key: 'business', label: '商务', description: '专业但不生硬，优先使用品牌口吻' },
  { key: 'friendly', label: '亲切', description: '热情友好，像朋友一样与客户交流' },
  { key: 'cold', label: '冷淡', description: '简洁直接，专注于解决问题' },
]

function ReplyStyleSelector({ value, onChange }: ReplyStyleSelectorProps) {
  return (
    <div className="space-y-2">
      <div className="grid grid-cols-3 gap-2">
        {REPLY_STYLES.map((style) => {
          const isActive = value === style.key
          return (
            <button
              key={style.key}
              type="button"
              onClick={() => onChange(style.key)}
              className={`rounded-lg border px-3 py-2.5 text-left transition ${
                isActive
                  ? 'border-primary bg-brand-soft text-primary'
                  : 'border-border/70 bg-white text-foreground hover:border-primary/50 hover:bg-muted/50'
              }`}
            >
              <p className={`text-sm font-semibold ${isActive ? 'text-primary' : 'text-foreground'}`}>
                {style.label}
              </p>
              <p className={`mt-0.5 text-xs ${isActive ? 'text-primary/70' : 'text-muted-foreground'}`}>
                {style.description}
              </p>
            </button>
          )
        })}
      </div>
    </div>
  )
}

export default ReplyStyleSelector
export type { ReplyStyle }
