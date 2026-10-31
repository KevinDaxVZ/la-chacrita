import Image from "next/image";
import { CATEGORY_ICON, CategoryIcon } from "./category-icon";

/** Foto de producto o chacra; si falta, un ícono de su categoría sobre verde suave. */
export function Photo({ src, alt, category, sizes, className = "", priority = false }: {
  src: string | null;
  alt: string;
  category?: string;
  sizes: string;
  className?: string;
  priority?: boolean;
}) {
  return (
    <div className={`relative overflow-hidden bg-brote ${className}`}>
      {src ? (
        <Image src={src} alt={alt} fill sizes={sizes} priority={priority} className="object-cover" />
      ) : (
        <div className="flex size-full items-center justify-center text-chacra/60" role="img" aria-label={alt}>
          <CategoryIcon icon={CATEGORY_ICON[category ?? ""] ?? "leaf"} size={40} strokeWidth={1.5} />
        </div>
      )}
    </div>
  );
}
