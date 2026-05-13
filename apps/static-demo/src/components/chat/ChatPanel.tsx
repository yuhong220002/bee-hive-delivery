"use client";

import { useMemo, useState } from "react";
import { Tag } from "antd";

export type ChatSession = {
  id: string;
  user: string;
  title: string;
  preview: string;
  time: string;
  status: "已解决" | "转人工" | "进行中";
  unread?: number;
};

export type ChatMessage = {
  id: string;
  role: "user" | "assistant";
  content: string;
  time: string;
};

export function ChatPanel({
  sessions,
  messages,
  defaultSessionId,
}: {
  sessions: ChatSession[];
  messages: Record<string, ChatMessage[]>;
  defaultSessionId?: string;
}) {
  const [activeId, setActiveId] = useState(
    defaultSessionId ?? sessions[0]?.id,
  );

  const activeSession = useMemo(
    () => sessions.find((session) => session.id === activeId) ?? sessions[0],
    [activeId, sessions],
  );

  const activeMessages = activeSession ? messages[activeSession.id] ?? [] : [];

  return (
    <div className="glass-card flex min-h-[520px] flex-col overflow-hidden md:flex-row">
      <aside className="w-full border-b border-white/10 bg-black/40 md:w-[280px] md:border-b-0 md:border-r">
        <div className="border-b border-white/10 px-4 py-3 text-sm font-semibold text-white">
          会话列表
        </div>
        <div className="flex flex-col">
          {sessions.map((session) => {
            const isActive = session.id === activeId;
            return (
              <button
                key={session.id}
                type="button"
                onClick={() => setActiveId(session.id)}
                className={`flex w-full flex-col gap-2 border-b border-white/10 px-4 py-4 text-left transition ${
                  isActive ? "bg-white/10" : "hover:bg-white/5"
                }`}
              >
                <div className="flex items-center justify-between">
                  <div className="text-sm font-semibold text-white">
                    {session.user}
                  </div>
                  <span className="text-xs text-[var(--tech-muted)]">
                    {session.time}
                  </span>
                </div>
                <div className="text-xs text-[var(--tech-muted)]">
                  {session.title}
                </div>
                <div className="flex items-center justify-between">
                  <span className="truncate text-xs text-white/80">
                    {session.preview}
                  </span>
                  {session.unread ? (
                    <span className="rounded-full bg-[var(--tech-primary)] px-2 py-0.5 text-[10px] text-white">
                      {session.unread}
                    </span>
                  ) : null}
                </div>
              </button>
            );
          })}
        </div>
      </aside>
      <div className="flex flex-1 flex-col">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/10 bg-black/30 px-6 py-4">
          <div>
            <div className="text-base font-semibold text-white">
              {activeSession?.user}
            </div>
            <div className="text-xs text-[var(--tech-muted)]">
              {activeSession?.title}
            </div>
          </div>
          {activeSession ? (
            <Tag
              color={activeSession.status === "转人工" ? "magenta" : "cyan"}
            >
              {activeSession.status}
            </Tag>
          ) : null}
        </div>
        <div className="flex flex-1 flex-col gap-4 overflow-y-auto px-6 py-6">
          {activeMessages.map((message) => {
            const isUser = message.role === "user";
            return (
              <div
                key={message.id}
                className={`flex ${isUser ? "justify-end" : "justify-start"}`}
              >
                <div
                  className={`max-w-[70%] rounded-2xl border px-4 py-3 text-sm leading-relaxed ${
                    isUser
                      ? "border-[rgba(0,102,255,0.45)] bg-[rgba(0,102,255,0.2)] text-white"
                      : "border-white/10 bg-black/40 text-white/90"
                  }`}
                >
                  <div>{message.content}</div>
                  <div className="mt-2 text-[10px] text-[var(--tech-muted)]">
                    {message.time}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
