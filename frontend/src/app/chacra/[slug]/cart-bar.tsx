"use client";

import Link from "next/link";
import { ShoppingBasket } from "lucide-react";
import { cartTotal, useCart, type Cart } from "@/lib/cart";
import { formatPrice } from "@/lib/format";

/** Barra fija "Ver mi pedido": aparece cuando agregas algo de esta chacra. */
export function CartBar({ farm }: { farm: Cart["farm"] }) {
  const cart = useCart(farm.slug);
  if (!cart) return null;
  return (
    <div className="sticky bottom-20 z-30 mt-6 px-4 sm:px-0 md:bottom-4">
      <Link href={`/carrito/${farm.slug}`}
        className="mx-auto flex min-h-15 max-w-xl items-center justify-between gap-3 rounded-2xl bg-chacra px-5 text-lg font-bold text-white shadow-lg hover:bg-chacra-oscuro">
        <span className="flex items-center gap-2">
          <ShoppingBasket size={22} aria-hidden="true" /> Ver mi pedido ({cart.items.length})
        </span>
        <span>{formatPrice(cartTotal(cart))}</span>
      </Link>
    </div>
  );
}
