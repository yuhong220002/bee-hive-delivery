export function PageContainer({
  title,
  description,
  children,
}: {
  title: string;
  description?: string;
  children: React.ReactNode;
}) {
  return (
    <section className="flex flex-1 flex-col gap-6 px-8 py-6">
      <div>
        <div className="section-title text-white">{title}</div>
        {description ? (
          <p className="mt-2 max-w-3xl text-sm text-[var(--tech-muted)]">
            {description}
          </p>
        ) : null}
      </div>
      {children}
    </section>
  );
}
