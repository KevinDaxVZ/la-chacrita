"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { House, ReceiptText, Search, Sprout, UserRound } from "lucide-react";
import { useSession } from "./auth/session-provider";

/** Navegación inferior en el celular: ícono + palabra, siempre a la mano del pulgar. */
export function BottomNav() {
  const path = usePathname();
  const { user } = useSession();
  const items = [
    { href: "/", label: "Inicio", icon: House, active: path === "/" },
    { href: "/buscar", label: "Buscar", icon: Search, active: path.startsWith("/buscar") },
    { href: "/pedidos", label: "Pedidos", icon: ReceiptText, active: path.startsWith("/pedidos") },
    user?.farm_slug
      ? { href: "/panel", label: "Mi chacra", icon: Sprout, active: path.startsWith("/panel") }
      : { href: "/vender", label: "Vender", icon: Sprout, active: path.startsWith("/vender") },
    { href: user ? "/cuenta" : "/ingresar", label: "Cuenta", icon: UserRound, active: path.startsWith("/cuenta") || path.startsWith("/ingresar") },
  ];
  return (
    <nav aria-label="Principal"
      className="fixed inset-x-0 bottom-0 z-40 border-t border-linea bg-superficie pb-[env(safe-area-inset-bottom)] md:static md:border-0 md:bg-transparent">
      <ul className="mx-auto grid max-w-6xl grid-cols-5 md:flex md:justify-center md:gap-2 md:px-4 md:py-3">
        {items.map(({ href, label, icon: Icon, active }) => (
          <li key={href}>
            <Link href={href} aria-current={active ? "page" : undefined}
              className={`flex min-h-16 flex-col items-center justify-center gap-0.5 text-sm font-bold md:min-h-11 md:flex-row md:gap-1.5 md:rounded-full md:px-4 md:text-base ${
                active ? "text-chacra md:bg-brote" : "text-apagado hover:text-tierra"}`}>
              <Icon size={24} strokeWidth={active ? 2.5 : 2} aria-hidden="true" />
              {label}
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}
