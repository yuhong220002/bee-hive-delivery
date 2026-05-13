"use client";

import { Button, Tag } from "antd";
import { CheckCircleOutlined } from "@ant-design/icons";

import { ConfigForm } from "@/components/forms/ConfigForm";
import { PageContainer } from "@/components/layouts/PageContainer";
import { wechatConfig } from "@/mock";

export default function WechatBindingPage() {
  return (
    <PageContainer
      title="企微账号绑定管理"
      description="配置 CorpID、Secret、AgentID 等参数，并实时检测连接状态。"
    >
      <ConfigForm
        title="企业微信参数"
        fields={wechatConfig}
        footer={
          <Tag color="cyan" icon={<CheckCircleOutlined />}>
            连接自检：通过
          </Tag>
        }
      />
      <div className="flex gap-3">
        <Button type="primary">检测连接</Button>
        <Button>重新授权</Button>
      </div>
    </PageContainer>
  );
}
