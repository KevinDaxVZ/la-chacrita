import { Apple, Carrot, Citrus, Egg, Leaf, Wheat, type LucideProps } from "lucide-react";

function Potato(props: LucideProps) {
  const { size = 24, strokeWidth = 2, className } = props;
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={strokeWidth}
      strokeLinecap="round" strokeLinejoin="round" className={className} aria-hidden="true">
      <path d="M5 13.5C4 9 8 5.5 13 5.5s7.5 2.5 7 7-4 7-9 7-5.2-2.4-6-6z" />
      <path d="M10 11h.01M14.5 9.5h.01M15.5 14.5h.01" />
    </svg>
  );
}

const ICONS = { apple: Apple, citrus: Citrus, carrot: Carrot, potato: Potato, wheat: Wheat, leaf: Leaf, egg: Egg };

export function CategoryIcon({ icon, ...props }: { icon: string } & LucideProps) {
  const Icon = ICONS[icon as keyof typeof ICONS] ?? Leaf;
  return <Icon {...props} />;
}

// Ícono por slug de categoría (para fotos que faltan)
export const CATEGORY_ICON: Record<string, string> = {
  frutas: "apple", citricos: "citrus", verduras: "carrot", tuberculos: "potato", granos: "wheat", hierbas: "leaf",
  granja: "egg",
};
