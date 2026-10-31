"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { RequireRole } from "@/components/auth/require-role";
import { StatusBadge } from "@/components/order/status";
import { ButtonLink, Empty, PageTitle } from "@/components/ui";
import { api } from "@/lib/api";
import { formatDate, formatPrice } from "@/lib/format";
import type { Order } from "@/lib/types";

function Orders() {
  const [orders, setOrders] = useState<Order[] | null>(null);
  useEffect(() => { api<Order[]>("/orders").then(setOrders).catch(() => setOrders([])); }, []);
  if (!orders) return <div className="h-64 animate-pulse rounded-3xl bg-linea/60" />;
  if (!orders.length) {
    return (
      <Empty title="Aún no hiciste pedidos">
        <ButtonLink href="/" className="mt-4">Ver chacras cerca</ButtonLink>
      </Empty>
    );
  }
  return (
    <ul className="space-y-3">
      {orders.map((o) => (
        <li key={o.id}>
          <Link href={`/pedidos/${o.id}`} className="block rounded-3xl bg-superficie p-4 ring-1 ring-linea hover:ring-chacra">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="text-lg font-bold">{o.farm.name}</p>
              <StatusBadge status={o.status} />
            </div>
            <p className="mt-1 text-apagado">
              {formatDate(o.created_at)}. {o.items.map((i) => i.name).join(", ")}
            </p>
            <p className="mt-1 text-lg font-bold">{formatPrice(o.total)}</p>
          </Link>
        </li>
      ))}
    </ul>
  );
}

export default function Page() {
  return (
    <div className="mx-auto max-w-2xl px-4 py-6">
      <PageTitle>Mis pedidos</PageTitle>
      <RequireRole><Orders /></RequireRole>
    </div>
  );
}
