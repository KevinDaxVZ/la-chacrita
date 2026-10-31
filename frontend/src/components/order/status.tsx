import { Check, CircleX } from "lucide-react";
import { CANCEL, formatTime, STATUS } from "@/lib/format";
import type { Order, OrderStatus } from "@/lib/types";

const STEPS: OrderStatus[] = ["pending", "confirmed", "ready", "delivered"];
const COLORS: Record<OrderStatus, string> = {
  pending: "bg-cartulina text-tierra",
  confirmed: "bg-brote text-chacra-oscuro",
  ready: "bg-chacra text-white",
  delivered: "bg-tierra text-white",
  cancelled: "bg-aji/10 text-aji",
};

export function StatusBadge({ status }: { status: OrderStatus }) {
  return <span className={`inline-flex rounded-full px-3 py-1 text-sm font-bold ${COLORS[status]}`}>{STATUS[status]}</span>;
}

/** Línea de tiempo del pedido: cada paso con su hora. Ícono + texto, nunca solo color. */
export function Timeline({ order }: { order: Order }) {
  if (order.status === "cancelled") {
    const last = order.events.at(-1);
    return (
      <div className="flex items-start gap-3 rounded-2xl bg-aji/10 p-4 text-aji">
        <CircleX size={26} className="shrink-0" aria-hidden="true" />
        <div>
          <p className="text-lg font-bold">Pedido cancelado</p>
          <p>{order.cancel_reason ? CANCEL[order.cancel_reason] : ""}{last ? `, ${formatTime(last.at)}` : ""}</p>
        </div>
      </div>
    );
  }
  const reached = STEPS.indexOf(order.status);
  const labels: Record<OrderStatus, string> = {
    pending: "Pedido enviado",
    confirmed: "Confirmado por el agricultor",
    ready: order.delivery_type === "delivery" ? "Listo para entregar" : "Listo para recoger",
    delivered: "Entregado",
    cancelled: "",
  };
  return (
    <ol className="space-y-0">
      {STEPS.map((s, i) => {
        const done = i <= reached;
        const at = order.events.findLast((e) => e.status === s)?.at;
        // "Listo" se puede saltar (confirmado → entregado)
        if (s === "ready" && done && !at) return null;
        return (
          <li key={s} className="flex gap-3">
            <div className="flex flex-col items-center">
              <span className={`flex size-8 items-center justify-center rounded-full ${done ? "bg-chacra text-white" : "bg-linea text-apagado"}`}>
                {done ? <Check size={18} aria-hidden="true" /> : <span className="text-sm font-bold">{i + 1}</span>}
              </span>
              {i < STEPS.length - 1 && <span className={`w-0.5 flex-1 ${i < reached ? "bg-chacra" : "bg-linea"}`} />}
            </div>
            <div className="pb-5">
              <p className={`text-lg leading-8 ${done ? "font-bold" : "text-apagado"}`}>
                {labels[s]}<span className="sr-only">{done ? " (hecho)" : " (pendiente)"}</span>
              </p>
              {at && <p className="text-sm text-apagado">{formatTime(at)}</p>}
            </div>
          </li>
        );
      })}
    </ol>
  );
}
