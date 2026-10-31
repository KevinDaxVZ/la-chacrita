"use client";

// Carritos en el navegador: uno por chacra (un pedido = un agricultor). La API valida todo al pedir.
import { useSyncExternalStore } from "react";
import type { Product, Unit } from "./types";

export type CartItem = {
  id: number;
  name: string;
  image: string | null;
  price: number;
  unit: Unit;
  min_qty: number;
  step: number;
  stock: number;
  qty: number;
};
export type Cart = { farm: { slug: string; name: string; cover_url: string | null }; items: CartItem[] };
type Carts = Record<string, Cart>;

const KEY = "chacrita.carritos";
const listeners = new Set<() => void>();
let cache: Carts | null = null;
const EMPTY: Carts = {};

function read(): Carts {
  if (cache) return cache;
  try {
    cache = JSON.parse(localStorage.getItem(KEY) ?? "{}") as Carts;
  } catch {
    cache = {};
  }
  return cache;
}

function write(next: Carts) {
  cache = next;
  try {
    localStorage.setItem(KEY, JSON.stringify(next));
  } catch {}
  listeners.forEach((l) => l());
}

function subscribe(cb: () => void) {
  listeners.add(cb);
  const onStorage = (e: StorageEvent) => {
    if (e.key === KEY) {
      cache = null;
      cb();
    }
  };
  window.addEventListener("storage", onStorage);
  return () => {
    listeners.delete(cb);
    window.removeEventListener("storage", onStorage);
  };
}

export function useCarts(): Carts {
  return useSyncExternalStore(subscribe, read, () => EMPTY);
}

export function useCart(farmSlug: string): Cart | undefined {
  return useCarts()[farmSlug];
}

export const cartCount = (carts: Carts) => Object.values(carts).reduce((n, c) => n + c.items.length, 0);
export const cartTotal = (cart: Cart) => cart.items.reduce((t, i) => t + i.price * i.qty, 0);

const round = (n: number) => Math.round(n * 100) / 100;

/** Cambia la cantidad respetando mínimo, salto y stock. qty <= 0 quita el producto. */
export function setQty(farm: Cart["farm"], product: Product | CartItem, qty: number) {
  const carts = { ...read() };
  const cart: Cart = carts[farm.slug] ? { ...carts[farm.slug], items: [...carts[farm.slug].items] } : { farm, items: [] };
  const idx = cart.items.findIndex((i) => i.id === product.id);
  if (qty < product.min_qty) {
    if (idx >= 0) cart.items.splice(idx, 1);
  } else {
    const item: CartItem = {
      id: product.id, name: product.name, image: product.image, price: product.price, unit: product.unit,
      min_qty: product.min_qty, step: product.step, stock: product.stock, qty: round(Math.min(qty, product.stock)),
    };
    if (idx >= 0) cart.items[idx] = item;
    else cart.items.push(item);
  }
  if (cart.items.length) carts[farm.slug] = cart;
  else delete carts[farm.slug];
  write(carts);
}

export function clearCart(farmSlug: string) {
  const carts = { ...read() };
  delete carts[farmSlug];
  write(carts);
}
