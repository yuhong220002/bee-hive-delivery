"use client";

import { Input, Table } from "antd";
import type { TableProps } from "antd";

export function DataTable<RecordType extends object>({
  title,
  columns,
  dataSource,
  placeholder,
  extra,
}: {
  title: string;
  columns: TableProps<RecordType>["columns"];
  dataSource: RecordType[];
  placeholder?: string;
  extra?: React.ReactNode;
}) {
  return (
    <div className="glass-card flex flex-col gap-4 p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="text-base font-semibold text-white">{title}</div>
        <div className="flex items-center gap-3">
          {extra}
          <Input.Search
            placeholder={placeholder ?? "搜索..."}
            allowClear
            className="min-w-[220px]"
          />
        </div>
      </div>
      <div className="table-wrapper">
        <Table
          columns={columns}
          dataSource={dataSource}
          pagination={{ pageSize: 6 }}
        />
      </div>
    </div>
  );
}
