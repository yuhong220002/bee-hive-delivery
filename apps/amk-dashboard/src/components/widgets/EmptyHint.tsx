import { Settings2 } from 'lucide-react'

type EmptyHintProps = {
  title: string
  description: string
}

function EmptyHint({ title, description }: EmptyHintProps) {
  return (
    <div className="rounded-xl border border-dashed border-border bg-muted/40 px-5 py-12 text-center">
      <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-lg bg-brand-soft text-primary">
        <Settings2 className="h-5 w-5" />
      </div>
      <p className="mt-4 text-base font-semibold text-foreground">{title}</p>
      <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-muted-foreground">{description}</p>
    </div>
  )
}

export default EmptyHint
