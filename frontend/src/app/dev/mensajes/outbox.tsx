"use client";

import { useEffect, useState } from "react";
import { api } from "@/lib/api";

type Sms = { to: string; text: string; code: string | null; sent_at: string };

export function Outbox() {
  const [messages, setMessages] = useState<Sms[] | null>(null);
  const [available, setAvailable] = useState(true);

  useEffect(() => {
    const load = () => api<Sms[]>("/dev/outbox").then(setMessages).catch(() => setAvailable(false));
    load();
    const id = setInterval(load, 3000);
    return () => clearInterval(id);
  }, []);

  if (!available) return <p className="text-apagado">La bandeja local está apagada: los SMS salen por el proveedor real.</p>;
  if (!messages) return <p className="text-apagado">Cargando…</p>;
  if (messages.length === 0) {
    return <p className="rounded-3xl border-2 border-dashed border-linea p-10 text-center text-apagado">Aún no hay mensajes. Pide un código en Ingresar y aparecerá aquí.</p>;
  }
  return (
    <ul className="space-y-3">
      {messages.map((m) => (
        <li key={m.sent_at + m.to} className="rounded-3xl bg-superficie p-5 ring-1 ring-linea">
          <div className="flex flex-wrap items-baseline justify-between gap-2">
            <p className="font-bold">Para {m.to}</p>
            <time className="text-sm text-apagado">{new Date(m.sent_at).toLocaleString("es-PE")}</time>
          </div>
          {m.code && <p className="mt-2 text-4xl font-bold tracking-[0.3em]">{m.code}</p>}
          <p className="mt-2 text-apagado">{m.text}</p>
        </li>
      ))}
    </ul>
  );
}
