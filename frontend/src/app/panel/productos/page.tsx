"use client";

import { useEffect, useState } from "react";
import { Plus } from "lucide-react";
import { RequireRole } from "@/components/auth/require-role";
import { Photo } from "@/components/photo";
import { Button, ButtonLink, Empty, Notice, PageTitle } from "@/components/ui";
import { api, ApiError, patch } from "@/lib/api";
import { formatPrice, formatQty, UNIT } from "@/lib/format";
import type { MyProduct } from "@/lib/types";

/** Lista de productos: pausar cuando se acaba la temporada y corregir precio o stock sin entrar a otra pantalla. */
function Products() {
  const [items, setItems] = useState<MyProduct[] | null>(null);
  const [editing, setEditing] = useState<number | null>(null);
  const [price, setPrice] = useState("");
  const [stock, setStock] = useState("");
  const [error, setError] = useState("");

  useEffect(() => { api<MyProduct[]>("/farms/me/products").then(setItems).catch(() => setItems([])); }, []);

  async function save(id: number, data: Record<string, unknown>) {
    setError("");
    try {
      const p = await patch<MyProduct>(`/farms/me/products/${id}`, data);
      setItems((all) => all!.map((x) => (x.id === id ? p : x)));
      setEditing(null);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "No hay conexión.");
    }
  }

  if (!items) return <div className="h-64 animate-pulse rounded-3xl bg-linea/60" />;
  return (
    <div className="space-y-3">
      <ButtonLink href="/panel/publicar" className="w-full"><Plus size={22} aria-hidden="true" /> Publicar un producto</ButtonLink>
      {error && <Notice kind="error">{error}</Notice>}
      {items.length === 0 && <Empty title="Todavía no publicaste nada" />}
      <ul className="space-y-3">
        {items.map((p) => (
          <li key={p.id} className={`rounded-3xl bg-superficie p-3 ring-1 ring-linea ${p.is_active ? "" : "opacity-70"}`}>
            <div className="flex items-center gap-3">
              <Photo src={p.image} alt={p.name} category={p.category} sizes="64px" className="size-16 shrink-0 rounded-2xl" />
              <div className="min-w-0 flex-1">
                <p className="text-lg font-bold leading-tight">{p.name}</p>
                <p>{formatPrice(p.price)} {UNIT[p.unit].per}. Quedan <b>{formatQty(p.stock)} {UNIT[p.unit].many}</b></p>
                {!p.is_active && <p className="font-bold text-apagado">En pausa: no se ve en la tienda</p>}
                {p.hidden && <p className="font-bold text-aji">Oculto por moderación</p>}
              </div>
            </div>
            {editing === p.id ? (
              <form onSubmit={(e) => { e.preventDefault(); save(p.id, { price: price.replace(",", "."), stock: stock.replace(",", ".") }); }}
                className="mt-3 grid grid-cols-2 gap-2">
                <label className="block"><span className="text-sm font-bold">Precio (S/)</span>
                  <input inputMode="decimal" value={price} onChange={(e) => setPrice(e.target.value)} required
                    className="mt-1 min-h-12 w-full rounded-xl border-2 border-linea px-3 text-lg font-bold focus:border-chacra" /></label>
                <label className="block"><span className="text-sm font-bold">Stock ({UNIT[p.unit].many})</span>
                  <input inputMode="decimal" value={stock} onChange={(e) => setStock(e.target.value)} required
                    className="mt-1 min-h-12 w-full rounded-xl border-2 border-linea px-3 text-lg font-bold focus:border-chacra" /></label>
                <Button type="submit">Guardar</Button>
                <Button type="button" variant="secondary" onClick={() => setEditing(null)}>Cancelar</Button>
              </form>
            ) : (
              <div className="mt-3 grid grid-cols-2 gap-2">
                <Button variant="secondary" onClick={() => { setEditing(p.id); setPrice(String(p.price)); setStock(String(p.stock)); }}>
                  Cambiar precio o stock
                </Button>
                <Button variant={p.is_active ? "secondary" : "primary"} onClick={() => save(p.id, { is_active: !p.is_active })}>
                  {p.is_active ? "Pausar" : "Volver a vender"}
                </Button>
              </div>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}

export default function Page() {
  return (
    <div className="mx-auto max-w-2xl px-4 py-6">
      <PageTitle sub="Pausa lo que se te acabó; vuelves a activarlo cuando tengas cosecha.">Mis productos</PageTitle>
      <RequireRole><Products /></RequireRole>
    </div>
  );
}
