"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { FileSpreadsheet } from "lucide-react";
import { RequireRole } from "@/components/auth/require-role";
import { Button, Notice, PageTitle } from "@/components/ui";
import { api, ApiError, download, post } from "@/lib/api";
import { formatDate, formatPrice, STATUS } from "@/lib/format";
import type { OrderStatus } from "@/lib/types";

type AdminReview = { id: number; author: string; stars: number; comment: string; hidden: boolean; direction: string };
type AdminProduct = { id: number; name: string; farm: string; farm_slug: string; price: number; hidden: boolean };
type AdminFarm = { id: number; slug: string; name: string; owner: string; phone: string; district: string; verified: boolean; hidden: boolean };
type AdminDispute = {
  id: number; order_id: number; order_status: OrderStatus; order_total: number; farm: string; buyer: string; author: string;
  author_role: "buyer" | "farmer"; reason: string; status: "open" | "resolved"; resolution: string | null; created_at: string;
};

/** Reclamos de compradores o agricultores: se leen, se coordina con las partes y se registra cómo se resolvió. */
function Disputes() {
  const [items, setItems] = useState<AdminDispute[]>([]);
  const [drafts, setDrafts] = useState<Record<number, string>>({});
  const [error, setError] = useState("");

  useEffect(() => {
    api<AdminDispute[]>("/admin/disputes").then(setItems).catch(() => null);
  }, []);

  async function resolve(d: AdminDispute) {
    setError("");
    try {
      const done = await post<AdminDispute>(`/admin/disputes/${d.id}/resolve`, { resolution: drafts[d.id] ?? "" });
      setItems((all) => all.map((x) => (x.id === d.id ? done : x)));
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "No hay conexión.");
    }
  }

  const open = items.filter((d) => d.status === "open").length;
  return (
    <section>
      <h2 className="text-2xl font-bold">Reclamos {open > 0 && <span className="rounded-full bg-cartulina px-2.5 text-xl">{open}</span>}</h2>
      {error && <div className="mt-3"><Notice kind="error">{error}</Notice></div>}
      {items.length === 0 && <p className="mt-3 text-apagado">No hay reclamos.</p>}
      <ul className="mt-3 space-y-3">
        {items.map((d) => (
          <li key={d.id} className={`rounded-3xl bg-superficie p-4 ring-1 ring-linea ${d.status === "resolved" ? "opacity-70" : ""}`}>
            <p className="text-sm text-apagado">
              <Link href={`/pedidos/${d.order_id}`} className="font-bold underline">Pedido #{d.order_id}</Link>, {d.farm}, {formatPrice(d.order_total)}, {STATUS[d.order_status]}. {formatDate(d.created_at)}
            </p>
            <p className="mt-1"><b>{d.author}</b> ({d.author_role === "buyer" ? "comprador" : "agricultor"}): “{d.reason}”</p>
            {d.status === "resolved" ? (
              <p className="mt-2 rounded-2xl bg-brote/60 p-3"><b>Resuelto:</b> {d.resolution}</p>
            ) : (
              <div className="mt-2 flex flex-wrap gap-2">
                <input value={drafts[d.id] ?? ""} onChange={(e) => setDrafts({ ...drafts, [d.id]: e.target.value })}
                  placeholder="Cómo se resolvió (lo verán ambas partes)" aria-label={`Respuesta al reclamo ${d.id}`}
                  className="min-h-13 min-w-0 flex-1 rounded-2xl border-2 border-linea px-3 text-lg outline-none focus:border-chacra" />
                <Button onClick={() => resolve(d)} disabled={!(drafts[d.id] ?? "").trim()}>Marcar resuelto</Button>
              </div>
            )}
          </li>
        ))}
      </ul>
    </section>
  );
}

/** Moderación: ocultar reseñas o productos que incumplen normas y verificar chacras. */
function Moderation() {
  const [reviews, setReviews] = useState<AdminReview[]>([]);
  const [products, setProducts] = useState<AdminProduct[]>([]);
  const [farms, setFarms] = useState<AdminFarm[]>([]);

  useEffect(() => {
    api<AdminReview[]>("/admin/reviews").then(setReviews).catch(() => null);
    api<AdminProduct[]>("/admin/products").then(setProducts).catch(() => null);
    api<AdminFarm[]>("/admin/farms").then(setFarms).catch(() => null);
  }, []);

  async function flag<T extends { id: number }>(path: string, field: keyof T, item: T, set: (fn: (all: T[]) => T[]) => void) {
    const value = !item[field];
    await post(`/admin/${path}/${item.id}/${String(field)}`, { value });
    set((all) => all.map((x) => (x.id === item.id ? { ...x, [field]: value } : x)));
  }

  return (
    <div className="space-y-10">
      <section className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
        <h2 className="text-2xl font-bold">Reporte general</h2>
        <p className="text-apagado">Ventas por agricultor, productos más pedidos, calificación promedio y pedidos por estado.</p>
        <Button variant="secondary" className="mt-3" onClick={() => download("/admin/reports/general.xlsx", "reporte-general-la-chacrita.xlsx")}>
          <FileSpreadsheet size={22} aria-hidden="true" /> Descargar en Excel
        </Button>
      </section>
      <Disputes />
      <section>
        <h2 className="text-2xl font-bold">Chacras</h2>
        <ul className="mt-3 divide-y divide-linea rounded-3xl bg-superficie ring-1 ring-linea">
          {farms.map((f) => (
            <li key={f.id} className="flex flex-wrap items-center gap-3 p-3">
              <div className="min-w-0 flex-1"><Link href={`/chacra/${f.slug}`} className="font-bold underline">{f.name}</Link>
                <p className="text-sm text-apagado">{f.owner}, {f.phone}, {f.district}</p></div>
              <Button variant="secondary" onClick={() => flag("farms", "verified", f, setFarms)}>{f.verified ? "Quitar verificado" : "Verificar"}</Button>
              <Button variant={f.hidden ? "primary" : "danger"} onClick={() => flag("farms", "hidden", f, setFarms)}>{f.hidden ? "Mostrar" : "Ocultar"}</Button>
            </li>
          ))}
        </ul>
      </section>
      <section>
        <h2 className="text-2xl font-bold">Reseñas recientes</h2>
        <ul className="mt-3 divide-y divide-linea rounded-3xl bg-superficie ring-1 ring-linea">
          {reviews.map((r) => (
            <li key={r.id} className={`flex flex-wrap items-center gap-3 p-3 ${r.hidden ? "opacity-60" : ""}`}>
              <div className="min-w-0 flex-1"><p><b>{r.author}</b> <span className="text-maiz">{"★".repeat(r.stars)}</span>
                <span className="text-sm text-apagado"> {r.direction === "to_farm" ? "a la chacra" : "al comprador"}</span></p>
                <p>{r.comment || <i className="text-apagado">Sin comentario</i>}</p></div>
              <Button variant={r.hidden ? "primary" : "danger"} onClick={() => flag("reviews", "hidden", r, setReviews)}>{r.hidden ? "Mostrar" : "Ocultar"}</Button>
            </li>
          ))}
        </ul>
      </section>
      <section>
        <h2 className="text-2xl font-bold">Productos recientes</h2>
        <ul className="mt-3 divide-y divide-linea rounded-3xl bg-superficie ring-1 ring-linea">
          {products.map((p) => (
            <li key={p.id} className={`flex flex-wrap items-center gap-3 p-3 ${p.hidden ? "opacity-60" : ""}`}>
              <div className="min-w-0 flex-1"><p className="font-bold">{p.name}</p><p className="text-sm text-apagado">{p.farm}</p></div>
              <Button variant={p.hidden ? "primary" : "danger"} onClick={() => flag("products", "hidden", p, setProducts)}>{p.hidden ? "Mostrar" : "Ocultar"}</Button>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}

export default function Page() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-6">
      <PageTitle>Administración</PageTitle>
      <RequireRole roles={["admin"]}><Moderation /></RequireRole>
    </div>
  );
}
