import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { BadgeCheck, Bike, MapPin, Store, Users } from "lucide-react";
import { ProductRow } from "@/components/catalog/product-row";
import { Photo } from "@/components/photo";
import { Empty, Initials, Stars } from "@/components/ui";
import { formatDate, formatKm, formatPrice } from "@/lib/format";
import { currentPlace, getFarm } from "@/lib/server";
import { CartBar } from "./cart-bar";

export async function generateMetadata({ params }: PageProps<"/chacra/[slug]">): Promise<Metadata> {
  const farm = await getFarm((await params).slug, 0, 0).catch(() => null);
  return farm ? { title: farm.name, description: farm.description } : { title: "Chacra" };
}

async function Farm({ params }: PageProps<"/chacra/[slug]">) {
  const place = await currentPlace();
  const farm = await getFarm((await params).slug, place.lat, place.lng);
  if (!farm) notFound();
  const ref = { slug: farm.slug, name: farm.name, cover_url: farm.cover_url };
  const delivery = [
    farm.offers_pickup && { icon: Store, title: "Recojo en la chacra", text: `En ${farm.district}. Te damos la ubicación al confirmar.` },
    farm.offers_delivery && { icon: Bike, title: "Entrega a domicilio",
      text: `Hasta ${farm.delivery_radius_km} km${farm.delivery_fee > 0 ? `, ${formatPrice(farm.delivery_fee)}` : ", gratis"}.` },
    farm.offers_meetup && { icon: Users, title: farm.meetup_place ?? "Punto de encuentro", text: farm.meetup_day ?? "" },
  ].filter(Boolean) as { icon: typeof Store; title: string; text: string }[];

  return (
    <>
      <Photo src={farm.cover_url} alt={`Chacra ${farm.name}`} sizes="(min-width: 1152px) 1152px, 100vw" priority
        className="aspect-[16/7] max-h-96 w-full rounded-b-3xl sm:mt-4 sm:rounded-3xl" />
      <div className="px-4 sm:px-0">
        {/* relative: si no, la foto de portada tapa el avatar */}
        <div className="relative -mt-9 flex items-end gap-3">
          <Initials name={farm.owner_name} className="size-20 text-3xl" />
        </div>
        <h1 className="mt-2 flex items-center gap-2 text-3xl font-bold leading-tight tracking-tight">
          {farm.name}
          {farm.verified && <BadgeCheck size={26} className="shrink-0 text-chacra" aria-label="Agricultor verificado" />}
        </h1>
        <p className="mt-1 flex flex-wrap items-center gap-x-4 gap-y-1 text-lg">
          <span className="text-apagado">{farm.owner_name}</span>
          <span className="inline-flex items-center gap-1"><MapPin size={18} className="text-chacra" aria-hidden="true" />
            {farm.district}, a {formatKm(farm.distance_km)}</span>
          <Stars rating={farm.rating} />
        </p>
        {farm.description && <p className="mt-3 max-w-2xl text-lg">{farm.description}</p>}

        <section aria-labelledby="entrega" className="mt-6">
          <h2 id="entrega" className="sr-only">Formas de entrega</h2>
          <ul className="grid gap-2 sm:grid-cols-3">
            {delivery.map(({ icon: Icon, title, text }) => (
              <li key={title} className="flex gap-3 rounded-2xl bg-superficie p-3 ring-1 ring-linea">
                <Icon size={24} className="mt-0.5 shrink-0 text-chacra" aria-hidden="true" />
                <div><p className="font-bold leading-tight">{title}</p><p className="text-sm text-apagado">{text}</p></div>
              </li>
            ))}
          </ul>
          {farm.min_order ? <p className="mt-2 text-apagado">Pedido mínimo: {formatPrice(farm.min_order)}</p> : null}
        </section>

        <section aria-labelledby="productos" className="mt-8">
          <h2 id="productos" className="text-2xl font-bold">Lo que tiene ahora</h2>
          {farm.product_list.length ? (
            <ul className="mt-4 grid gap-3 lg:grid-cols-2">
              {farm.product_list.map((p) => <li key={p.id}><ProductRow product={p} farm={ref} /></li>)}
            </ul>
          ) : <div className="mt-4"><Empty title="Por ahora no tiene productos a la venta" /></div>}
        </section>

        <section aria-labelledby="resenas" className="mt-10">
          <h2 id="resenas" className="text-2xl font-bold">Lo que dicen sus clientes</h2>
          {farm.reviews.length ? (
            <ul className="mt-4 grid gap-3 sm:grid-cols-2">
              {farm.reviews.map((r) => (
                <li key={r.id} className="rounded-2xl bg-superficie p-4 ring-1 ring-linea">
                  <p className="flex items-center justify-between gap-2">
                    <span className="font-bold">{r.author}</span>
                    <span className="text-maiz" aria-label={`${r.stars} de 5 estrellas`}>
                      {"★".repeat(r.stars)}<span className="text-linea">{"★".repeat(5 - r.stars)}</span>
                    </span>
                  </p>
                  {r.comment && <p className="mt-1">{r.comment}</p>}
                  <p className="mt-1 text-sm text-apagado">{formatDate(r.created_at)}</p>
                </li>
              ))}
            </ul>
          ) : <p className="mt-2 text-apagado">Todavía no tiene reseñas. Las reseñas solo las dejan quienes recibieron un pedido.</p>}
        </section>
      </div>
      <CartBar farm={ref} />
    </>
  );
}

export default function Page(props: PageProps<"/chacra/[slug]">) {
  return (
    <div className="mx-auto max-w-6xl sm:px-4">
      <Suspense fallback={<div className="aspect-[16/7] animate-pulse rounded-b-3xl bg-linea/60 sm:mt-4 sm:rounded-3xl" />}>
        <Farm {...props} />
      </Suspense>
    </div>
  );
}
