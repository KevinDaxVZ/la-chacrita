"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { RequireRole } from "@/components/auth/require-role";
import { useSession } from "@/components/auth/session-provider";
import { Button, ButtonLink, Field, Notice, PageTitle } from "@/components/ui";
import { ApiError, patch, type User } from "@/lib/api";

function Account() {
  const router = useRouter();
  const { user, setUser, logout } = useSession();
  const [name, setName] = useState(user!.full_name);
  const [msg, setMsg] = useState<{ kind: "ok" | "error"; text: string } | null>(null);

  async function save(e: React.FormEvent) {
    e.preventDefault();
    try {
      setUser(await patch<User>("/users/me", { full_name: name }));
      setMsg({ kind: "ok", text: "Guardado." });
    } catch (err) {
      setMsg({ kind: "error", text: err instanceof ApiError ? err.message : "No hay conexión." });
    }
  }

  return (
    <div className="space-y-6">
      <p className="text-lg">Tu celular: <b>{user!.phone.replace("+51", "")}</b></p>
      <form onSubmit={save} className="space-y-3">
        <Field label="Tu nombre" value={name} onChange={(e) => setName(e.target.value)} required minLength={2} />
        {msg && <Notice kind={msg.kind}>{msg.text}</Notice>}
        <Button type="submit" variant="secondary">Guardar nombre</Button>
      </form>
      <div className="grid gap-2">
        <ButtonLink href="/pedidos" variant="secondary">Mis pedidos</ButtonLink>
        {user!.farm_slug ? <ButtonLink href="/panel" variant="secondary">Mi chacra</ButtonLink>
          : <ButtonLink href="/vender" variant="secondary">Quiero vender lo que siembro</ButtonLink>}
        {user!.role === "admin" && <ButtonLink href="/admin" variant="secondary">Administración</ButtonLink>}
        <Button variant="danger" onClick={async () => { await logout(); router.replace("/"); }}>Cerrar sesión</Button>
      </div>
    </div>
  );
}

export default function Page() {
  return (
    <div className="mx-auto max-w-md px-4 py-6">
      <PageTitle>Tu cuenta</PageTitle>
      <RequireRole><Account /></RequireRole>
    </div>
  );
}
