// Piezas básicas: botones y campos grandes (≥ 52 px) para dedos y vista cansada.
import Link from "next/link";
import type { ButtonHTMLAttributes, ComponentProps, InputHTMLAttributes, ReactNode } from "react";
import { formatPrice, UNIT } from "@/lib/format";
import type { Rating, Unit } from "@/lib/types";

const VARIANTS = {
  primary: "bg-chacra text-white hover:bg-chacra-oscuro",
  secondary: "bg-superficie text-tierra ring-2 ring-linea hover:ring-chacra",
  danger: "bg-superficie text-aji ring-2 ring-aji/30 hover:ring-aji",
  ghost: "text-chacra hover:bg-brote",
};
type Variant = keyof typeof VARIANTS;

export const buttonClass = (variant: Variant = "primary", extra = "") =>
  `inline-flex min-h-13 items-center justify-center gap-2 rounded-2xl px-5 text-lg font-bold transition-colors disabled:opacity-50 ${VARIANTS[variant]} ${extra}`;

export function Button({ variant = "primary", className = "", ...props }: { variant?: Variant } & ButtonHTMLAttributes<HTMLButtonElement>) {
  return <button {...props} className={buttonClass(variant, className)} />;
}

export function ButtonLink({ variant = "primary", className = "", ...props }: { variant?: Variant } & ComponentProps<typeof Link>) {
  return <Link {...props} className={buttonClass(variant, className)} />;
}

export function Field({ label, hint, ...props }: { label: string; hint?: string } & InputHTMLAttributes<HTMLInputElement>) {
  return (
    <label className="block">
      <span className="font-bold">{label}</span>
      <input
        {...props}
        className="mt-1.5 block min-h-13 w-full rounded-2xl border-2 border-linea bg-superficie px-4 text-lg outline-none focus:border-chacra"
      />
      {hint && <span className="mt-1 block text-sm text-apagado">{hint}</span>}
    </label>
  );
}

export function Notice({ kind, children }: { kind: "error" | "ok"; children: ReactNode }) {
  return (
    <p
      role={kind === "error" ? "alert" : "status"}
      className={`rounded-2xl px-4 py-3 ${kind === "error" ? "bg-aji/10 text-aji" : "bg-brote text-chacra-oscuro"}`}
    >
      {children}
    </p>
  );
}

/** Precio escrito con plumón en cartulina, como en el mercado. Lo único "ruidoso" de la interfaz. */
export function PriceTag({ price, unit, size = "md" }: { price: number; unit: Unit; size?: "sm" | "md" | "lg" }) {
  const text = { sm: "text-lg", md: "text-2xl", lg: "text-4xl" }[size];
  return (
    <span className="cartulina inline-flex flex-col items-start px-2.5 pb-1 pt-0.5 leading-none text-tierra">
      <span className={`font-marker ${text}`}>{formatPrice(price)}</span>
      <span className="text-xs font-bold">{UNIT[unit].per}</span>
    </span>
  );
}

export function Stars({ rating, size = "md" }: { rating: Rating; size?: "sm" | "md" }) {
  // Con menos de 3 reseñas un promedio engaña: se muestra "Nuevo"
  if (rating.count < 3 || rating.average === null) {
    return <span className="rounded-full bg-brote px-2.5 py-0.5 text-sm font-bold text-chacra-oscuro">Nuevo</span>;
  }
  return (
    <span className={`inline-flex items-center gap-1 font-bold ${size === "sm" ? "text-sm" : ""}`}>
      <svg viewBox="0 0 20 20" className="size-[1.1em] text-maiz" aria-hidden="true">
        <path fill="currentColor" d="M10 1.5l2.6 5.5 6 .7-4.4 4.1 1.2 6-5.4-3-5.4 3 1.2-6L1.4 7.7l6-.7z" />
      </svg>
      {rating.average.toFixed(1)}
      <span className="font-normal text-apagado">({rating.count})</span>
      <span className="sr-only">estrellas de 5, {rating.count} reseñas</span>
    </span>
  );
}

export function Initials({ name, className = "size-12 text-lg" }: { name: string; className?: string }) {
  const letters = name.split(" ").slice(0, 2).map((w) => w[0]).join("");
  return (
    <span aria-hidden="true" className={`inline-flex shrink-0 items-center justify-center rounded-full bg-brote font-bold text-chacra-oscuro ring-4 ring-superficie ${className}`}>
      {letters}
    </span>
  );
}

export function PageTitle({ children, sub }: { children: ReactNode; sub?: ReactNode }) {
  return (
    <div className="mb-6">
      <h1 className="text-3xl font-bold tracking-tight">{children}</h1>
      {sub && <p className="mt-1 text-lg text-apagado">{sub}</p>}
    </div>
  );
}

export function Empty({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="rounded-3xl border-2 border-dashed border-linea px-6 py-12 text-center">
      <p className="text-xl font-bold">{title}</p>
      {children && <div className="mt-3 text-apagado">{children}</div>}
    </div>
  );
}
