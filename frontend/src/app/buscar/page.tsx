import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { CategoryRail } from "@/components/catalog/category-rail";
import { FarmCard } from "@/components/catalog/farm-card";
import { ProductRow } from "@/components/catalog/product-row";
import { SearchBox } from "@/components/search-box";
import { Empty } from "@/components/ui";
import { currentPlace, getCategories, search } from "@/lib/server";

export const metadata: Metadata = { title: "Buscar" };

type Params = { q?: string; cat?: string; ver?: string };

async function Results({ searchParams }: { searchParams: Promise<Params> }) {
  const { q = "", cat, ver } = await searchParams;
  const [place, categories] = await Promise.all([currentPlace(), getCategories()]);
  const { products, farms } = await search(q, cat, place.lat, place.lng);
  const category = categories.find((c) => c.slug === cat);
  const showFarms = ver === "chacras";
  const tab = (farmsTab: boolean) => {
    const qs = new URLSearchParams({ ...(q && { q }), ...(cat && { cat }), ...(farmsTab && { ver: "chacras" }) });
    return `/buscar?${qs}`;
  };
  const title = q ? `“${q}”` : category ? category.name : "Todo lo disponible";

  return (
    <>
      <div className="mt-4"><SearchBox defaultValue={q} category={cat} autoFocus={!q && !cat} /></div>
      <div className="mt-5"><CategoryRail categories={categories} active={cat} /></div>
      <h1 className="mt-6 text-2xl font-bold">{title}</h1>
      <p className="text-apagado">Ordenado de lo más cerca a lo más lejos de {place.label}.</p>

      <div role="tablist" className="mt-4 inline-flex rounded-2xl bg-superficie p-1 ring-1 ring-linea">
        {[false, true].map((farmsTab) => (
          <Link key={String(farmsTab)} href={tab(farmsTab)} role="tab" aria-selected={showFarms === farmsTab} replace scroll={false}
            className={`flex min-h-11 items-center rounded-xl px-5 font-bold ${showFarms === farmsTab ? "bg-chacra text-white" : "text-apagado"}`}>
            {farmsTab ? `Chacras (${farms.length})` : `Productos (${products.length})`}
          </Link>
        ))}
      </div>

      <div className="mt-5" role="tabpanel">
        {showFarms ? (
          farms.length ? (
            <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              {farms.map((f) => <li key={f.slug}><FarmCard farm={f} /></li>)}
            </ul>
          ) : <Empty title="No encontramos chacras">Prueba con otra palabra o quita la categoría.</Empty>
        ) : products.length ? (
          <ul className="grid gap-3 lg:grid-cols-2">
            {products.map((p) => (
              <li key={p.id}>
                <ProductRow product={p} showFarm
                  farm={{ slug: p.farm!.slug, name: p.farm!.name, cover_url: null }} />
              </li>
            ))}
          </ul>
        ) : (
          <Empty title={q ? `Nadie vende “${q}” por ahora` : "No hay productos en esta categoría"}>
            Prueba con otra palabra, por ejemplo “mandarina” o “papa”.
          </Empty>
        )}
      </div>
    </>
  );
}

export default function Page(props: PageProps<"/buscar">) {
  return (
    <div className="mx-auto max-w-6xl px-4">
      <Suspense fallback={<div className="mt-6 h-96 animate-pulse rounded-3xl bg-linea/60" />}>
        <Results searchParams={props.searchParams as Promise<Params>} />
      </Suspense>
    </div>
  );
}
