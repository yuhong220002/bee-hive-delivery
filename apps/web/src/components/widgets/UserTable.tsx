import { Search } from 'lucide-react'

export type UserTableColumn = {
  key: string
  header: string
  width?: string
}

export type UserRow = {
  id: string
  name: string
  phone: string
  gender: '男' | '女'
  age: number
  city: string
  source: string
  level: string
  activity: string
  lastActive: string
  tags: string[]
  spent: string
}

type UserTableProps = {
  columns: UserTableColumn[]
  data: UserRow[]
}

function UserTable({ columns, data }: UserTableProps) {
  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2 rounded-md bg-muted px-2.5 py-2">
          <Search className="h-3.5 w-3.5 text-muted-foreground" />
          <span className="text-xs text-muted-foreground">搜索用户姓名、手机号...</span>
        </div>
        <div className="flex items-center gap-2">
          <select className="rounded-md border border-border/70 bg-white px-2 py-1.5 text-xs text-foreground">
            <option>全部来源</option>
            <option>公众号</option>
            <option>小程序</option>
            <option>视频号</option>
            <option>线下门店</option>
          </select>
          <select className="rounded-md border border-border/70 bg-white px-2 py-1.5 text-xs text-foreground">
            <option>全部等级</option>
            <option>普通会员</option>
            <option>银卡会员</option>
            <option>金卡会员</option>
            <option>钻石会员</option>
          </select>
          <select className="rounded-md border border-border/70 bg-white px-2 py-1.5 text-xs text-foreground">
            <option>全部活跃</option>
            <option>高活跃</option>
            <option>普通活跃</option>
            <option>低活跃</option>
            <option>沉默</option>
          </select>
        </div>
      </div>

      <div className="overflow-hidden rounded-xl border border-border/80 bg-white">
        <table className="w-full text-left text-xs">
          <thead className="bg-muted/70 text-[10px] uppercase tracking-[0.1em] text-muted-foreground">
            <tr>
              {columns.map((col) => (
                <th key={col.key} className="px-3 py-2 font-medium" style={{ width: col.width }}>
                  {col.header}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {data.length === 0 ? (
              <tr>
                <td colSpan={columns.length} className="px-3 py-6 text-center text-muted-foreground">
                  暂无用户数据
                </td>
              </tr>
            ) : (
              data.map((row) => (
                <tr key={row.id} className="border-t border-border/60 hover:bg-muted/30">
                  <td className="px-3 py-2">
                    <div className="flex items-center gap-2">
                      <div className="flex h-7 w-7 items-center justify-center rounded-full bg-primary/10 text-[10px] font-semibold text-primary">
                        {row.name.charAt(0)}
                      </div>
                      <span className="text-foreground">{row.name}</span>
                    </div>
                  </td>
                  <td className="px-3 py-2 text-muted-foreground">{row.phone}</td>
                  <td className="px-3 py-2 text-muted-foreground">{row.gender}</td>
                  <td className="px-3 py-2 text-muted-foreground">{row.age}岁</td>
                  <td className="px-3 py-2 text-muted-foreground">{row.city}</td>
                  <td className="px-3 py-2 text-muted-foreground">{row.source}</td>
                  <td className="px-3 py-2">
                    <span className={`rounded-full px-1.5 py-0.5 text-[9px] font-medium ${
                      row.level === '钻石会员' ? 'bg-primary/12 text-primary' :
                      row.level === '金卡会员' ? 'bg-warning/12 text-warning' :
                      row.level === '银卡会员' ? 'bg-muted text-muted-foreground' :
                      'bg-muted/50 text-muted-foreground'
                    }`}>
                      {row.level}
                    </span>
                  </td>
                  <td className="px-3 py-2">
                    <span className={`rounded-full px-1.5 py-0.5 text-[9px] font-medium ${
                      row.activity === '高活跃' ? 'bg-success/12 text-success' :
                      row.activity === '普通活跃' ? 'bg-primary/12 text-primary' :
                      row.activity === '低活跃' ? 'bg-warning/12 text-warning' :
                      'bg-muted/50 text-muted-foreground'
                    }`}>
                      {row.activity}
                    </span>
                  </td>
                  <td className="px-3 py-2 text-muted-foreground">{row.lastActive}</td>
                  <td className="px-3 py-2">
                    <div className="flex flex-wrap gap-1">
                      {row.tags.slice(0, 2).map((tag) => (
                        <span key={tag} className="rounded px-1 py-0.5 text-[9px] bg-muted/70 text-muted-foreground">
                          {tag}
                        </span>
                      ))}
                      {row.tags.length > 2 && (
                        <span className="text-[9px] text-muted-foreground">+{row.tags.length - 2}</span>
                      )}
                    </div>
                  </td>
                  <td className="px-3 py-2 text-foreground font-medium">{row.spent}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      <div className="flex items-center justify-between text-xs text-muted-foreground">
        <span>共 {data.length} 条</span>
        <div className="flex items-center gap-1">
          <button className="rounded px-2 py-1 hover:bg-muted">上一页</button>
          <button className="rounded bg-primary/10 px-2 py-1 text-primary">1</button>
          <button className="rounded px-2 py-1 hover:bg-muted">2</button>
          <button className="rounded px-2 py-1 hover:bg-muted">3</button>
          <button className="rounded px-2 py-1 hover:bg-muted">下一页</button>
        </div>
      </div>
    </div>
  )
}

export default UserTable
