"use client";

import Link from "next/link";
import { Photo } from "@/components/photo";
import { QtyStepper } from "@/components/catalog/add-to-cart";
import { ButtonLink, Empty, PageTitle } from "@/components/ui";
import { cartTotal, setQty, useCarts } from "@/lib/cart";
import { formatPrice } from "@/lib/format";

export default function Page() {
  const carts = Object.values(useCarts());
  return (
    <div className="mx-auto max-w-3xl px-4 py-6">
      <PageTitle sub={carts.length > 1 ? "Cada chacra es un pedido aparte: confírmalos uno por uno." : undefined}>
        Tu carrito
      </PageTitle>
      {carts.length === 0 && (
        <Empty title="Tu carrito está vacío">
          <p>Busca lo que necesitas y agrégalo desde la chacra que prefieras.</p>
          <ButtonLink href="/buscar" className="mt-4">Buscar productos</ButtonLink>
        </Empty>
      )}
      <div className="space-y-6">
        {carts.map((cart) => (
          <section key={cart.farm.slug} aria-label={`Pedido a ${cart.farm.name}`} className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
            <h2 className="text-xl font-bold">
              <Link href={`/chacra/${cart.farm.slug}`} className="hover:underline">{cart.farm.name}</Link>
            </h2>
            <ul className="mt-3 divide-y divide-linea">
              {cart.items.map((item) => (
                <li key={item.id} className="flex flex-wrap items-center gap-3 py-3">
                  <Photo src={item.image} alt={item.name} sizes="64px" className="size-16 shrink-0 rounded-xl" />
                  <div className="min-w-0 flex-1">
                    <p className="font-bold">{item.name}</p>
                    <p className="text-apagado">{formatPrice(item.price * item.qty)}</p>
                  </div>
                  <QtyStepper item={item} label={item.name} onChange={(q) => setQty(cart.farm, item, q)} />
                </li>
              ))}
            </ul>
            <div className="mt-3 flex flex-wrap items-center justify-between gap-3 border-t border-linea pt-4">
              <p className="text-lg">Total <b className="text-2xl">{formatPrice(cartTotal(cart))}</b></p>
              <ButtonLink href={`/carrito/${cart.farm.slug}`}>Pedir a {cart.farm.name}</ButtonLink>
            </div>
          </section>
        ))}
      </div>
    </div>
  );
}
