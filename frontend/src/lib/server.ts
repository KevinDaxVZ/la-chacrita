import "server-only";
import { cacheLife, cacheTag } from "next/cache";
import { cookies } from "next/headers";
import { LOCATION_COOKIE, parsePlace, type Place } from "./places";
import type { Category, FarmCard, FarmDetail, Product } from "./types";

const API_URL = process.env.API_URL ?? "http://localhost:8080";

/** Ubicación elegida por el comprador (o Huaral). Lee cookies: llamar dentro de <Suspense>. */
export async function currentPlace(): Promise<Place> {
  return parsePlace((await cookies()).get(LOCATION_COOKIE)?.value);
}

async function get<T>(path: string, params: Record<string, string | number | undefined> = {}): Promise<T | null> {
  const qs = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) if (v !== undefined && v !== "") qs.set(k, String(v));
  const res = await fetch(`${API_URL}${path}?${qs}`);
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`API ${res.status} ${path}`);
  return (await res.json()) as T;
}

export async function getCategories(): Promise<Category[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("categories");
  try {
    return (await get<Category[]>("/categories")) ?? [];
  } catch {
    // API caída (p. ej. durante el build): se muestra vacío hasta revalidar
    return [];
  }
}

export async function getFarms(lat: number, lng: number, category?: string): Promise<FarmCard[]> {
  "use cache";
  cacheLife("minutes");
  cacheTag("farms");
  return (await get<FarmCard[]>("/farms", { lat, lng, category })) ?? [];
}

export async function getFarm(slug: string, lat: number, lng: number): Promise<FarmDetail | null> {
  "use cache";
  cacheLife("seconds");
  cacheTag("farms", `farm:${slug}`);
  return get<FarmDetail>(`/farms/${encodeURIComponent(slug)}`, { lat, lng });
}

export async function search(q: string, category: string | undefined, lat: number, lng: number) {
  "use cache";
  cacheLife("seconds");
  return (await get<{ products: Product[]; farms: FarmCard[] }>("/search", { q, category, lat, lng })) ?? {
    products: [],
    farms: [],
  };
}
