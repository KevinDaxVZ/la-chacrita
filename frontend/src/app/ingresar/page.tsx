"use client";

import { useRouter } from "next/navigation";
import { PhoneLogin } from "@/components/auth/phone-login";
import { PageTitle } from "@/components/ui";

export default function Page() {
  const router = useRouter();
  return (
    <div className="mx-auto max-w-md px-4 py-8">
      <PageTitle sub="Con tu celular, sin contraseña.">Ingresa a La Chacrita</PageTitle>
      <PhoneLogin onDone={() => {
        const next = new URLSearchParams(location.search).get("next");
        router.replace(next?.startsWith("/") ? next : "/");
      }} />
    </div>
  );
}
