"use client";

import Link from "next/link";
import { ShoppingBasket, UserRound } from "lucide-react";
import { cartCount, useCarts } from "@/lib/cart";
import { useSession } from "./auth/session-provider";
import { LocationButton } from "./location-button";
import { Logo } from "./logo";

export function Header() {
  const count = cartCount(useCarts());
  const { user } = useSession();
  return (
    <header className="sticky top-0 z-40 border-b border-linea bg-superficie/95 backdrop-blur">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-3 gap-y-1 px-4 py-2">
        <Logo />
        <div className="order-last w-full sm:order-none sm:w-auto">
          <LocationButton />
        </div>
        <nav className="ml-auto flex items-center gap-1" aria-label="Tu cuenta">
          <Link href={user ? "/cuenta" : "/ingresar"} className="hidden min-h-11 items-center gap-1.5 rounded-full px-3 font-bold hover:bg-brote sm:flex">
            <UserRound size={20} aria-hidden="true" /> {user ? user.full_name.split(" ")[0] : "Ingresar"}
          </Link>
          <Link href="/carrito" className="relative flex min-h-11 items-center gap-1.5 rounded-full bg-chacra px-4 font-bold text-white hover:bg-chacra-oscuro"
            aria-label={`Carrito, ${count} productos`}>
            <ShoppingBasket size={20} aria-hidden="true" />
            <span aria-hidden="true">{count}</span>
          </Link>
        </nav>
      </div>
    </header>
  );
}
