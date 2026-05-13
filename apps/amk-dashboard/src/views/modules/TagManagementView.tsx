import { TAG_ROWS } from '@/data/dashboard'
import ModuleCard from '@/components/widgets/ModuleCard'
import SettingList from '@/components/widgets/SettingList'

function TagManagementView() {
  return (
    <>
      <ModuleCard title="标签管理" description="维护产品偏好、客户分层、风险识别和活动反馈标签资产。" chips={['产品偏好', '客户分层', '风险识别']}>
        <div className="overflow-hidden rounded-xl border border-border/80 bg-white">
          <table className="w-full text-left text-sm">
            <thead className="bg-muted/70 text-xs uppercase tracking-[0.12em] text-muted-foreground">
              <tr>
                <th className="px-4 py-3 font-medium">标签</th>
                <th className="px-4 py-3 font-medium">分组</th>
                <th className="px-4 py-3 font-medium">命中量</th>
                <th className="px-4 py-3 font-medium">趋势</th>
              </tr>
            </thead>
            <tbody>
              {TAG_ROWS.map((row) => (
                <tr key={row.name} className="border-t border-border/70">
                  <td className="px-4 py-3.5 text-foreground">{row.name}</td>
                  <td className="px-4 py-3.5 text-muted-foreground">{row.group}</td>
                  <td className="px-4 py-3.5 text-foreground">{row.hits}</td>
                  <td className="px-4 py-3.5 text-success">{row.trend}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ModuleCard>
      <ModuleCard title="标签治理建议" description="用于提示标签新增、合并、同步和回写优化建议。" chips={['AI推荐']}>
        <SettingList items={[['新增标签', '建议新增“医生沟通高响应”以支持活动人群更细化运营'], ['合并标签', '“机构重点客户”与“高潜机构”存在重叠，可按角色重新归类'], ['待补同步', '核销异常相关标签需增加订单/核销系统回写确认'], ['待下线标签', '阶段性活动遗留标签近 30 天命中不足 1%']]} />
      </ModuleCard>
    </>
  )
}

export default TagManagementView
