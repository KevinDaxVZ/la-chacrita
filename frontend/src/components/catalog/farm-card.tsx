import Link from "next/link";
import { BadgeCheck, MapPin } from "lucide-react";
import { formatKm } from "@/lib/format";
import type { FarmCard as Farm } from "@/lib/types";
import { Photo } from "../photo";
import { Initials, Stars } from "../ui";

export function FarmCard({ farm, priority = false }: { farm: Farm; priority?: boolean }) {
  return (
    <Link href={`/chacra/${farm.slug}`} className="group block overflow-hidden rounded-3xl bg-superficie ring-1 ring-linea">
      <Photo src={farm.cover_url} alt={`Chacra ${farm.name}`} sizes="(min-width: 1024px) 33vw, (min-width: 640px) 50vw, 100vw"
        className="aspect-[16/9]" priority={priority} />
      <div className="relative px-4 pb-4">
        <div className="-mt-7 flex items-end justify-between gap-3">
          <Initials name={farm.owner_name} className="size-14 text-xl" />
          <span className="mb-0.5 inline-flex items-center gap-1 rounded-full bg-superficie px-3 py-1 text-sm font-bold ring-1 ring-linea">
            <MapPin size={15} className="text-chacra" aria-hidden="true" />
            {formatKm(farm.distance_km)}
          </span>
        </div>
        <h3 className="mt-2 flex items-center gap-1.5 text-xl font-bold leading-tight group-hover:underline">
          {farm.name}
          {farm.verified && <BadgeCheck size={20} className="shrink-0 text-chacra" aria-label="Verificado" />}
        </h3>
        <p className="mt-0.5 flex flex-wrap items-center gap-x-3 gap-y-1 text-apagado">
          <span>{farm.owner_name}, {farm.district}</span>
          <Stars rating={farm.rating} size="sm" />
        </p>
        {farm.products.length > 0 && (
          <ul className="mt-3 flex flex-wrap gap-1.5" aria-label="Vende">
            {farm.products.slice(0, 4).map((p) => (
              <li key={p} className="rounded-full bg-fondo px-3 py-1 text-sm font-bold">{p}</li>
            ))}
          </ul>
        )}
      </div>
    </Link>
  );
}
