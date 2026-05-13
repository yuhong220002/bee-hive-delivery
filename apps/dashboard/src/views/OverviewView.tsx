import { useState, useRef, useEffect } from 'react'
import { SendHorizonal } from 'lucide-react'

const STAT_BUBBLES = [
  { label: '总用户数', value: '24,473', suffix: '人' },
  { label: '复购用户数', value: '8,642', suffix: '人' },
  { label: '成单金额', value: '¥128.6', suffix: '万' },
]

const SKILLS = ['单点突破', '行业常模', '私域运营7步法', '策略洞察', '实时分析', '趋势预测', '专家库']

type Message = {
  id: string
  role: 'user' | 'ai'
  content: string
}

function OverviewView() {
  const [inputValue, setInputValue] = useState('')
  const [messages, setMessages] = useState<Message[]>([])
  const [isChatMode, setIsChatMode] = useState(false)
  const chatEndRef = useRef<HTMLDivElement | null>(null)
  const inputRef = useRef<HTMLTextAreaElement | null>(null)

  const hasMessages = messages.length > 0

  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const handleSend = () => {
    const text = inputValue.trim()
    if (!text) return
    setMessages((prev) => [
      ...prev,
      { id: String(Date.now()), role: 'user', content: text },
      { id: String(Date.now() + 1), role: 'ai', content: '好的，我来帮您分析这个问题。基于您的私域运营数据，我建议从用户分层和触达效率两个维度入手...' },
    ])
    setInputValue('')
    if (!isChatMode) setIsChatMode(true)
    inputRef.current?.focus()
  }

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      handleSend()
    }
  }

  return (
    <div className="flex h-full flex-col">
      {/* Top section: stat bubbles + heading */}
      <div className={`shrink-0 transition-all duration-300 ${isChatMode ? 'flex items-center gap-6 py-3' : 'flex items-center justify-center gap-12 py-6'}`}>
        {STAT_BUBBLES.map((stat) => (
          <div key={stat.label} className={`flex flex-col transition-all duration-300 ${isChatMode ? 'items-start px-0' : 'items-center px-12'}`}>
            <p className={`font-medium transition-all duration-300 ${isChatMode ? 'text-[10px] text-muted-foreground/70' : 'text-sm text-muted-foreground'}`}>{stat.label}</p>
            <div className="mt-1 flex items-end gap-1">
              <p className={`font-semibold tracking-tight transition-all duration-300 ${isChatMode ? 'text-lg text-muted-foreground/60' : 'text-4xl text-foreground'}`}>{stat.value}</p>
              <span className={`font-medium transition-all duration-300 ${isChatMode ? 'text-xs text-muted-foreground/60' : 'text-lg text-muted-foreground'}`}>{stat.suffix}</span>
            </div>
            {!isChatMode && (
              <span className="mt-2 rounded-full bg-success/10 px-3 py-1 text-xs font-semibold text-success">
                近7天 +12%
              </span>
            )}
          </div>
        ))}
      </div>

      {/* Chat area */}
      <div className="flex-1 overflow-y-auto transition-all duration-300 min-h-0">
        <div className={`mx-auto w-full transition-all duration-300 ${isChatMode ? 'max-w-2xl px-4' : 'max-w-2xl px-5'}`}>
          {/* Messages */}
          {hasMessages && (
            <div className="space-y-4 py-4">
              {messages.map((msg) =>
                msg.role === 'user' ? (
                  <div key={msg.id} className="flex justify-end items-end gap-2">
                    <div className="max-w-[80%] rounded-md rounded-tr-sm bg-primary px-4 py-2.5 text-sm text-primary-foreground">
                      {msg.content}
                    </div>
                    <div className="flex shrink-0 flex-col items-center gap-0.5">
                      <div className="flex h-7 w-7 items-center justify-center rounded-full bg-[linear-gradient(135deg,hsl(249_100%_67%),hsl(212_100%_62%),hsl(162_100%_50%))] text-[10px] font-semibold text-white">
                        翊
                      </div>
                      <span className="text-[9px] text-muted-foreground">我</span>
                    </div>
                  </div>
                ) : (
                  <div key={msg.id} className="flex justify-start items-end gap-2">
                    <div className="flex shrink-0 flex-col items-center gap-0.5">
                      <div className="flex h-7 w-7 items-center justify-center rounded-full bg-[linear-gradient(135deg,hsl(249_100%_67%),hsl(212_100%_62%),hsl(162_100%_50%))] text-[10px] font-semibold text-white">
                        翊
                      </div>
                      <span className="text-[9px] text-muted-foreground">小翊</span>
                    </div>
                    <div className="max-w-[80%] rounded-md rounded-tl-sm bg-muted/60 px-4 py-2.5 text-sm text-foreground">
                      {msg.content}
                    </div>
                  </div>
                )
              )}
              <div ref={chatEndRef} />
            </div>
          )}
        </div>
      </div>

      {/* Input area */}
      <div className={`shrink-0 transition-all duration-300 ${isChatMode ? 'border-t border-border/60 bg-white/80 py-3 backdrop-blur-sm' : 'py-2'}`}>
        <div className={`mx-auto w-full transition-all duration-300 ${isChatMode ? 'max-w-2xl px-4' : 'max-w-2xl px-5'}`}>
          {!isChatMode && (
            <h2 className="mb-5 text-center text-2xl font-semibold text-foreground">
              全方位的诊断、解答您的私域运营问题
            </h2>
          )}
          <div className="relative rounded-xl border border-border/60 bg-muted/20">
            <textarea
              ref={inputRef}
              rows={3}
              value={inputValue}
              onChange={(e) => setInputValue(e.target.value)}
              onKeyDown={handleKeyDown}
              placeholder="请描述您的私域运营问题..."
              className="w-full resize-none bg-transparent px-4 py-3 pr-12 text-sm text-foreground placeholder:text-muted-foreground focus:outline-none"
            />
            <button
              type="button"
              onClick={handleSend}
              disabled={!inputValue.trim()}
              className="absolute bottom-3 right-3 flex h-8 w-8 items-center justify-center rounded-full bg-primary text-primary-foreground transition hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-40"
            >
              <SendHorizonal className="h-4 w-4" />
            </button>
          </div>

          {/* Skills — only shown when not in chat mode */}
          {!isChatMode && (
            <div className="mt-4 flex flex-wrap items-center justify-center gap-x-4 gap-y-2 text-sm text-muted-foreground">
              {SKILLS.map((skill, index) => (
                <span key={skill}>
                  {index > 0 && <span className="mr-4 text-border/40">|</span>}
                  <span className="cursor-pointer hover:text-foreground">{skill}</span>
                </span>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}

export default OverviewView
