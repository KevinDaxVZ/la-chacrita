"use client";

import { useRef, useState } from "react";
import { api, ApiError, post, type User } from "@/lib/api";
import { Button, Field, Notice } from "../ui";
import { useSession } from "./session-provider";

type Step = "phone" | "code" | "name";

/** Ingreso con celular + código de 6 dígitos. Si el celular es nuevo, pide el nombre y crea la cuenta. */
export function PhoneLogin({ onDone }: { onDone?: (user: User) => void }) {
  const { setUser } = useSession();
  const [step, setStep] = useState<Step>("phone");
  const [phone, setPhone] = useState("");
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const [devCode, setDevCode] = useState<string | null>(null);
  const codeInput = useRef<HTMLInputElement>(null);

  async function run(fn: () => Promise<void>) {
    setError("");
    setPending(true);
    try {
      await fn();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "No hay conexión. Revisa tu internet e inténtalo otra vez.");
    } finally {
      setPending(false);
    }
  }

  const requestCode = () => run(async () => {
    await post("/auth/otp/request", { phone });
    setStep("code");
    setCode("");
    setTimeout(() => codeInput.current?.focus(), 50);
    // Solo en desarrollo: la API muestra el SMS que "envió"
    const sent = await api<{ to: string; code: string | null }[]>("/dev/outbox").catch(() => null);
    setDevCode(sent?.[0]?.code ?? null);
  });

  const verify = (fullName?: string) => run(async () => {
    const r = await post<{ user: User | null; needs_name: boolean }>("/auth/otp/verify", { phone, code, full_name: fullName });
    if (r.needs_name) return setStep("name");
    setUser(r.user);
    onDone?.(r.user!);
  });

  return (
    <div className="space-y-4">
      {step === "phone" && (
        <form onSubmit={(e) => { e.preventDefault(); requestCode(); }} className="space-y-4">
          <Field label="Tu número de celular" type="tel" inputMode="numeric" autoComplete="tel-national" required
            placeholder="987 654 321" value={phone} onChange={(e) => setPhone(e.target.value)}
            hint="Te mandamos un código por mensaje de texto. No necesitas contraseña." />
          {error && <Notice kind="error">{error}</Notice>}
          <Button type="submit" disabled={pending} className="w-full">{pending ? "Enviando…" : "Recibir código"}</Button>
        </form>
      )}

      {step === "code" && (
        <form onSubmit={(e) => { e.preventDefault(); verify(); }} className="space-y-4">
          <p className="text-lg">Escribe el código que llegó al <b>{phone}</b>.</p>
          <label className="block">
            <span className="sr-only">Código de 6 dígitos</span>
            <input ref={codeInput} value={code} onChange={(e) => setCode(e.target.value.replace(/\D/g, "").slice(0, 6))}
              inputMode="numeric" autoComplete="one-time-code" pattern="\d{6}" required placeholder="······"
              className="block min-h-16 w-full rounded-2xl border-2 border-linea bg-superficie text-center text-4xl font-bold tracking-[0.5em] outline-none focus:border-chacra" />
          </label>
          {devCode && (
            <button type="button" onClick={() => setCode(devCode)}
              className="w-full rounded-2xl border-2 border-dashed border-maiz px-4 py-2 text-left text-sm">
              Modo prueba: el código es <b>{devCode}</b>. Toca para escribirlo.
            </button>
          )}
          {error && <Notice kind="error">{error}</Notice>}
          <Button type="submit" disabled={pending || code.length < 6} className="w-full">{pending ? "Revisando…" : "Entrar"}</Button>
          <div className="flex justify-between">
            <button type="button" className="font-bold text-chacra underline" onClick={() => setStep("phone")}>Cambiar número</button>
            <button type="button" className="font-bold text-chacra underline" disabled={pending} onClick={requestCode}>Enviar otro código</button>
          </div>
        </form>
      )}

      {step === "name" && (
        <form onSubmit={(e) => { e.preventDefault(); verify(name); }} className="space-y-4">
          <p className="text-lg">Es tu primera vez. ¿Cómo te llamas?</p>
          <Field label="Nombre y apellido" autoComplete="name" required minLength={2} value={name}
            onChange={(e) => setName(e.target.value)} hint="Así te verá el agricultor o el comprador." />
          {error && <Notice kind="error">{error}</Notice>}
          <Button type="submit" disabled={pending} className="w-full">{pending ? "Creando tu cuenta…" : "Crear mi cuenta"}</Button>
        </form>
      )}
    </div>
  );
}
