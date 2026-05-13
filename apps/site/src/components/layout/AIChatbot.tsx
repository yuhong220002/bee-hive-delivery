import { useState, useRef, useEffect } from 'react'
import { MessageCircle, X, Send, Sparkles } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { CHATBOT_QA } from '@/data/content'
import { cn } from '@/lib/utils'

interface Message {
  role: 'user' | 'bot'
  text: string
}

const QUICK_QUESTIONS = ['如何收费？', '多久能上手？', '适合哪些商家？']
const WELCOME = '您好，我是小翊AI客服 ✨ 有什么可以帮您？'

function matchAnswer(input: string): string {
  for (const [key, val] of Object.entries(CHATBOT_QA)) {
    if (input.includes(key.replace('？', '')) || key.includes(input)) return val
  }
  const keywords: Record<string, string> = {
    '收费': CHATBOT_QA['如何收费？'],
    '价格': CHATBOT_QA['如何收费？'],
    '多少钱': CHATBOT_QA['如何收费？'],
    '上手': CHATBOT_QA['多久能上手？'],
    '接入': CHATBOT_QA['多久能上手？'],
    '商家': CHATBOT_QA['适合哪些商家？'],
    '适合': CHATBOT_QA['适合哪些商家？'],
    '案例': CHATBOT_QA['有成功案例吗？'],
    '效果': CHATBOT_QA['有成功案例吗？'],
    '免费': CHATBOT_QA['试用是免费的吗？'],
    '试用': CHATBOT_QA['试用是免费的吗？'],
  }
  for (const [kw, ans] of Object.entries(keywords)) {
    if (input.includes(kw)) return ans
  }
  return '感谢您的咨询！这个问题我还在学习中 😊\n\n您可以点击上方快捷问题获取帮助，或拨打客服热线获取人工服务。'
}

export default function AIChatbot() {
  const [open, setOpen] = useState(false)
  const [messages, setMessages] = useState<Message[]>([{ role: 'bot', text: WELCOME }])
  const [input, setInput] = useState('')
  const endRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const send = (text: string) => {
    if (!text.trim()) return
    const userMsg: Message = { role: 'user', text: text.trim() }
    setMessages((prev) => [...prev, userMsg])
    setInput('')
    setTimeout(() => {
      setMessages((prev) => [...prev, { role: 'bot', text: matchAnswer(text.trim()) }])
    }, 600)
  }

  return (
    <>
      {/* Floating Button */}
      <button
        onClick={() => setOpen(!open)}
        className={cn(
          'fixed bottom-6 right-6 z-50 w-14 h-14 rounded-full shadow-elevated flex items-center justify-center transition-all duration-300',
          open ? 'bg-foreground text-primary-foreground rotate-0' : 'bg-gradient-primary text-primary-foreground animate-pulse-soft hover:shadow-glow-primary'
        )}
      >
        {open ? <X className="w-5 h-5" /> : <MessageCircle className="w-6 h-6" />}
      </button>

      {/* Chat Window */}
      {open && (
        <div className="fixed bottom-24 right-6 z-50 w-[360px] max-w-[calc(100vw-48px)] bg-card rounded-2xl shadow-elevated border border-border overflow-hidden animate-slide-in-right">
          {/* Header */}
          <div className="bg-gradient-primary p-4 flex items-center gap-3">
            <div className="w-9 h-9 rounded-full bg-primary-foreground/20 flex items-center justify-center">
              <Sparkles className="w-4.5 h-4.5 text-primary-foreground" />
            </div>
            <div>
              <p className="text-sm font-semibold text-primary-foreground">小翊AI客服</p>
              <p className="text-[11px] text-primary-foreground/60">在线 · 通常秒回</p>
            </div>
          </div>

          {/* Messages */}
          <div className="h-80 overflow-y-auto p-4 space-y-3 bg-muted/30">
            {messages.map((msg, i) => (
              <div key={i} className={cn('flex', msg.role === 'user' ? 'justify-end' : 'justify-start')}>
                <div
                  className={cn(
                    'max-w-[80%] rounded-2xl px-3.5 py-2.5 text-sm whitespace-pre-line leading-relaxed',
                    msg.role === 'user'
                      ? 'bg-primary text-primary-foreground rounded-br-md'
                      : 'bg-card text-card-foreground border border-border rounded-bl-md shadow-sm'
                  )}
                >
                  {msg.text}
                </div>
              </div>
            ))}
            <div ref={endRef} />
          </div>

          {/* Quick Questions */}
          <div className="px-4 py-2 border-t border-border bg-card flex gap-2 flex-wrap">
            {QUICK_QUESTIONS.map((q) => (
              <button
                key={q}
                onClick={() => send(q)}
                className="px-3 py-1.5 rounded-full text-xs font-medium bg-primary/5 text-primary hover:bg-primary/10 transition-colors border border-primary/10"
              >
                {q}
              </button>
            ))}
          </div>

          {/* Input */}
          <div className="p-3 border-t border-border bg-card flex gap-2">
            <input
              type="text"
              placeholder="输入您的问题..."
              className="flex-1 h-9 px-3 rounded-lg bg-muted/50 border border-input text-sm placeholder:text-muted-foreground focus:outline-none focus:ring-2 focus:ring-ring transition-all"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              onKeyDown={(e) => e.key === 'Enter' && send(input)}
            />
            <Button size="icon" variant="gradient" className="h-9 w-9 shrink-0" onClick={() => send(input)}>
              <Send className="w-4 h-4" />
            </Button>
          </div>
        </div>
      )}
    </>
  )
}
