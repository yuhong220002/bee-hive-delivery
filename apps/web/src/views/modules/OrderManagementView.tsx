import { useState } from 'react'
import { Search, Filter, Download, Eye } from 'lucide-react'
import DataTable, { type DataTableColumn, type DataTableRow } from '@/components/widgets/DataTable'

const ORDER_COLUMNS: DataTableColumn[] = [
  { key: 'orderId', header: '订单号', width: '14%' },
  { key: 'customer', header: '客户', width: '10%' },
  { key: 'product', header: '商品', width: '18%' },
  { key: 'quantity', header: '数量', width: '6%' },
  { key: 'amount', header: '金额', width: '8%' },
  { key: 'status', header: '状态', width: '8%' },
  { key: 'channel', header: '渠道', width: '8%' },
  { key: 'createdAt', header: '下单时间', width: '14%' },
  { key: 'actions', header: '操作', width: '8%' },
]

const MOCK_ORDERS: DataTableRow[] = [
  { orderId: 'ORD20260510001', customer: '李小姐', product: '玻尿酸精华液 30ml', quantity: 2, amount: '¥598', status: '已完成', channel: '企微', createdAt: '2026-05-10 14:32', actions: '查看' },
  { orderId: 'ORD20260510002', customer: '王太太', product: '蚕丝面膜礼盒装', quantity: 1, amount: '¥368', status: '已发货', channel: '企微', createdAt: '2026-05-10 13:15', actions: '查看' },
  { orderId: 'ORD20260509003', customer: '张女士', product: '修复面霜 50g', quantity: 1, amount: '¥289', status: '待发货', channel: '企微', createdAt: '2026-05-09 18:42', actions: '查看' },
  { orderId: 'ORD20260509004', customer: '刘经理', product: '春季护肤套装（企业团购）', quantity: 50, amount: '¥24,500', status: '待确认', channel: '企微', createdAt: '2026-05-09 11:20', actions: '查看' },
  { orderId: 'ORD20260508005', customer: '陈小姐', product: '抗皱眼霜 15ml', quantity: 1, amount: '¥459', status: '已完成', channel: '企微', createdAt: '2026-05-08 16:55', actions: '查看' },
  { orderId: 'ORD20260508006', customer: '孙女士', product: '水光针疗程卡（3次）', quantity: 1, amount: '¥2,980', status: '已发货', channel: '企微', createdAt: '2026-05-08 10:30', actions: '查看' },
  { orderId: 'ORD20260507007', customer: '周先生', product: '男士控油洁面乳 120ml', quantity: 1, amount: '¥158', status: '已完成', channel: '企微', createdAt: '2026-05-07 09:10', actions: '查看' },
  { orderId: 'ORD20260507008', customer: '吴姐', product: '敏感肌修护精华 30ml', quantity: 1, amount: '¥329', status: '退款中', channel: '企微', createdAt: '2026-05-07 08:45', actions: '查看' },
  { orderId: 'ORD20260506009', customer: '赵女士', product: '防晒霜 SPF50+ 50ml', quantity: 3, amount: '¥537', status: '已完成', channel: '企微', createdAt: '2026-05-06 15:20', actions: '查看' },
  { orderId: 'ORD20260506010', customer: '钱先生', product: '烟酰胺亮肤面膜 10片装', quantity: 2, amount: '¥276', status: '已取消', channel: '企微', createdAt: '2026-05-06 12:05', actions: '查看' },
  { orderId: 'ORD20260505011', customer: '郑小姐', product: '胶原蛋白饮品（30支装）', quantity: 1, amount: '¥698', status: '已完成', channel: '企微', createdAt: '2026-05-05 17:30', actions: '查看' },
  { orderId: 'ORD20260505012', customer: '冯女士', product: '美白淡斑精华 25ml', quantity: 1, amount: '¥529', status: '已发货', channel: '企微', createdAt: '2026-05-05 11:15', actions: '查看' },
]

const STATUS_STYLES: Record<string, string> = {
  '已完成': 'bg-success/10 text-success',
  '已发货': 'bg-primary/10 text-primary',
  '待发货': 'bg-warning/10 text-warning',
  '待确认': 'bg-warning/10 text-warning',
  '退款中': 'bg-destructive/10 text-destructive',
  '已取消': 'bg-muted text-muted-foreground',
}

const STATUS_FILTERS = ['全部', '待确认', '待发货', '已发货', '已完成', '退款中', '已取消']

function OrderManagementView() {
  const [searchKeyword, setSearchKeyword] = useState('')
  const [statusFilter, setStatusFilter] = useState('全部')

  const filteredOrders = MOCK_ORDERS.filter((order) => {
    const matchStatus = statusFilter === '全部' || order.status === statusFilter
    const matchSearch = !searchKeyword.trim()
      || (order.orderId as string).toLowerCase().includes(searchKeyword.toLowerCase())
      || (order.customer as string).includes(searchKeyword)
      || (order.product as string).includes(searchKeyword)
    return matchStatus && matchSearch
  })

  const statusCounts: Record<string, number> = { '全部': MOCK_ORDERS.length }
  for (const order of MOCK_ORDERS) {
    const s = order.status as string
    statusCounts[s] = (statusCounts[s] || 0) + 1
  }

  return (
    <div className="space-y-4">
      {/* 统计卡片 */}
      <div className="grid grid-cols-4 gap-4">
        <div className="rounded-xl border border-border/80 bg-white px-4 py-3">
          <p className="text-xs text-muted-foreground">总订单</p>
          <p className="mt-1 text-lg font-semibold text-foreground">{MOCK_ORDERS.length}</p>
        </div>
        <div className="rounded-xl border border-border/80 bg-white px-4 py-3">
          <p className="text-xs text-muted-foreground">待处理</p>
          <p className="mt-1 text-lg font-semibold text-warning">{(statusCounts['待确认'] || 0) + (statusCounts['待发货'] || 0)}</p>
        </div>
        <div className="rounded-xl border border-border/80 bg-white px-4 py-3">
          <p className="text-xs text-muted-foreground">已完成</p>
          <p className="mt-1 text-lg font-semibold text-success">{statusCounts['已完成'] || 0}</p>
        </div>
        <div className="rounded-xl border border-border/80 bg-white px-4 py-3">
          <p className="text-xs text-muted-foreground">异常</p>
          <p className="mt-1 text-lg font-semibold text-destructive">{(statusCounts['退款中'] || 0) + (statusCounts['已取消'] || 0)}</p>
        </div>
      </div>

      {/* 筛选栏 */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          {STATUS_FILTERS.map((status) => (
            <button
              key={status}
              type="button"
              onClick={() => setStatusFilter(status)}
              className={`rounded-full px-3 py-1 text-[12px] font-medium transition ${
                statusFilter === status
                  ? 'bg-primary/10 text-primary'
                  : 'text-muted-foreground hover:bg-muted/50 hover:text-foreground'
              }`}
            >
              {status}
              <span className="ml-1 text-[10px] opacity-60">{statusCounts[status] || 0}</span>
            </button>
          ))}
        </div>
        <div className="flex items-center gap-2">
          <div className="flex items-center gap-2 rounded-lg border border-border/70 bg-muted/30 px-3 py-1.5">
            <Search className="h-3.5 w-3.5 text-muted-foreground" />
            <input
              type="text"
              value={searchKeyword}
              onChange={(e) => setSearchKeyword(e.target.value)}
              placeholder="搜索订单号、客户、商品"
              className="w-48 bg-transparent text-sm text-foreground placeholder:text-muted-foreground focus:outline-none"
            />
          </div>
          <button type="button" className="flex items-center gap-1.5 rounded-lg border border-border/70 px-3 py-1.5 text-sm text-muted-foreground transition hover:bg-muted/40">
            <Download className="h-3.5 w-3.5" />
            导出
          </button>
        </div>
      </div>

      {/* 表格 */}
      <div className="rounded-xl border border-border/80 bg-white">
        <DataTable
          columns={ORDER_COLUMNS}
          data={filteredOrders.map((order) => ({
            ...order,
            status: (
              <span className={`rounded-full px-2 py-0.5 text-[11px] font-medium ${STATUS_STYLES[order.status as string] || 'bg-muted text-muted-foreground'}`}>
                {order.status as string}
              </span>
            ),
            amount: <span className="font-medium text-foreground">{order.amount as string}</span>,
            actions: (
              <button type="button" className="flex items-center gap-1 text-[12px] text-primary transition hover:text-primary/80">
                <Eye className="h-3 w-3" />
                查看
              </button>
            ),
          }))}
        />
      </div>
    </div>
  )
}

export default OrderManagementView
