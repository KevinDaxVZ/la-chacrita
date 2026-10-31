"use client";

import { useParams, useRouter } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { Bike, Store, Users } from "lucide-react";
import { PhoneLogin } from "@/components/auth/phone-login";
import { useSession } from "@/components/auth/session-provider";
import { Button, ButtonLink, Empty, Field, Notice, PageTitle } from "@/components/ui";
import { api, ApiError, post } from "@/lib/api";
import { cartTotal, clearCart, useCart } from "@/lib/cart";
import { DELIVERY, formatPrice, qtyLabel } from "@/lib/format";
import { readPlace } from "@/lib/places";
import type { DeliveryType, FarmDetail, Order } from "@/lib/types";

const ICON = { pickup: Store, delivery: Bike, meetup: Users };

function Checkout() {
  const { farm: slug } = useParams<{ farm: string }>();
  const router = useRouter();
  const cart = useCart(slug);
  const { user, loading } = useSession();
  const [farm, setFarm] = useState<FarmDetail | null>(null);
  const [type, setType] = useState<DeliveryType | null>(null);
  const [address, setAddress] = useState("");
  const [date, setDate] = useState("");
  const [note, setNote] = useState("");
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  useEffect(() => {
    api<FarmDetail>(`/farms/${slug}`).then((f) => {
      setFarm(f);
      setType(f.offers_pickup ? "pickup" : f.offers_meetup ? "meetup" : "delivery");
    }).catch(() => setError("No pudimos cargar la chacra. Revisa tu conexión."));
  }, [slug]);

  if (!cart) {
    return (
      <div className="mx-auto max-w-2xl px-4 py-6">
        <Empty title="No tienes productos de esta chacra"><ButtonLink href={`/chacra/${slug}`} className="mt-4">Ver la chacra</ButtonLink></Empty>
      </div>
    );
  }

  const subtotal = cartTotal(cart);
  const fee = type === "delivery" && farm ? farm.delivery_fee : 0;
  const options = farm ? (["pickup", "delivery", "meetup"] as const).filter((t) =>
    t === "pickup" ? farm.offers_pickup : t === "delivery" ? farm.offers_delivery : farm.offers_meetup) : [];
  const detail = (t: DeliveryType) => !farm ? "" : t === "pickup" ? `En ${farm.district}. La ubicación exacta te llega al confirmar.`
    : t === "delivery" ? `${farm.delivery_fee > 0 ? formatPrice(farm.delivery_fee) : "Gratis"}, hasta ${farm.delivery_radius_km} km.`
    : `${farm.meetup_place ?? ""}${farm.meetup_day ? `. ${farm.meetup_day}` : ""}`;
  const belowMin = !!farm?.min_order && subtotal < farm.min_order;

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    if (!type || !cart) return;
    setError("");
    setPending(true);
    const place = readPlace();
    try {
      const order = await post<Order>("/orders", {
        farm: slug, delivery_type: type, note, desired_date: date || null,
        address: type === "delivery" ? address : null,
        ...(type === "delivery" && place.label.startsWith("Mi ubicación") ? { lat: place.lat, lng: place.lng } : {}),
        items: cart.items.map((i) => ({ product_id: i.id, quantity: i.qty })),
      });
      clearCart(slug);
      router.replace(`/pedidos/${order.id}?nuevo=1`);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "No hay conexión. Revisa tu internet e inténtalo otra vez.");
      setPending(false);
    }
  }

  return (
    <div className="mx-auto max-w-2xl px-4 py-6">
      <PageTitle sub={`Pedido a ${cart.farm.name}. Pagas al recibir.`}>Confirma tu pedido</PageTitle>

      <section aria-label="Productos" className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
        <ul className="divide-y divide-linea">
          {cart.items.map((i) => (
            <li key={i.id} className="flex justify-between gap-3 py-2">
              <span><b>{i.name}</b> <span className="text-apagado">{qtyLabel(i.qty, i.unit)}</span></span>
              <span className="font-bold">{formatPrice(i.price * i.qty)}</span>
            </li>
          ))}
        </ul>
      </section>

      <form onSubmit={submit} className="mt-6 space-y-6">
        <fieldset>
          <legend className="text-xl font-bold">¿Cómo lo recibes?</legend>
          <div className="mt-3 grid gap-2">
            {options.map((t) => {
              const Icon = ICON[t];
              return (
                <label key={t} className={`flex min-h-16 cursor-pointer items-center gap-3 rounded-2xl bg-superficie p-3 ring-2 ${
                  type === t ? "ring-chacra" : "ring-linea"}`}>
                  <input type="radio" name="delivery" value={t} checked={type === t} onChange={() => setType(t)} className="size-5 accent-[var(--chacra)]" />
                  <Icon size={26} className="shrink-0 text-chacra" aria-hidden="true" />
                  <span><b className="block">{DELIVERY[t]}</b><span className="text-sm text-apagado">{detail(t)}</span></span>
                </label>
              );
            })}
          </div>
        </fieldset>

        {type === "delivery" && (
          <Field label="Dirección de entrega" required value={address} onChange={(e) => setAddress(e.target.value)}
            placeholder="Calle, número y una referencia" autoComplete="street-address" />
        )}
        <Field label="¿Para qué día? (opcional)" type="date" value={date} onChange={(e) => setDate(e.target.value)}
          min={new Date().toISOString().slice(0, 10)} />
        <Field label="Mensaje para el agricultor (opcional)" value={note} onChange={(e) => setNote(e.target.value)}
          placeholder="Por ejemplo: las paltas para el domingo" maxLength={500} />

        <div className="rounded-3xl bg-superficie p-4 text-lg ring-1 ring-linea">
          <p className="flex justify-between"><span>Productos</span><span>{formatPrice(subtotal)}</span></p>
          {fee > 0 && <p className="flex justify-between"><span>Envío</span><span>{formatPrice(fee)}</span></p>}
          <p className="mt-1 flex justify-between border-t border-linea pt-2 text-2xl font-bold"><span>Total</span><span>{formatPrice(subtotal + fee)}</span></p>
          <p className="mt-1 text-sm text-apagado">Pagas al recibir, en efectivo o como acuerden. El precio final puede bajar si el agricultor ajusta el peso.</p>
        </div>

        {belowMin && <Notice kind="error">El pedido mínimo de esta chacra es {formatPrice(farm!.min_order!)}. Agrega algo más.</Notice>}
        {error && <Notice kind="error">{error}</Notice>}

        {user && (
          <Button type="submit" disabled={pending || !type || belowMin} className="w-full">
            {pending ? "Enviando pedido…" : `Hacer pedido por ${formatPrice(subtotal + fee)}`}
          </Button>
        )}
      </form>
      {!loading && !user && (
        // Fuera del <form> del pedido: PhoneLogin tiene sus propios formularios
        <section aria-labelledby="login" className="mt-6 rounded-3xl bg-brote/60 p-4">
          <h2 id="login" className="text-xl font-bold">Último paso: tu celular</h2>
          <p className="mb-4 text-apagado">Así el agricultor puede avisarte cuando tu pedido esté listo.</p>
          <PhoneLogin />
        </section>
      )}
    </div>
  );
}

export default function Page() {
  // useParams lee la URL: dentro de <Suspense> para no bloquear el prerender (cacheComponents)
  return <Suspense fallback={<div className="mx-auto mt-6 h-96 max-w-2xl animate-pulse rounded-3xl bg-linea/60" />}><Checkout /></Suspense>;
}
