"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef, useState, useSyncExternalStore } from "react";
import { ChevronDown, LocateFixed, MapPin, X } from "lucide-react";
import { nearestLabel, PLACES, readPlace, savePlace, type Place } from "@/lib/places";

const noop = () => () => {};

/** "Cerca de Huaral ▾": elige ubicación con el GPS o de una lista. Ordena todo por cercanía. */
export function LocationButton() {
  const router = useRouter();
  const dialog = useRef<HTMLDialogElement>(null);
  const label = useSyncExternalStore(noop, () => readPlace().label, () => "Huaral");
  const [gpsError, setGpsError] = useState("");
  const [locating, setLocating] = useState(false);
  const [, force] = useState(0);

  useEffect(() => {
    const close = () => setGpsError("");
    const d = dialog.current;
    d?.addEventListener("close", close);
    return () => d?.removeEventListener("close", close);
  }, []);

  function choose(place: Place) {
    savePlace(place);
    dialog.current?.close();
    force((n) => n + 1);
    router.refresh();
  }

  function useGps() {
    if (!navigator.geolocation) return setGpsError("Tu celular no permite ubicar. Elige tu pueblo de la lista.");
    setLocating(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLocating(false);
        const { latitude: lat, longitude: lng } = pos.coords;
        choose({ label: `Mi ubicación (${nearestLabel(lat, lng)})`, lat, lng });
      },
      () => {
        setLocating(false);
        setGpsError("No pudimos ubicarte. Revisa el permiso de ubicación o elige tu pueblo de la lista.");
      },
      { enableHighAccuracy: false, timeout: 10000, maximumAge: 300000 },
    );
  }

  return (
    <>
      <button type="button" onClick={() => dialog.current?.showModal()}
        className="flex min-h-11 max-w-[60vw] items-center gap-1 rounded-full px-2 text-left font-bold hover:bg-brote sm:max-w-xs">
        <MapPin size={18} className="shrink-0 text-chacra" aria-hidden="true" />
        <span className="truncate"><span className="font-normal text-apagado">Cerca de </span>{label}</span>
        <ChevronDown size={18} className="shrink-0" aria-hidden="true" />
      </button>
      <dialog ref={dialog} aria-labelledby="loc-title"
        className="m-auto w-[min(28rem,calc(100vw-2rem))] rounded-3xl bg-superficie p-0 text-tierra backdrop:bg-tierra/50">
        <div className="flex items-center justify-between px-5 pt-5">
          <h2 id="loc-title" className="text-xl font-bold">¿Dónde estás?</h2>
          <button type="button" onClick={() => dialog.current?.close()} className="rounded-full p-2 hover:bg-fondo" aria-label="Cerrar">
            <X size={22} />
          </button>
        </div>
        <p className="px-5 text-apagado">Te mostramos primero las chacras más cercanas.</p>
        <div className="p-5">
          <button type="button" onClick={useGps} disabled={locating}
            className="flex min-h-14 w-full items-center justify-center gap-2 rounded-2xl bg-chacra text-lg font-bold text-white hover:bg-chacra-oscuro disabled:opacity-60">
            <LocateFixed size={22} aria-hidden="true" /> {locating ? "Buscando tu ubicación…" : "Usar mi ubicación"}
          </button>
          {gpsError && <p role="alert" className="mt-3 text-aji">{gpsError}</p>}
          <p className="mt-5 font-bold">O elige tu pueblo</p>
          <ul className="mt-2 grid grid-cols-2 gap-2">
            {PLACES.map((p) => (
              <li key={p.label}>
                <button type="button" onClick={() => choose(p)}
                  className="min-h-12 w-full rounded-2xl px-3 text-left font-bold ring-2 ring-linea hover:ring-chacra">
                  {p.label}
                </button>
              </li>
            ))}
          </ul>
        </div>
      </dialog>
    </>
  );
}
