import type { ReactNode } from 'react'
import { Download, Plus, Upload } from 'lucide-react'

export type DataTableColumn = {
  key: string
  header: string
  width?: string
}

export type DataTableRow = Record<string, string | ReactNode>

type DataTableProps = {
  columns: DataTableColumn[]
  data: DataTableRow[]
  actionLabel?: string
  onAdd?: () => void
  onImport?: () => void
  onDownloadTemplate?: () => void
  onDelete?: (index: number) => void
  onEdit?: (index: number) => void
  emptyText?: string
}

function DataTable({
  columns,
  data,
  actionLabel = '操作',
  onAdd,
  onImport,
  onDownloadTemplate,
  onDelete,
  onEdit,
  emptyText = '暂无数据',
}: DataTableProps) {
  return (
    <div className="space-y-3">
      <div className="flex items-center justify-end gap-2">
        {onAdd && (
          <button
            type="button"
            onClick={onAdd}
            className="flex items-center gap-1.5 rounded-md bg-primary px-3 py-1.5 text-sm font-medium text-primary-foreground shadow-sm hover:bg-primary/90"
          >
            <Plus className="h-4 w-4" />
            新建
          </button>
        )}
        {onImport && (
          <button
            type="button"
            onClick={onImport}
            className="flex items-center gap-1.5 rounded-md border border-border/70 bg-white px-3 py-1.5 text-sm font-medium text-foreground hover:bg-muted/50"
          >
            <Upload className="h-4 w-4" />
            导入
          </button>
        )}
        {onDownloadTemplate && (
          <button
            type="button"
            onClick={onDownloadTemplate}
            className="flex items-center gap-1.5 rounded-md border border-border/70 bg-white px-3 py-1.5 text-sm font-medium text-foreground hover:bg-muted/50"
          >
            <Download className="h-4 w-4" />
            下载模板
          </button>
        )}
      </div>

      <div className="overflow-hidden rounded-xl border border-border/80 bg-white">
        <table className="w-full text-left text-sm">
          <thead className="bg-muted/70 text-xs uppercase tracking-[0.12em] text-muted-foreground">
            <tr>
              {columns.map((col) => (
                <th key={col.key} className="px-4 py-3 font-medium" style={{ width: col.width }}>
                  {col.header}
                </th>
              ))}
              {(onEdit || onDelete) && (
                <th className="px-4 py-3 font-medium" style={{ width: '120px' }}>
                  {actionLabel}
                </th>
              )}
            </tr>
          </thead>
          <tbody>
            {data.length === 0 ? (
              <tr>
                <td colSpan={columns.length + (onEdit || onDelete ? 1 : 0)} className="px-4 py-8 text-center text-muted-foreground">
                  {emptyText}
                </td>
              </tr>
            ) : (
              data.map((row, rowIndex) => (
                <tr key={rowIndex} className="border-t border-border/70">
                  {columns.map((col) => (
                    <td key={col.key} className="px-4 py-3.5 text-foreground">
                      {row[col.key]}
                    </td>
                  ))}
                  {(onEdit || onDelete) && (
                    <td className="px-4 py-3.5">
                      <div className="flex items-center gap-2">
                        {onEdit && (
                          <button
                            type="button"
                            onClick={() => onEdit(rowIndex)}
                            className="text-sm text-primary hover:text-primary/80"
                          >
                            编辑
                          </button>
                        )}
                        {onDelete && (
                          <button
                            type="button"
                            onClick={() => onDelete(rowIndex)}
                            className="text-sm text-destructive hover:text-destructive/80"
                          >
                            删除
                          </button>
                        )}
                      </div>
                    </td>
                  )}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  )
}

export default DataTable
