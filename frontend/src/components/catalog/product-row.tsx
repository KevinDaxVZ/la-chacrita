import Link from "next/link";
import { MapPin } from "lucide-react";
import { formatKm, formatPrice, formatQty, UNIT, unitDetail } from "@/lib/format";
import type { Product } from "@/lib/types";
import { Photo } from "../photo";
import { PriceTag, Stars } from "../ui";
import { AddToCart } from "./add-to-cart";

/** Fila de producto: foto, nombre, precio en cartulina y botón para agregar. Con `showFarm`, también la chacra. */
export function ProductRow({ product, farm, showFarm = false }: {
  product: Product;
  farm: { slug: string; name: string; cover_url: string | null };
  showFarm?: boolean;
}) {
  const detail = unitDetail(product.unit, product.unit_kg);
  return (
    <article className="flex gap-4 rounded-3xl bg-superficie p-3 ring-1 ring-linea">
      <Photo src={product.image} alt={product.name} category={product.category} sizes="112px"
        className="size-28 shrink-0 rounded-2xl" />
      <div className="flex min-w-0 flex-1 flex-col justify-between gap-2">
        <div>
          <h3 className="text-lg font-bold leading-tight">{product.name}</h3>
          {showFarm && product.farm && (
            <Link href={`/chacra/${product.farm.slug}`} className="mt-0.5 flex flex-wrap items-center gap-x-2 text-apagado hover:underline">
              <span>{product.farm.name}</span>
              <span className="inline-flex items-center gap-0.5 text-sm font-bold text-tierra">
                <MapPin size={14} className="text-chacra" aria-hidden="true" />{formatKm(product.farm.distance_km)}
              </span>
              <Stars rating={product.farm.rating} size="sm" />
            </Link>
          )}
          <p className="mt-1 text-sm text-apagado">
            {[detail, product.unit !== "kg" && product.price_per_kg ? `${formatPrice(product.price_per_kg)} el kilo` : null,
              product.min_qty > 1 ? `mínimo ${formatQty(product.min_qty)} ${UNIT[product.unit].many}` : null]
              .filter(Boolean).join(". ")}
          </p>
        </div>
        <div className="flex flex-wrap items-center justify-between gap-3">
          <PriceTag price={product.price} unit={product.unit} />
          <AddToCart product={product} farm={farm} />
        </div>
      </div>
    </article>
  );
}
