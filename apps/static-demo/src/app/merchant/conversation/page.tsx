"use client";

import { Tag } from "antd";

import { ChatPanel } from "@/components/chat/ChatPanel";
import { TabsPanel } from "@/components/tabs/TabsPanel";
import { ConfigForm } from "@/components/forms/ConfigForm";
import { PageContainer } from "@/components/layouts/PageContainer";
import {
  assistantSettings,
  assistantSkills,
  chatMessages,
  chatSessions,
  presetSkillPacks,
} from "@/mock";

export default function MerchantConversationPage() {
  const transferFields = assistantSettings.slice(0, 2);
  const toneFields = assistantSettings.slice(2);

  return (
    <PageContainer
      title="对话管理"
      description="统一查看对话历史与智能助手策略，支持转人工与话术风格调优。"
    >
      <TabsPanel
        tabs={[
          {
            key: "history",
            label: "对话历史",
            content: <ChatPanel sessions={chatSessions} messages={chatMessages} />,
          },
          {
            key: "assistant",
            label: "智能助手设定",
            content: (
              <div className="flex flex-col gap-6">
                <div className="grid gap-6 lg:grid-cols-2">
                  <ConfigForm title="转人工设定" fields={transferFields} />
                  <ConfigForm title="言语风格设定" fields={toneFields} />
                </div>
                <div className="glass-card p-6">
                  <div className="mb-3 text-base font-semibold text-white">
                    技能包设定
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {assistantSkills.map((skill) => (
                      <Tag color="cyan" key={skill}>
                        {skill}
                      </Tag>
                    ))}
                  </div>
                </div>
                <div className="grid gap-4 md:grid-cols-2">
                  {presetSkillPacks.map((pack) => (
                    <div key={pack.key} className="glass-card p-5">
                      <div className="mb-2 text-sm font-semibold text-white">
                        {pack.name}
                      </div>
                      <div className="text-xs text-[var(--tech-muted)]">
                        {pack.desc}
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ),
          },
        ]}
      />
    </PageContainer>
  );
}
