"use client";

import { Form, Input, Select, Switch, Tag } from "antd";

export type ConfigField = {
  label: string;
  value: string | boolean;
  type?: "text" | "select" | "switch";
  options?: string[];
  status?: "ok" | "warn" | "error";
  statusText?: string;
};

export function ConfigForm({
  title,
  fields,
  footer,
}: {
  title: string;
  fields: ConfigField[];
  footer?: React.ReactNode;
}) {
  return (
    <div className="glass-card flex flex-col gap-4 p-6">
      <div className="flex items-center justify-between">
        <div className="text-base font-semibold text-white">{title}</div>
        {footer}
      </div>
      <Form layout="vertical">
        <div className="grid gap-4 md:grid-cols-2">
          {fields.map((field) => (
            <Form.Item key={field.label} label={field.label}>
              {field.type === "select" ? (
                <Select
                  value={field.value as string}
                  options={(field.options ?? []).map((option) => ({
                    label: option,
                    value: option,
                  }))}
                  disabled
                />
              ) : field.type === "switch" ? (
                <div className="flex items-center gap-3">
                  <Switch checked={Boolean(field.value)} disabled />
                  {field.status ? (
                    <Tag
                      color={
                        field.status === "ok"
                          ? "cyan"
                          : field.status === "warn"
                          ? "gold"
                          : "red"
                      }
                    >
                      {field.statusText ?? field.status}
                    </Tag>
                  ) : null}
                </div>
              ) : (
                <Input value={String(field.value)} disabled />
              )}
            </Form.Item>
          ))}
        </div>
      </Form>
    </div>
  );
}
