"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { FileSpreadsheet, Plus } from "lucide-react";
import { RequireRole } from "@/components/auth/require-role";
import { useSession } from "@/components/auth/session-provider";
import { StatusBadge } from "@/components/order/status";
import { Button, ButtonLink, Empty, Notice } from "@/components/ui";
import { api, download } from "@/lib/api";
import { DELIVERY, formatDate, formatPrice, formatTime, qtyLabel } from "@/lib/format";
import type { Order, Summary } from "@/lib/types";

function OrderCard({ order }: { order: Order }) {
  return (
    <Link href={`/pedidos/${order.id}`} className="block rounded-3xl bg-superficie p-4 ring-1 ring-linea hover:ring-chacra">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <p className="text-lg font-bold">{order.buyer.name}</p>
        <StatusBadge status={order.status} />
      </div>
      <p className="mt-1">{order.items.map((i) => `${i.name} (${qtyLabel(i.quantity, i.unit)})`).join(", ")}</p>
      <p className="mt-1 text-apagado">
        {DELIVERY[order.delivery_type]}{order.desired_date ? `, para el ${formatDate(order.desired_date)}` : ""}
      </p>
      <p className="mt-1 flex justify-between text-lg">
        <b>{formatPrice(order.total)}</b>
        {order.status === "pending" && <span className="text-sm text-aji">Responde antes del {formatDate(order.expires_at)}, {formatTime(order.expires_at)}</span>}
      </p>
    </Link>
  );
}

function Dashboard() {
  const { user } = useSession();
  const [summary, setSummary] = useState<Summary | null>(null);
  const [fresh, setFresh] = useState<Order[]>([]);
  const [active, setActive] = useState<Order[]>([]);
  const [reportError, setReportError] = useState("");

  const load = useCallback(() => {
    api<Summary>("/farms/me/summary").then(setSummary).catch(() => null);
    api<Order[]>("/farms/me/orders?group=new").then(setFresh).catch(() => null);
    api<Order[]>("/farms/me/orders?group=active").then(setActive).catch(() => null);
  }, []);

  useEffect(() => {
    load();
    // Pedidos nuevos sin recargar (las notificaciones push llegan en la fase F1)
    const t = setInterval(() => { if (document.visibilityState === "visible") load(); }, 30000);
    return () => clearInterval(t);
  }, [load]);

  if (!user?.farm_slug) {
    return <Empty title="Aún no tienes una chacra"><ButtonLink href="/vender" className="mt-4">Crear mi chacra</ButtonLink></Empty>;
  }

  const stats = summary && [
    { label: "Vendido este mes", value: formatPrice(summary.sales_month) },
    { label: "Pedidos entregados", value: String(summary.orders_month) },
    { label: "Tu calificación", value: summary.rating_count >= 3 && summary.rating_average ? `★ ${summary.rating_average.toFixed(1)}` : "Nuevo" },
    { label: "Productos a la venta", value: String(summary.products_active) },
  ];

  return (
    <div className="space-y-8">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-3xl font-bold">Mi chacra</h1>
        <Link href={`/chacra/${user.farm_slug}`} className="font-bold text-chacra underline">Ver cómo me ven</Link>
      </div>

      <ButtonLink href="/panel/publicar" className="min-h-16 w-full text-xl">
        <Plus size={26} aria-hidden="true" /> Publicar un producto
      </ButtonLink>

      {stats && (
        <dl className="grid grid-cols-2 gap-3 lg:grid-cols-4">
          {stats.map((s) => (
            <div key={s.label} className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
              <dt className="text-apagado">{s.label}</dt>
              <dd className="mt-1 text-2xl font-bold">{s.value}</dd>
            </div>
          ))}
        </dl>
      )}

      <section aria-labelledby="nuevos">
        <h2 id="nuevos" className="text-2xl font-bold">Pedidos nuevos {fresh.length > 0 && <span className="rounded-full bg-cartulina px-2.5 text-xl">{fresh.length}</span>}</h2>
        <p className="text-apagado">Confírmalos o recházalos. Si no respondes en 24 horas se cancelan solos.</p>
        <ul className="mt-3 space-y-3">
          {fresh.map((o) => <li key={o.id}><OrderCard order={o} /></li>)}
        </ul>
        {fresh.length === 0 && <p className="mt-3 rounded-3xl border-2 border-dashed border-linea p-6 text-center text-apagado">No tienes pedidos nuevos por ahora.</p>}
      </section>

      <section aria-labelledby="curso">
        <h2 id="curso" className="text-2xl font-bold">Por preparar y entregar</h2>
        <ul className="mt-3 space-y-3">
          {active.map((o) => <li key={o.id}><OrderCard order={o} /></li>)}
        </ul>
        {active.length === 0 && <p className="mt-3 text-apagado">Nada pendiente.</p>}
      </section>

      <ButtonLink href="/panel/productos" variant="secondary" className="w-full">
        Mis productos{summary ? ` (${summary.products_active + summary.products_paused})` : ""}
      </ButtonLink>

      <section aria-labelledby="reportes" className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
        <h2 id="reportes" className="text-xl font-bold">Mis reportes</h2>
        <p className="text-apagado">Tus pedidos, lo que más se vende y tu inventario, para abrir en Excel.</p>
        <div className="mt-3 grid gap-2 sm:grid-cols-2">
          <Button variant="secondary" onClick={() => download("/farms/me/reports/ventas.xlsx", "ventas-la-chacrita.xlsx").catch((e) => setReportError(e.message))}>
            <FileSpreadsheet size={22} aria-hidden="true" /> Descargar ventas (Excel)
          </Button>
          <Button variant="secondary" onClick={() => download("/farms/me/reports/pedidos.csv", "pedidos-la-chacrita.csv").catch((e) => setReportError(e.message))}>
            Pedidos (CSV)
          </Button>
        </div>
        {reportError && <div className="mt-3"><Notice kind="error">{reportError}</Notice></div>}
      </section>
    </div>
  );
}

export default function Page() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-6">
      <RequireRole><Dashboard /></RequireRole>
    </div>
  );
}
