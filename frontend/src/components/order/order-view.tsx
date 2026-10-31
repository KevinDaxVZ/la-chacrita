"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { Flag, MapPin, MessageCircle, Phone } from "lucide-react";
import { api, ApiError, post } from "@/lib/api";
import { DELIVERY, firstName, formatDate, formatPrice, formatQty, formatTime, qtyLabel, UNIT, whatsappLink } from "@/lib/format";
import type { Order, OrderAction } from "@/lib/types";
import { Photo } from "../photo";
import { Button, Notice, Stars } from "../ui";
import { StatusBadge, Timeline } from "./status";

const ACTION: Record<OrderAction, { label: string; variant: "primary" | "danger"; ask?: string }> = {
  confirm: { label: "Confirmar pedido", variant: "primary" },
  ready: { label: "Ya está listo", variant: "primary" },
  deliver: { label: "Ya lo entregué", variant: "primary" },
  reject: { label: "No puedo atenderlo", variant: "danger", ask: "El comprador verá que no pudiste atenderlo." },
  "no-show": { label: "No vino a recoger", variant: "danger", ask: "El pedido se cancela y el stock vuelve a tu lista." },
  "farmer-cancel": { label: "Cancelar pedido", variant: "danger", ask: "El stock vuelve a tu lista. Avísale al comprador." },
  cancel: { label: "Cancelar mi pedido", variant: "danger", ask: "El agricultor ya no lo preparará." },
};

const ACTIVE = ["pending", "confirmed", "ready"];

export function OrderView({ id, isNew = false }: { id: number; isNew?: boolean }) {
  const [order, setOrder] = useState<Order | null>(null);
  const [error, setError] = useState("");
  const [pending, setPending] = useState<string | null>(null);
  const [asking, setAsking] = useState<OrderAction | null>(null);
  const [adjust, setAdjust] = useState<Record<number, string> | null>(null);

  const load = useCallback(() => api<Order>(`/orders/${id}`).then(setOrder).catch((e) =>
    setError(e instanceof ApiError ? e.message : "No hay conexión.")), [id]);

  useEffect(() => {
    load();
    // Mientras el pedido avanza, se actualiza solo (sin llamar por teléfono)
    const t = setInterval(() => { if (document.visibilityState === "visible") load(); }, 30000);
    return () => clearInterval(t);
  }, [load]);

  if (!order) return error ? <Notice kind="error">{error}</Notice> : <div className="h-96 animate-pulse rounded-3xl bg-linea/60" />;

  const farmer = order.my_role === "farmer";
  const other = farmer ? order.buyer.name : order.farm.name;
  const phone = farmer ? order.buyer.phone : order.farm.phone;

  async function act(action: OrderAction) {
    setError("");
    setPending(action);
    try {
      const quantities = action === "confirm" && adjust
        ? Object.fromEntries(Object.entries(adjust).filter(([, v]) => v !== "").map(([k, v]) => [k, v.replace(",", ".")]))
        : undefined;
      setOrder(await post<Order>(`/orders/${id}/${action}`, quantities ? { quantities } : undefined));
      setAsking(null);
      setAdjust(null);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "No hay conexión. Inténtalo otra vez.");
      if (e instanceof ApiError && e.status === 409) load();
    } finally {
      setPending(null);
    }
  }

  return (
    <div className="space-y-6">
      {isNew && order.status === "pending" && (
        <Notice kind="ok">¡Pedido enviado! {order.farm.name} tiene 24 horas para confirmarlo. Esta página se actualiza sola.</Notice>
      )}
      <header>
        <p className="text-apagado">Pedido #{order.id}, {formatDate(order.created_at)}</p>
        <h1 className="mt-1 text-3xl font-bold leading-tight">
          {farmer ? `Pedido de ${order.buyer.name}` : <Link href={`/chacra/${order.farm.slug}`} className="hover:underline">{order.farm.name}</Link>}
        </h1>
        <div className="mt-2"><StatusBadge status={order.status} /></div>
      </header>

      <section aria-label="Estado" className="rounded-3xl bg-superficie p-4 ring-1 ring-linea"><Timeline order={order} /></section>

      {farmer && order.buyer.reputation && order.status === "pending" && (
        <section aria-label="Sobre el comprador" className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
          <p className="font-bold">Sobre {firstName(order.buyer.name)}</p>
          <p className="mt-1 flex flex-wrap items-center gap-x-4 gap-y-1">
            <Stars rating={{ average: order.buyer.reputation.average, count: order.buyer.reputation.count }} size="sm" />
            <span>{order.buyer.reputation.delivered} pedidos recibidos</span>
            {order.buyer.reputation.no_shows > 0 && <span className="font-bold text-aji">{order.buyer.reputation.no_shows} veces no vino</span>}
          </p>
        </section>
      )}

      {phone && ACTIVE.includes(order.status) && (
        <section aria-label="Contacto" className="grid gap-2 sm:grid-cols-2">
          <a href={whatsappLink(phone, farmer
              ? `Hola ${firstName(order.buyer.name)}, te escribo de ${order.farm.name} por tu pedido #${order.id} de La Chacrita.`
              : `Hola, te escribo por mi pedido #${order.id} de La Chacrita.`)}
            target="_blank" rel="noopener"
            className="flex min-h-14 items-center justify-center gap-2 rounded-2xl bg-[#25d366] text-lg font-bold text-tierra">
            <MessageCircle size={22} aria-hidden="true" /> Escribir por WhatsApp
          </a>
          <a href={`tel:${phone}`} className="flex min-h-14 items-center justify-center gap-2 rounded-2xl bg-superficie text-lg font-bold ring-2 ring-linea">
            <Phone size={22} aria-hidden="true" /> Llamar a {farmer ? firstName(other) : "la chacra"}
          </a>
        </section>
      )}

      <section aria-labelledby="entrega" className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
        <h2 id="entrega" className="text-xl font-bold">{DELIVERY[order.delivery_type]}</h2>
        <p className="mt-1 text-lg">
          {order.delivery_type === "delivery" && order.address}
          {order.delivery_type === "meetup" && [order.farm.meetup_place, order.farm.meetup_day].filter(Boolean).join(". ")}
          {order.delivery_type === "pickup" && `En la chacra, ${order.farm.district}.`}
        </p>
        {order.farm.pickup_lat !== null && (
          <a href={`https://www.google.com/maps/dir/?api=1&destination=${order.farm.pickup_lat},${order.farm.pickup_lng}`}
            target="_blank" rel="noopener" className="mt-2 inline-flex items-center gap-1.5 font-bold text-chacra underline">
            <MapPin size={18} aria-hidden="true" /> Cómo llegar a la chacra
          </a>
        )}
        {order.desired_date && <p className="mt-1">Para el {formatDate(order.desired_date)}</p>}
        {order.note && <p className="mt-2 rounded-2xl bg-fondo p-3">“{order.note}”</p>}
      </section>

      <section aria-labelledby="productos" className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
        <h2 id="productos" className="text-xl font-bold">Productos</h2>
        <ul className="mt-2 divide-y divide-linea">
          {order.items.map((i) => (
            <li key={i.id} className="flex items-center gap-3 py-2">
              <Photo src={i.image} alt={i.name} sizes="56px" className="size-14 shrink-0 rounded-xl" />
              <div className="min-w-0 flex-1">
                <p className="font-bold">{i.name}</p>
                <p className="text-apagado">{qtyLabel(i.quantity, i.unit)} a {formatPrice(i.unit_price)}</p>
              </div>
              {adjust ? (
                <label className="flex items-center gap-1.5">
                  <span className="sr-only">Cantidad final de {i.name}</span>
                  <input inputMode="decimal" value={adjust[i.id] ?? ""} placeholder={formatQty(i.quantity)}
                    onChange={(e) => setAdjust({ ...adjust, [i.id]: e.target.value })}
                    className="min-h-12 w-20 rounded-xl border-2 border-linea px-2 text-center text-lg font-bold focus:border-chacra" />
                  <span className="text-sm">{UNIT[i.unit].many}</span>
                </label>
              ) : <span className="font-bold">{formatPrice(i.subtotal)}</span>}
            </li>
          ))}
        </ul>
        {order.delivery_fee > 0 && <p className="flex justify-between border-t border-linea pt-2"><span>Envío</span><span>{formatPrice(order.delivery_fee)}</span></p>}
        <p className="mt-1 flex justify-between border-t border-linea pt-2 text-2xl font-bold"><span>Total</span><span>{formatPrice(order.total)}</span></p>
        <p className="text-sm text-apagado">Se paga al recibir.</p>
      </section>

      {error && <Notice kind="error">{error}</Notice>}

      {order.actions.length > 0 && (
        <section aria-label="Acciones" className="space-y-2">
          {order.status === "pending" && farmer && (
            <p className="text-apagado">Si confirmas, el stock se descuenta. Tienes hasta las {formatTime(order.expires_at)} del {formatDate(order.expires_at)}.</p>
          )}
          {order.actions.map((a) => {
            const spec = ACTION[a];
            if (asking === a) {
              return (
                <div key={a} role="alertdialog" aria-label={spec.label} className="rounded-2xl bg-aji/10 p-4">
                  <p className="font-bold">¿Seguro? {spec.ask}</p>
                  <div className="mt-3 grid grid-cols-2 gap-2">
                    <Button variant="danger" onClick={() => act(a)} disabled={!!pending}>{pending === a ? "Un momento…" : `Sí, ${spec.label.toLowerCase()}`}</Button>
                    <Button variant="secondary" onClick={() => setAsking(null)}>No</Button>
                  </div>
                </div>
              );
            }
            return (
              // "Ya lo entregué" sin pasar por "listo" es un atajo: secundario si "listo" también está
              <Button key={a} variant={a === "deliver" && order.actions.includes("ready") ? "secondary" : spec.variant}
                className="w-full" disabled={!!pending}
                onClick={() => (spec.ask ? setAsking(a) : act(a))}>
                {pending === a ? "Un momento…" : spec.label}
              </Button>
            );
          })}
          {order.actions.includes("confirm") && (
            <button type="button" onClick={() => setAdjust(adjust ? null : {})} className="w-full py-2 font-bold text-chacra underline">
              {adjust ? "No ajustar cantidades" : "Ajustar cantidades antes de confirmar (por ejemplo, el peso real)"}
            </button>
          )}
        </section>
      )}

      <ReviewBox order={order} other={farmer ? firstName(order.buyer.name) : order.farm.name} onSaved={setOrder} />
      <DisputeBox order={order} onSaved={setOrder} />
    </div>
  );
}

function ReviewBox({ order, other, onSaved }: { order: Order; other: string; onSaved: (o: Order) => void }) {
  const [stars, setStars] = useState(0);
  const [comment, setComment] = useState("");
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  if (order.my_review) {
    return (
      <section aria-labelledby="calif" className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
        <h2 id="calif" className="text-xl font-bold">Calificaciones</h2>
        <p className="mt-1">Tú: <span className="text-maiz">{"★".repeat(order.my_review.stars)}</span> {order.my_review.comment}</p>
        {!order.my_review.published && <p className="text-sm text-apagado">Se publicará cuando {other} también califique, o en 7 días.</p>}
        {order.their_review && <p className="mt-1">{other}: <span className="text-maiz">{"★".repeat(order.their_review.stars)}</span> {order.their_review.comment}</p>}
      </section>
    );
  }
  if (!order.can_review) return null;

  async function send(e: React.FormEvent) {
    e.preventDefault();
    setPending(true);
    try {
      onSaved(await post<Order>(`/orders/${order.id}/review`, { stars, comment }));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "No hay conexión.");
      setPending(false);
    }
  }

  return (
    <form onSubmit={send} aria-labelledby="calif" className="rounded-3xl bg-brote/60 p-4">
      <h2 id="calif" className="text-xl font-bold">¿Cómo te fue con {other}?</h2>
      <p className="text-apagado">Tu calificación ayuda a otros a elegir. {other} no la verá hasta que también califique.</p>
      <fieldset className="mt-3">
        <legend className="sr-only">Estrellas</legend>
        <div className="flex gap-1">
          {[1, 2, 3, 4, 5].map((n) => (
            <label key={n} className="cursor-pointer">
              <input type="radio" name="stars" value={n} className="peer sr-only" checked={stars === n} onChange={() => setStars(n)} />
              <span className={`block text-5xl leading-none peer-focus-visible:outline-3 peer-focus-visible:outline-chacra ${n <= stars ? "text-maiz" : "text-linea"}`}>★</span>
              <span className="sr-only">{n} {n === 1 ? "estrella" : "estrellas"}</span>
            </label>
          ))}
        </div>
      </fieldset>
      <label className="mt-3 block">
        <span className="font-bold">Comentario (opcional)</span>
        <textarea value={comment} onChange={(e) => setComment(e.target.value)} maxLength={500} rows={3}
          className="mt-1 block w-full rounded-2xl border-2 border-linea bg-superficie p-3 text-lg outline-none focus:border-chacra" />
      </label>
      {error && <div className="mt-3"><Notice kind="error">{error}</Notice></div>}
      <Button type="submit" disabled={!stars || pending} className="mt-3 w-full">{pending ? "Enviando…" : "Enviar calificación"}</Button>
    </form>
  );
}

/** Reportar un problema con el pedido (producto en mal estado, no llegó, cobro distinto…). Lo revisa La Chacrita. */
function DisputeBox({ order, onSaved }: { order: Order; onSaved: (o: Order) => void }) {
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const openOne = order.disputes.some((d) => d.status === "open");

  async function send(e: React.FormEvent) {
    e.preventDefault();
    setPending(true);
    setError("");
    try {
      onSaved(await post<Order>(`/orders/${order.id}/dispute`, { reason }));
      setOpen(false);
      setReason("");
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "No hay conexión.");
    } finally {
      setPending(false);
    }
  }

  return (
    <section aria-labelledby="reclamo" className="space-y-2">
      {order.disputes.map((d) => (
        <div key={d.id} className="rounded-3xl bg-superficie p-4 ring-1 ring-linea">
          <p id="reclamo" className="flex items-center gap-2 font-bold">
            <Flag size={18} className="text-aji" aria-hidden="true" />
            {d.status === "open" ? "Reclamo enviado: lo estamos revisando" : "Reclamo resuelto"}
          </p>
          <p className="mt-1">“{d.reason}”</p>
          {d.resolution && <p className="mt-2 rounded-2xl bg-brote/60 p-3"><b>Respuesta de La Chacrita:</b> {d.resolution}</p>}
          <p className="mt-1 text-sm text-apagado">{formatDate(d.created_at)}, {formatTime(d.created_at)}</p>
        </div>
      ))}
      {!openOne && !open && (
        <button type="button" onClick={() => setOpen(true)}
          className="inline-flex min-h-12 items-center gap-2 font-bold text-aji underline">
          <Flag size={18} aria-hidden="true" /> Reportar un problema con este pedido
        </button>
      )}
      {open && (
        <form onSubmit={send} className="rounded-3xl bg-aji/10 p-4">
          <h2 id="reclamo" className="text-xl font-bold">¿Qué pasó?</h2>
          <p className="text-apagado">Cuéntanos con calma. La Chacrita revisa cada reclamo y te responde aquí mismo.</p>
          <textarea value={reason} onChange={(e) => setReason(e.target.value)} maxLength={500} rows={3} required minLength={5}
            placeholder="Por ejemplo: llegaron 2 kilos en vez de 3"
            className="mt-2 block w-full rounded-2xl border-2 border-linea bg-superficie p-3 text-lg outline-none focus:border-chacra" />
          {error && <div className="mt-3"><Notice kind="error">{error}</Notice></div>}
          <div className="mt-3 grid grid-cols-2 gap-2">
            <Button type="submit" variant="danger" disabled={pending || reason.trim().length < 5}>{pending ? "Enviando…" : "Enviar reclamo"}</Button>
            <Button type="button" variant="secondary" onClick={() => setOpen(false)}>Cancelar</Button>
          </div>
        </form>
      )}
    </section>
  );
}
