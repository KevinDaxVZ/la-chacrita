import Link from "next/link";
import type { Category } from "@/lib/types";
import { CategoryIcon } from "../category-icon";

export function CategoryRail({ categories, active }: { categories: Category[]; active?: string }) {
  return (
    <ul className="-mx-4 flex gap-3 overflow-x-auto px-4 pb-1 [scrollbar-width:none]" aria-label="Categorías">
      {categories.map((c) => {
        const on = c.slug === active;
        return (
          <li key={c.slug} className="shrink-0">
            <Link href={on ? "/buscar" : `/buscar?cat=${c.slug}`} aria-current={on ? "true" : undefined}
              className="group flex w-20 flex-col items-center gap-1.5 text-center text-sm font-bold leading-tight">
              <span className={`flex size-16 items-center justify-center rounded-full transition-colors ${
                on ? "bg-chacra text-white" : "bg-superficie text-chacra ring-1 ring-linea group-hover:bg-brote"}`}>
                <CategoryIcon icon={c.icon} size={30} strokeWidth={1.75} />
              </span>
              {c.name}
            </Link>
          </li>
        );
      })}
    </ul>
  );
}
