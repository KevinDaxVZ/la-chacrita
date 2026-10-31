"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { Camera, LocateFixed } from "lucide-react";
import { PhoneLogin } from "@/components/auth/phone-login";
import { useSession } from "@/components/auth/session-provider";
import { Button, Field, Notice, PageTitle } from "@/components/ui";
import { ApiError, fetchMe, post, upload } from "@/lib/api";
import { shrinkPhoto } from "@/lib/photo";
import { nearestLabel, PLACES } from "@/lib/places";
import type { MyFarm } from "@/lib/types";

type Spot = { lat: number; lng: number; district: string } | null;

/** Alta de chacra en 3 pasos: nombre, ubicación, entrega y foto. */
export default function Page() {
  const router = useRouter();
  const { user, loading, setUser } = useSession();
  const [step, setStep] = useState(1);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [spot, setSpot] = useState<Spot>(null);
  const [gps, setGps] = useState<"idle" | "busy" | "error">("idle");
  const [pickup, setPickup] = useState(true);
  const [delivery, setDelivery] = useState(false);
  const [fee, setFee] = useState("");
  const [meetup, setMeetup] = useState(false);
  const [meetupPlace, setMeetupPlace] = useState("");
  const [meetupDay, setMeetupDay] = useState("");
  const [photo, setPhoto] = useState<File | null>(null);
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const created = useRef(false);

  useEffect(() => {
    // Si ya tenía chacra, al panel (pero no justo después de crearla: ahí va a publicar)
    if (user?.farm_slug && !created.current) router.replace("/panel");
  }, [user, router]);

  if (loading) return null;
  if (!user) {
    return (
      <div className="mx-auto max-w-md px-4 py-8">
        <PageTitle sub="Publica tu cosecha y recibe pedidos directo, sin intermediarios. Tú pones el precio.">
          Vende en La Chacrita
        </PageTitle>
        <PhoneLogin />
      </div>
    );
  }

  function locate() {
    setGps("busy");
    navigator.geolocation?.getCurrentPosition(
      ({ coords }) => {
        setSpot({ lat: coords.latitude, lng: coords.longitude, district: nearestLabel(coords.latitude, coords.longitude) });
        setGps("idle");
      },
      () => setGps("error"),
      { enableHighAccuracy: true, timeout: 15000 },
    );
  }

  async function create() {
    if (!spot) return;
    setError("");
    setPending(true);
    try {
      await post<MyFarm>("/farms/me", {
        name, description, district: spot.district, lat: spot.lat, lng: spot.lng,
        offers_pickup: pickup, offers_delivery: delivery, delivery_fee: fee || "0",
        offers_meetup: meetup, meetup_place: meetup ? meetupPlace : null, meetup_day: meetup ? meetupDay : null,
      });
      created.current = true;
      if (photo) await upload("/farms/me/photo?kind=cover", await shrinkPhoto(photo)).catch(() => null);
      setUser(await fetchMe());
      router.replace("/panel/publicar?bienvenida=1");
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "No hay conexión. Inténtalo otra vez.");
      setPending(false);
    }
  }

  return (
    <div className="mx-auto max-w-md px-4 py-6">
      <p className="font-bold text-chacra">Paso {step} de 3</p>
      {step === 1 && (
        <form onSubmit={(e) => { e.preventDefault(); setStep(2); }} className="space-y-4">
          <PageTitle>¿Cómo se llama tu chacra?</PageTitle>
          <Field label="Nombre de la chacra" required minLength={2} value={name} onChange={(e) => setName(e.target.value)}
            placeholder="Por ejemplo: Fundo Santa Rosa" />
          <Field label="Cuéntales algo (opcional)" value={description} onChange={(e) => setDescription(e.target.value)}
            placeholder="Qué siembras, desde cuándo, cómo cosechas" maxLength={1000} />
          <Button type="submit" className="w-full">Siguiente</Button>
        </form>
      )}

      {step === 2 && (
        <div className="space-y-4">
          <PageTitle sub="Así los compradores cercanos te encuentran primero. Solo mostramos tu distrito, no tu ubicación exacta.">
            ¿Dónde está tu chacra?
          </PageTitle>
          <Button type="button" onClick={locate} disabled={gps === "busy"} className="min-h-16 w-full">
            <LocateFixed size={24} aria-hidden="true" /> {gps === "busy" ? "Buscando…" : "Estoy en mi chacra"}
          </Button>
          {gps === "error" && <Notice kind="error">No pudimos ubicarte. Da permiso de ubicación o elige tu distrito abajo.</Notice>}
          {spot && <Notice kind="ok">Ubicación guardada: cerca de {spot.district}.</Notice>}
          <p className="font-bold">O elige tu distrito</p>
          <div className="grid grid-cols-2 gap-2">
            {PLACES.filter((p) => p.label !== "Lima").map((p) => (
              <button key={p.label} type="button" onClick={() => setSpot({ lat: p.lat, lng: p.lng, district: p.label })}
                className={`min-h-12 rounded-2xl px-3 text-left font-bold ring-2 ${spot?.district === p.label ? "bg-brote ring-chacra" : "ring-linea"}`}>
                {p.label}
              </button>
            ))}
          </div>
          <div className="grid grid-cols-2 gap-2 pt-2">
            <Button type="button" variant="secondary" onClick={() => setStep(1)}>Atrás</Button>
            <Button type="button" disabled={!spot} onClick={() => setStep(3)}>Siguiente</Button>
          </div>
        </div>
      )}

      {step === 3 && (
        <form onSubmit={(e) => { e.preventDefault(); create(); }} className="space-y-4">
          <PageTitle sub="Puedes marcar varias.">¿Cómo entregas?</PageTitle>
          {[
            { on: pickup, set: setPickup, title: "Vienen a recoger a mi chacra" },
            { on: delivery, set: setDelivery, title: "Llevo el pedido a su casa" },
            { on: meetup, set: setMeetup, title: "Entrego en la feria o un punto fijo" },
          ].map(({ on, set, title }) => (
            <label key={title} className={`flex min-h-14 items-center gap-3 rounded-2xl bg-superficie px-4 text-lg font-bold ring-2 ${on ? "ring-chacra" : "ring-linea"}`}>
              <input type="checkbox" checked={on} onChange={(e) => set(e.target.checked)} className="size-6 accent-[var(--chacra)]" />
              {title}
            </label>
          ))}
          {delivery && <Field label="¿Cuánto cobras por llevarlo? (S/)" inputMode="decimal" value={fee}
            onChange={(e) => setFee(e.target.value.replace(",", "."))} placeholder="0 = gratis" />}
          {meetup && (
            <>
              <Field label="¿Dónde?" required value={meetupPlace} onChange={(e) => setMeetupPlace(e.target.value)} placeholder="Feria de Huaral, puesto 12" />
              <Field label="¿Qué días y a qué hora?" value={meetupDay} onChange={(e) => setMeetupDay(e.target.value)} placeholder="Sábados de 7 a 12" />
            </>
          )}
          <label className="flex min-h-14 cursor-pointer items-center justify-center gap-2 rounded-2xl border-2 border-dashed border-chacra px-4 text-lg font-bold text-chacra">
            <Camera size={24} aria-hidden="true" />
            {photo ? `Foto lista: ${photo.name}` : "Foto de tu chacra (opcional)"}
            <input type="file" accept="image/*" capture="environment" className="sr-only" onChange={(e) => setPhoto(e.target.files?.[0] ?? null)} />
          </label>
          {error && <Notice kind="error">{error}</Notice>}
          <div className="grid grid-cols-2 gap-2">
            <Button type="button" variant="secondary" onClick={() => setStep(2)}>Atrás</Button>
            <Button type="submit" disabled={pending || !(pickup || delivery || meetup)}>{pending ? "Creando…" : "Crear mi chacra"}</Button>
          </div>
        </form>
      )}
    </div>
  );
}
