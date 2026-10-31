"use client";

import { Minus, Plus } from "lucide-react";
import { setQty, useCart, type Cart, type CartItem } from "@/lib/cart";
import { formatQty, UNIT } from "@/lib/format";
import type { Product } from "@/lib/types";

const round = (n: number) => Math.round(n * 100) / 100;

/** Botones grandes de − cantidad +. Respeta mínimo, salto y stock. */
export function QtyStepper({ item, onChange, label }: { item: CartItem | Product & { qty: number }; onChange: (q: number) => void; label: string }) {
  const unit = UNIT[item.unit];
  const atMax = item.qty + item.step > item.stock;
  return (
    <div className="inline-flex items-center rounded-2xl bg-chacra text-white" role="group" aria-label={`Cantidad de ${label}`}>
      <button type="button" onClick={() => onChange(item.qty - item.step < item.min_qty ? 0 : round(item.qty - item.step))}
        className="flex size-13 items-center justify-center rounded-2xl hover:bg-chacra-oscuro" aria-label="Quitar">
        <Minus size={22} />
      </button>
      <span className="min-w-20 text-center font-bold leading-tight" aria-live="polite">
        {formatQty(item.qty)}
        <span className="block text-xs font-normal">{item.qty === 1 ? unit.one : unit.many}</span>
      </span>
      <button type="button" disabled={atMax} onClick={() => onChange(round(item.qty + item.step))}
        className="flex size-13 items-center justify-center rounded-2xl hover:bg-chacra-oscuro disabled:opacity-40" aria-label="Agregar uno más">
        <Plus size={22} />
      </button>
    </div>
  );
}

export function AddToCart({ product, farm }: { product: Product; farm: Cart["farm"] }) {
  const cart = useCart(farm.slug);
  const item = cart?.items.find((i) => i.id === product.id);
  if (product.stock <= 0) return <span className="font-bold text-apagado">Agotado</span>;
  if (item) return <QtyStepper item={item} label={product.name} onChange={(q) => setQty(farm, product, q)} />;
  return (
    <button type="button" onClick={() => setQty(farm, product, product.min_qty)}
      className="inline-flex min-h-13 items-center gap-1.5 rounded-2xl bg-superficie px-5 text-lg font-bold text-chacra ring-2 ring-chacra hover:bg-brote">
      <Plus size={22} aria-hidden="true" /> Agregar
    </button>
  );
}
