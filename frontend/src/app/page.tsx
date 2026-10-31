import Image from "next/image";
import Link from "next/link";
import { Suspense } from "react";
import { FarmCard } from "@/components/catalog/farm-card";
import { CategoryRail } from "@/components/catalog/category-rail";
import { SearchBox } from "@/components/search-box";
import { buttonClass } from "@/components/ui";
import { currentPlace, getCategories, getFarms } from "@/lib/server";

async function NearbyFarms() {
  const place = await currentPlace();
  const farms = await getFarms(place.lat, place.lng);
  const near = farms.filter((f) => f.distance_km <= 30);
  const far = farms.filter((f) => f.distance_km > 30);
  return (
    <>
      <section aria-labelledby="cerca" className="mt-10">
        <h2 id="cerca" className="text-2xl font-bold">Chacras cerca de ti</h2>
        {near.length === 0 && <p className="mt-2 text-apagado">No hay chacras a menos de 30 km. Mira las de más lejos.</p>}
        <ul className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {near.map((f, i) => <li key={f.slug}><FarmCard farm={f} priority={i < 2} /></li>)}
        </ul>
      </section>
      {far.length > 0 && (
        <section aria-labelledby="lejos" className="mt-10">
          <h2 id="lejos" className="text-2xl font-bold">De más lejos</h2>
          <p className="mt-1 text-apagado">También les puedes comprar: coordinan el envío contigo.</p>
          <ul className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {far.map((f) => <li key={f.slug}><FarmCard farm={f} /></li>)}
          </ul>
        </section>
      )}
    </>
  );
}

function FarmsSkeleton() {
  return (
    <ul className="mt-14 grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-hidden="true">
      {[0, 1, 2].map((i) => <li key={i} className="h-80 animate-pulse rounded-3xl bg-linea/60" />)}
    </ul>
  );
}

export default async function Home() {
  const categories = await getCategories();
  return (
    <div className="mx-auto max-w-6xl px-4 pt-4">
      <section className="relative overflow-hidden rounded-3xl">
        <Image src="/banners/huerto.webp" alt="" fill priority sizes="(min-width: 1152px) 1152px, 100vw" className="object-cover" />
        <div className="relative bg-gradient-to-t from-tierra/85 via-tierra/45 to-tierra/10 px-5 pb-6 pt-24 sm:px-8 sm:pt-36">
          <h1 className="max-w-lg text-4xl font-bold leading-[1.05] tracking-tight text-white sm:text-5xl">
            Compra directo al que siembra
          </h1>
          <p className="mt-2 max-w-md text-lg text-white/90">Frutas y verduras de la chacra, a precio justo y sin intermediarios.</p>
          <div className="mt-5 max-w-xl">
            <SearchBox />
          </div>
        </div>
      </section>

      <div className="mt-6">
        <CategoryRail categories={categories} />
      </div>

      <Suspense fallback={<FarmsSkeleton />}>
        <NearbyFarms />
      </Suspense>

      <section className="mt-12 grid overflow-hidden rounded-3xl bg-chacra-oscuro text-white sm:grid-cols-[1fr_1.1fr]">
        <div className="relative min-h-44">
          <Image src="/banners/cosecha.webp" alt="Canasta con verduras recién cosechadas" fill sizes="(min-width: 640px) 50vw, 100vw" className="object-cover" />
        </div>
        <div className="p-6 sm:p-8">
          <h2 className="text-3xl font-bold leading-tight">¿Siembras? Vende tu cosecha aquí</h2>
          <p className="mt-2 text-lg text-white/85">
            Publica lo que tienes en menos de un minuto. Tú pones el precio y recibes los pedidos en tu celular.
          </p>
          <Link href="/vender" className={buttonClass("secondary", "mt-5 ring-0")}>Quiero vender</Link>
        </div>
      </section>
    </div>
  );
}
