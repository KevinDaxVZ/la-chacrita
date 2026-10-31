"use client";

import { useEffect, useMemo, useState } from "react";
import { Camera, Check, Search } from "lucide-react";
import { RequireRole } from "@/components/auth/require-role";
import { Photo } from "@/components/photo";
import { Button, ButtonLink, Field, Notice, PriceTag } from "@/components/ui";
import { api, ApiError, post, upload } from "@/lib/api";
import { UNIT } from "@/lib/format";
import { shrinkPhoto } from "@/lib/photo";
import type { BaseProduct, Category, MyProduct, Unit } from "@/lib/types";

const UNITS = Object.keys(UNIT) as Unit[];
const WITH_KG: Unit[] = ["saco", "jaba", "arroba"];
const norm = (s: string) => s.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();

/** Publicar en menos de 1 minuto: tocar el producto, poner precio y cuánto tienes. */
function Publish() {
  const [bases, setBases] = useState<BaseProduct[]>([]);
  const [cats, setCats] = useState<Category[]>([]);
  const [q, setQ] = useState("");
  const [cat, setCat] = useState<string | null>(null);
  const [base, setBase] = useState<BaseProduct | null>(null);
  const [price, setPrice] = useState("");
  const [unit, setUnit] = useState<Unit>("kg");
  const [unitKg, setUnitKg] = useState("");
  const [stock, setStock] = useState("");
  const [variety, setVariety] = useState("");
  const [photo, setPhoto] = useState<File | null>(null);
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const [done, setDone] = useState<MyProduct | null>(null);
  const welcome = typeof window !== "undefined" && new URLSearchParams(location.search).has("bienvenida");

  useEffect(() => {
    api<BaseProduct[]>("/base-products").then(setBases).catch(() => null);
    api<Category[]>("/categories").then(setCats).catch(() => null);
  }, []);

  const shown = useMemo(() => bases.filter((b) => (!cat || b.category === cat) && (!q || norm(b.name).includes(norm(q)))), [bases, cat, q]);

  function pick(b: BaseProduct) {
    setBase(b);
    setUnit(b.default_unit);
    setTimeout(() => document.getElementById("precio")?.focus(), 50);
  }

  function reset() {
    setBase(null); setPrice(""); setStock(""); setVariety(""); setUnitKg(""); setPhoto(null); setDone(null); setError("");
  }

  async function publish(e: React.FormEvent) {
    e.preventDefault();
    if (!base) return;
    setError("");
    setPending(true);
    try {
      let p = await post<MyProduct>("/farms/me/products", {
        base_product_id: base.id, variety: variety || null, price: price.replace(",", "."), unit,
        unit_kg: WITH_KG.includes(unit) && unitKg ? unitKg.replace(",", ".") : null, stock: stock.replace(",", "."),
      });
      if (photo) p = await upload<MyProduct>(`/farms/me/products/${p.id}/photo`, await shrinkPhoto(photo)).catch(() => p);
      setDone(p);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "No hay conexión. Inténtalo otra vez.");
    } finally {
      setPending(false);
    }
  }

  if (done) {
    return (
      <div className="space-y-4 text-center">
        <span className="mx-auto flex size-20 items-center justify-center rounded-full bg-chacra text-white"><Check size={44} /></span>
        <h1 className="text-3xl font-bold">¡Publicado!</h1>
        <p className="text-lg">{done.name} ya aparece para los compradores.</p>
        <div className="flex justify-center"><PriceTag price={done.price} unit={done.unit} size="lg" /></div>
        <div className="grid gap-2 pt-4">
          <Button onClick={reset}>Publicar otro producto</Button>
          <ButtonLink href="/panel" variant="secondary">Ir a mi chacra</ButtonLink>
        </div>
      </div>
    );
  }

  if (!base) {
    return (
      <div>
        {welcome && <div className="mb-4"><Notice kind="ok">¡Tu chacra está lista! Ahora publica lo que tienes para vender.</Notice></div>}
        <h1 className="text-3xl font-bold">¿Qué vas a vender?</h1>
        <p className="text-lg text-apagado">Toca el producto.</p>
        <label className="relative mt-4 block">
          <span className="sr-only">Buscar producto</span>
          <Search size={22} className="absolute left-4 top-1/2 -translate-y-1/2 text-apagado" aria-hidden="true" />
          <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="Busca: papa, mandarina…" type="search"
            className="min-h-14 w-full rounded-2xl border-2 border-linea bg-superficie pl-12 pr-4 text-lg outline-none focus:border-chacra" />
        </label>
        <div className="-mx-4 mt-3 flex gap-2 overflow-x-auto px-4 pb-1 [scrollbar-width:none]">
          {[{ slug: null, name: "Todos" }, ...cats].map((c) => (
            <button key={c.slug ?? "todos"} type="button" onClick={() => setCat(c.slug)} aria-pressed={cat === c.slug}
              className={`min-h-11 shrink-0 rounded-full px-4 font-bold ${cat === c.slug ? "bg-chacra text-white" : "bg-superficie ring-1 ring-linea"}`}>
              {c.name}
            </button>
          ))}
        </div>
        <ul className="mt-4 grid grid-cols-3 gap-3 sm:grid-cols-4">
          {shown.map((b) => (
            <li key={b.id}>
              <button type="button" onClick={() => pick(b)} className="block w-full text-center font-bold">
                <Photo src={b.photo_url} alt="" category={b.category} sizes="160px" className="aspect-square rounded-2xl ring-1 ring-linea" />
                <span className="mt-1 block leading-tight">{b.name}</span>
              </button>
            </li>
          ))}
        </ul>
        {bases.length > 0 && shown.length === 0 && <p className="mt-4 text-apagado">No está en la lista. Escríbenos y lo agregamos.</p>}
      </div>
    );
  }

  return (
    <form onSubmit={publish} className="space-y-5">
      <div className="flex items-center gap-4">
        <Photo src={base.photo_url} alt="" category={base.category} sizes="80px" className="size-20 shrink-0 rounded-2xl" />
        <div>
          <h1 className="text-3xl font-bold">{base.name}</h1>
          <button type="button" onClick={() => setBase(null)} className="font-bold text-chacra underline">Cambiar producto</button>
        </div>
      </div>

      <fieldset>
        <legend className="font-bold">¿Cómo lo vendes?</legend>
        <div className="mt-2 flex flex-wrap gap-2">
          {UNITS.map((u) => (
            <button key={u} type="button" onClick={() => setUnit(u)} aria-pressed={unit === u}
              className={`min-h-12 rounded-2xl px-4 text-lg font-bold ${unit === u ? "bg-chacra text-white" : "bg-superficie ring-2 ring-linea"}`}>
              Por {UNIT[u].one}
            </button>
          ))}
        </div>
      </fieldset>

      {WITH_KG.includes(unit) && (
        <Field label={`¿Cuántos kilos tiene cada ${UNIT[unit].one}? (opcional)`} inputMode="decimal" value={unitKg}
          onChange={(e) => setUnitKg(e.target.value)} placeholder="50" hint="Así el comprador puede comparar el precio por kilo." />
      )}

      <label className="block">
        <span className="font-bold">Precio por {UNIT[unit].one}</span>
        <span className="mt-1.5 flex min-h-16 items-center rounded-2xl border-2 border-linea bg-superficie px-4 focus-within:border-chacra">
          <span className="text-2xl font-bold text-apagado">S/</span>
          <input id="precio" inputMode="decimal" required value={price} onChange={(e) => setPrice(e.target.value)}
            placeholder="0.00" pattern="[0-9]+([.,][0-9]{1,2})?" className="w-full bg-transparent px-3 text-3xl font-bold outline-none focus-visible:outline-none" />
        </span>
      </label>

      <Field label={`¿Cuántos ${UNIT[unit].many} tienes para vender?`} inputMode="decimal" required value={stock}
        onChange={(e) => setStock(e.target.value)} placeholder="100" pattern="[0-9]+([.,][0-9]{1,2})?" />

      <Field label="Variedad (opcional)" value={variety} onChange={(e) => setVariety(e.target.value)} placeholder="Por ejemplo: huando, hass, amarilla" maxLength={60} />

      <label className="flex min-h-14 cursor-pointer items-center justify-center gap-2 rounded-2xl border-2 border-dashed border-chacra px-4 text-lg font-bold text-chacra">
        <Camera size={24} aria-hidden="true" />
        {photo ? `Foto lista: ${photo.name}` : "Tomar foto (opcional)"}
        <input type="file" accept="image/*" capture="environment" className="sr-only" onChange={(e) => setPhoto(e.target.files?.[0] ?? null)} />
      </label>
      {!photo && <p className="-mt-3 text-sm text-apagado">Si no subes foto, usamos una foto de referencia de {base.name.toLowerCase()}.</p>}

      {error && <Notice kind="error">{error}</Notice>}
      <Button type="submit" disabled={pending} className="min-h-16 w-full text-xl">{pending ? "Publicando…" : "Publicar"}</Button>
    </form>
  );
}

export default function Page() {
  return (
    <div className="mx-auto max-w-2xl px-4 py-6">
      <RequireRole><Publish /></RequireRole>
    </div>
  );
}
