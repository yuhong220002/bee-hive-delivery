import { useState, useRef, useEffect } from 'react'
import { SendHorizonal } from 'lucide-react'
import { fetchWithAuth } from '@/lib/api'

const SKILLS = ['单点突破', '行业常模', '私域运营7步法', '策略洞察', '实时分析', '趋势预测', '专家库']

type Message = {
  id: string
  role: 'user' | 'ai'
  content: string
}

type ChatResponse = {
  code: number
  message: string
  data?: {
    reply?: string
  }
}

function OverviewView() {
  const [inputValue, setInputValue] = useState('')
  const [messages, setMessages] = useState<Message[]>([])
  const [isChatMode, setIsChatMode] = useState(false)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const chatEndRef = useRef<HTMLDivElement | null>(null)
  const inputRef = useRef<HTMLTextAreaElement | null>(null)

  const hasMessages = messages.length > 0

  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, isLoading])

  const handleSend = async () => {
    const text = inputValue.trim()
    if (!text || isLoading) return

    const userMessage: Message = {
      id: String(Date.now()),
      role: 'user',
      content: text,
    }
    const messageHistory = messages.slice(-20).map((message) => ({
      role: message.role === 'ai' ? 'assistant' : 'user',
      content: message.content,
    }))

    setMessages((prev) => [...prev, userMessage])
    setInputValue('')
    setError(null)
    setIsLoading(true)
    if (!isChatMode) setIsChatMode(true)

    try {
      const response = await fetchWithAuth('/api/v1/xiaofei/chat', {
        method: 'POST',
        body: JSON.stringify({
          message: text,
          messageHistory,
        }),
      })

      let result: ChatResponse | null = null

      try {
        result = (await response.json()) as ChatResponse
      } catch {
        throw new Error(response.ok ? '响应解析失败，请稍后重试' : `请求失败（${response.status}）`)
      }

      if (!response.ok) {
        throw new Error(result.message || `请求失败（${response.status}）`)
      }

      const reply = result.data?.reply?.trim()
      if (result.code !== 0 || !reply) {
        throw new Error(result.message || '小飞暂时无法回复，请稍后再试')
      }

      setMessages((prev) => [
        ...prev,
        { id: String(Date.now() + 1), role: 'ai', content: reply },
      ])
    } catch (err) {
      setError(err instanceof Error ? err.message : '发送失败，请稍后再试')
    } finally {
      setIsLoading(false)
      inputRef.current?.focus()
    }
  }

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      handleSend()
    }
  }

  return (
    <div className="flex h-full flex-col">
      {/* Chat area */}
      <div className={`transition-all duration-300 ${isChatMode ? 'flex-1 overflow-y-auto min-h-0' : 'h-0 overflow-hidden'}`}>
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
              {isLoading && (
                <div className="flex justify-start items-end gap-2">
                  <div className="flex shrink-0 flex-col items-center gap-0.5">
                    <div className="flex h-7 w-7 items-center justify-center rounded-full bg-[linear-gradient(135deg,hsl(249_100%_67%),hsl(212_100%_62%),hsl(162_100%_50%))] text-[10px] font-semibold text-white">
                      翊
                    </div>
                    <span className="text-[9px] text-muted-foreground">小翊</span>
                  </div>
                  <div className="max-w-[80%] rounded-md rounded-tl-sm bg-muted/60 px-4 py-2.5 text-sm text-foreground animate-pulse">
                    小飞正在思考...
                  </div>
                </div>
              )}
              <div ref={chatEndRef} />
            </div>
          )}
        </div>
      </div>

      {/* Input area */}
      <div className={`transition-all duration-300 ${isChatMode ? 'shrink-0 border-t border-border/60 bg-white/80 py-3 backdrop-blur-sm' : 'flex-1 py-2 flex flex-col justify-center'}`}>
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
              onChange={(e) => {
                setInputValue(e.target.value)
                if (error) setError(null)
              }}
              onKeyDown={handleKeyDown}
              disabled={isLoading}
              placeholder="请描述您的私域运营问题..."
              className="w-full resize-none bg-transparent px-4 py-3 pr-12 text-sm text-foreground placeholder:text-muted-foreground focus:outline-none"
            />
            <button
              type="button"
              onClick={handleSend}
              disabled={!inputValue.trim() || isLoading}
              className="absolute bottom-3 right-3 flex h-8 w-8 items-center justify-center rounded-full bg-primary text-primary-foreground transition hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-40"
            >
              <SendHorizonal className="h-4 w-4" />
            </button>
          </div>
          {error && <p className="mt-2 text-xs text-destructive">{error}</p>}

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
