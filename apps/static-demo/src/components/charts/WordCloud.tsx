export type WordItem = {
  text: string;
  weight: number;
};

const colors = [
  "#0066ff",
  "#00ffff",
  "#80b3ff",
  "#a3e7ff",
  "#5cd6ff",
];

export function WordCloud({ words }: { words: WordItem[] }) {
  return (
    <div className="chart-panel flex flex-wrap gap-3">
      {words.map((word, index) => (
        <span
          key={word.text}
          style={{
            fontSize: `${12 + word.weight * 2}px`,
            color: colors[index % colors.length],
          }}
          className="font-semibold"
        >
          {word.text}
        </span>
      ))}
    </div>
  );
}
