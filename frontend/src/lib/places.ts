// Ubicación del comprador: cookie (la leen el servidor y el cliente) para ordenar chacras por cercanía.
// Zona piloto: valle de Huaral. Coordenadas aproximadas de cada plaza.

export type Place = { label: string; lat: number; lng: number };

export const PLACES: Place[] = [
  { label: "Huaral", lat: -11.4953, lng: -77.2073 },
  { label: "Huando", lat: -11.4705, lng: -77.1912 },
  { label: "Aucallama", lat: -11.5602, lng: -77.1745 },
  { label: "Chancay", lat: -11.5711, lng: -77.2695 },
  { label: "Sayán", lat: -11.134, lng: -77.1917 },
  { label: "Huacho", lat: -11.1067, lng: -77.605 },
  { label: "Lima", lat: -12.0464, lng: -77.0428 },
  { label: "Huancayo", lat: -12.0651, lng: -75.2049 },
  { label: "La Merced", lat: -11.0563, lng: -75.3297 },
];

export const DEFAULT_PLACE = PLACES[0];
export const LOCATION_COOKIE = "chacrita_ubicacion";

export function parsePlace(raw: string | undefined | null): Place {
  if (!raw) return DEFAULT_PLACE;
  try {
    const p = JSON.parse(decodeURIComponent(raw)) as Place;
    if (typeof p.lat === "number" && typeof p.lng === "number" && p.label) return p;
  } catch {}
  return DEFAULT_PLACE;
}

/** Solo en el navegador. */
export function savePlace(place: Place) {
  const value = encodeURIComponent(JSON.stringify({ ...place, lat: +place.lat.toFixed(4), lng: +place.lng.toFixed(4) }));
  document.cookie = `${LOCATION_COOKIE}=${value}; path=/; max-age=${60 * 60 * 24 * 365}; samesite=lax`;
}

export function readPlace(): Place {
  const match = document.cookie.match(new RegExp(`(?:^|; )${LOCATION_COOKIE}=([^;]*)`));
  return parsePlace(match?.[1]);
}

/** Lugar más cercano de la lista, para nombrar una ubicación GPS ("Cerca de Huaral"). */
export function nearestLabel(lat: number, lng: number): string {
  let best = PLACES[0];
  let bestD = Infinity;
  for (const p of PLACES) {
    const d = (p.lat - lat) ** 2 + (p.lng - lng) ** 2;
    if (d < bestD) [best, bestD] = [p, d];
  }
  return best.label;
}
