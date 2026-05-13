import { Bell } from 'lucide-react'

type ErrorHintProps = {
  title: string
  description: string
}

type ErrorDashboardProps = {
  activeLabel: string
}

function ErrorHint({ title, description }: ErrorHintProps) {
  return (
    <div className="rounded-xl border border-dashed border-destructive/25 bg-destructive/5 px-5 py-12 text-center">
      <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-lg bg-destructive/12 text-destructive">
        <Bell className="h-5 w-5" />
      </div>
      <p className="mt-4 text-base font-semibold text-foreground">{title}</p>
      <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-muted-foreground">{description}</p>
      <button type="button" className="mt-5 rounded-md bg-white px-4 py-2.5 text-sm font-semibold text-primary shadow-card">
        重试占位
      </button>
    </div>
  )
}

function ErrorDashboard({ activeLabel }: ErrorDashboardProps) {
  return (
    <section className="grid gap-4 xl:grid-cols-2">
      <div className="dashboard-card p-5">
        <ErrorHint
          title="总览数据加载失败"
          description="当前未能获取统计面板数据。可切回成功态继续查看演示内容，后续接真实接口后可替换为重试逻辑。"
        />
      </div>
      <div className="dashboard-card p-5">
        <ErrorHint
          title={`${activeLabel}模块暂时不可用`}
          description="当前模块展示失败态占位，目的是确认后台在接口异常时不会整页崩坏，只影响局部工作区。"
        />
      </div>
    </section>
  )
}

export default ErrorDashboard
