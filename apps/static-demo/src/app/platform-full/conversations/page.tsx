"use client";

import { useMemo, useState } from "react";
import { Tag } from "antd";

import { ChatPanel } from "@/components/chat/ChatPanel";
import { TabsPanel } from "@/components/tabs/TabsPanel";
import { ConfigForm } from "@/components/forms/ConfigForm";
import { MerchantSwitcher } from "@/components/merchant-switcher/MerchantSwitcher";
import { PageContainer } from "@/components/layouts/PageContainer";
import {
  assistantSettings,
  assistantSkills,
  globalChatMessages,
  globalChatSessions,
  merchantOptions,
  presetSkillPacks,
} from "@/mock";

export default function PlatformFullConversationsPage() {
  const [merchant, setMerchant] = useState("all");
  const transferFields = assistantSettings.slice(0, 2);
  const toneFields = assistantSettings.slice(2);

  const filteredSessions = useMemo(
    () =>
      merchant === "all"
        ? globalChatSessions
        : globalChatSessions.filter((session) => session.merchant === merchant),
    [merchant],
  );

  return (
    <PageContainer
      title="全平台对话库"
      description="复用商户端对话管理能力，支持按商户查看与策略配置。"
    >
      <TabsPanel
        extra={
          <MerchantSwitcher
            value={merchant}
            options={merchantOptions}
            onChange={setMerchant}
          />
        }
        tabs={[
          {
            key: "history",
            label: "对话历史",
            content: (
              <ChatPanel
                key={merchant}
                sessions={filteredSessions}
                messages={globalChatMessages}
              />
            ),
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
