import type { CancelReason, DeliveryType, OrderStatus, Unit } from "./types";

const soles = new Intl.NumberFormat("es-PE", { style: "currency", currency: "PEN" });

export const formatPrice = (value: string | number) => soles.format(Number(value));

const qtyFmt = new Intl.NumberFormat("es-PE", { maximumFractionDigits: 2 });
export const formatQty = (value: number) => qtyFmt.format(value);

// Cómo se dice el precio: "S/ 2.20 el kilo", "S/ 25 el ciento"
export const UNIT: Record<Unit, { one: string; many: string; per: string }> = {
  kg: { one: "kilo", many: "kilos", per: "el kilo" },
  unidad: { one: "unidad", many: "unidades", per: "la unidad" },
  docena: { one: "docena", many: "docenas", per: "la docena" },
  ciento: { one: "ciento", many: "cientos", per: "el ciento" },
  atado: { one: "atado", many: "atados", per: "el atado" },
  jaba: { one: "jaba", many: "jabas", per: "la jaba" },
  saco: { one: "saco", many: "sacos", per: "el saco" },
  arroba: { one: "arroba", many: "arrobas", per: "la arroba" },
};

export const qtyLabel = (q: number, unit: Unit) => `${formatQty(q)} ${q === 1 ? UNIT[unit].one : UNIT[unit].many}`;

export const unitDetail = (unit: Unit, unitKg: number | null) =>
  unitKg && unit !== "kg" ? `${UNIT[unit].one} de ${formatQty(unitKg)} kg` : null;

// Sin metros: no revelar dónde está exactamente la chacra (la API ya redondea)
export const formatKm = (km: number) => (km < 1 ? "menos de 1 km" : `${qtyFmt.format(km)} km`);

export const STATUS: Record<OrderStatus, string> = {
  pending: "Esperando confirmación",
  confirmed: "Confirmado",
  ready: "Listo",
  delivered: "Entregado",
  cancelled: "Cancelado",
};

export const CANCEL: Record<CancelReason, string> = {
  rejected: "El agricultor no pudo atenderlo",
  buyer: "Lo cancelaste",
  farmer: "El agricultor lo canceló",
  expired: "Nadie respondió a tiempo",
  no_show: "No se recogió",
};

export const DELIVERY: Record<DeliveryType, string> = {
  pickup: "Recojo en la chacra",
  delivery: "Entrega a domicilio",
  meetup: "Punto de encuentro",
};

const dateFmt = new Intl.DateTimeFormat("es-PE", { weekday: "short", day: "numeric", month: "short" });
const timeFmt = new Intl.DateTimeFormat("es-PE", { hour: "numeric", minute: "2-digit" });
export const formatDate = (iso: string) => dateFmt.format(new Date(iso.length === 10 ? `${iso}T12:00:00` : iso));
export const formatTime = (iso: string) => timeFmt.format(new Date(iso));

export function whatsappLink(phone: string, text: string) {
  return `https://wa.me/${phone.replace(/\D/g, "")}?text=${encodeURIComponent(text)}`;
}

export const firstName = (name: string) => name.split(" ")[0];
