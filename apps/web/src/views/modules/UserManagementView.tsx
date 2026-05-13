import { Download } from 'lucide-react'
import StatRow from '@/components/widgets/StatRow'
import UserTable, { type UserTableColumn, type UserRow } from '@/components/widgets/UserTable'

const USER_COLUMNS: UserTableColumn[] = [
  { key: 'name', header: '用户', width: '140px' },
  { key: 'phone', header: '手机号', width: '120px' },
  { key: 'gender', header: '性别', width: '50px' },
  { key: 'age', header: '年龄', width: '50px' },
  { key: 'city', header: '城市', width: '80px' },
  { key: 'source', header: '来源', width: '80px' },
  { key: 'level', header: '会员等级', width: '90px' },
  { key: 'activity', header: '活跃度', width: '80px' },
  { key: 'lastActive', header: '最后活跃', width: '100px' },
  { key: 'tags', header: '标签', width: '120px' },
  { key: 'spent', header: '累计消费', width: '90px' },
]

const MOCK_USER_DATA: UserRow[] = [
  { id: '1', name: '李婷', phone: '138****2345', gender: '女', age: 28, city: '上海', source: '公众号', level: '钻石会员', activity: '高活跃', lastActive: '2小时前', tags: ['高价值', '美妆'], spent: '¥12,680' },
  { id: '2', name: '王芳', phone: '139****8762', gender: '女', age: 32, city: '北京', source: '小程序', level: '金卡会员', activity: '普通活跃', lastActive: '1天前', tags: ['护肤达人'], spent: '¥8,450' },
  { id: '3', name: '张丽', phone: '136****1234', gender: '女', age: 26, city: '广州', source: '视频号', level: '银卡会员', activity: '高活跃', lastActive: '3小时前', tags: ['新品体验官'], spent: '¥5,320' },
  { id: '4', name: '刘洋', phone: '137****5678', gender: '男', age: 35, city: '深圳', source: '线下门店', level: '普通会员', activity: '低活跃', lastActive: '5天前', tags: ['新客'], spent: '¥1,280' },
  { id: '5', name: '陈静', phone: '135****9012', gender: '女', age: 29, city: '杭州', source: '小程序', level: '金卡会员', activity: '高活跃', lastActive: '1小时前', tags: ['高价值', '护肤达人', 'VIP'], spent: '¥15,680' },
  { id: '6', name: '杨敏', phone: '158****3456', gender: '女', age: 24, city: '成都', source: '公众号', level: '普通会员', activity: '沉默', lastActive: '15天前', tags: ['待唤醒'], spent: '¥680' },
  { id: '7', name: '周琳', phone: '139****7890', gender: '女', age: 31, city: '南京', source: '视频号', level: '银卡会员', activity: '普通活跃', lastActive: '2天前', tags: ['美妆'], spent: '¥3,980' },
  { id: '8', name: '吴婷', phone: '136****4567', gender: '女', age: 27, city: '武汉', source: '小程序', level: '钻石会员', activity: '高活跃', lastActive: '30分钟前', tags: ['高价值', '忠实用户'], spent: '¥22,450' },
]

function UserManagementView() {
  const handleExport = async () => {
    const XLSX = await import('xlsx')
    const exportData = MOCK_USER_DATA.map((user) => ({
      用户: user.name,
      手机号: user.phone,
      性别: user.gender,
      年龄: user.age,
      城市: user.city,
      来源: user.source,
      会员等级: user.level,
      活跃度: user.activity,
      最后活跃: user.lastActive,
      标签: user.tags.join(' / '),
      累计消费: user.spent,
    }))
    const ws = XLSX.utils.json_to_sheet(exportData)
    const wb = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(wb, ws, '用户列表')
    XLSX.writeFile(wb, '用户列表.xlsx')
  }

  return (
    <div className="space-y-5">
      <div className="rounded-xl border border-border/80 bg-white p-4">
        <div className="mb-4 flex items-center gap-2">
          <p className="text-sm font-semibold text-foreground">用户概览</p>
        </div>
        <StatRow items={[
          { label: '用户总量', value: '24,473', change: '+12%' },
          { label: '本周新增', value: '1,286' },
          { label: '高活跃用户', value: '3,842' },
          { label: '沉默用户', value: '605' },
        ]} />
      </div>

      <div className="rounded-xl border border-border/80 bg-white p-4">
        <div className="mb-4 flex items-center justify-between">
          <p className="text-sm font-semibold text-foreground">用户列表</p>
          <button
            type="button"
            onClick={handleExport}
            className="flex items-center gap-1.5 rounded-md border border-border/70 bg-white px-3 py-1.5 text-xs font-medium text-foreground hover:bg-muted/50"
          >
            <Download className="h-3.5 w-3.5" />
            导出
          </button>
        </div>
        <UserTable columns={USER_COLUMNS} data={MOCK_USER_DATA} />
      </div>
    </div>
  )
}

export default UserManagementView
