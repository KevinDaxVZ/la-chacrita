// Cliente para el navegador: llama a /api/* (next.config.ts lo reenvía al backend Spring Boot)

export type Role = "customer" | "admin";

export type User = {
  id: number;
  phone: string;
  full_name: string;
  email: string | null;
  role: Role;
  district: string | null;
  lat: number | null;
  lng: number | null;
  farm_slug: string | null;
};

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

function errorMessage(body: unknown, status: number): string {
  const detail = (body as { detail?: unknown })?.detail;
  if (typeof detail === "string") return detail;
  // Errores de validación (Bean Validation): [{ msg }]
  if (Array.isArray(detail) && detail[0]?.msg) {
    return String(detail[0].msg).replace(/^Value error, /, "");
  }
  if (status === 429) return "Demasiados intentos. Espera un minuto e inténtalo otra vez.";
  return "No pudimos completar la acción. Inténtalo otra vez.";
}

async function raw<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`/api${path}`, {
    ...init,
    credentials: "same-origin",
    // FormData (fotos): el navegador pone el Content-Type con el boundary
    headers: init?.body instanceof FormData ? init?.headers : { "Content-Type": "application/json", ...init?.headers },
  });
  const body = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) throw new ApiError(res.status, errorMessage(body, res.status));
  return body as T;
}

let refreshing: Promise<boolean> | null = null;

function refreshSession(): Promise<boolean> {
  refreshing ??= raw("/auth/refresh", { method: "POST" })
    .then(() => true)
    .catch(() => false)
    .finally(() => (refreshing = null));
  return refreshing;
}

/** Igual que raw(), pero si el access token venció intenta renovarlo una vez. */
export async function api<T>(path: string, init?: RequestInit): Promise<T> {
  try {
    return await raw<T>(path, init);
  } catch (e) {
    if (e instanceof ApiError && e.status === 401 && !path.startsWith("/auth/")) {
      if (await refreshSession()) return raw<T>(path, init);
    }
    throw e;
  }
}

export const post = <T>(path: string, data?: unknown) =>
  api<T>(path, { method: "POST", body: data === undefined ? undefined : JSON.stringify(data) });

export const patch = <T>(path: string, data: unknown) =>
  api<T>(path, { method: "PATCH", body: JSON.stringify(data) });

/** Sube una foto (campo "file"). */
export const upload = <T>(path: string, file: Blob) => {
  const form = new FormData();
  form.append("file", file, "foto.webp");
  return api<T>(path, { method: "POST", body: form });
};

/** Descarga un archivo (reportes Excel o CSV) con la sesión actual; renueva el token si venció. */
export async function download(path: string, filename: string): Promise<void> {
  const get = () => fetch(`/api${path}`, { credentials: "same-origin" });
  let res = await get();
  if (res.status === 401 && (await refreshSession())) res = await get();
  if (!res.ok) throw new ApiError(res.status, "No pudimos generar el reporte. Inténtalo otra vez.");
  const url = URL.createObjectURL(await res.blob());
  const a = Object.assign(document.createElement("a"), { href: url, download: filename });
  a.click();
  URL.revokeObjectURL(url);
}

export async function fetchMe(): Promise<User | null> {
  try {
    return await raw<User>("/auth/me");
  } catch {
    return (await refreshSession()) ? raw<User>("/auth/me").catch(() => null) : null;
  }
}
