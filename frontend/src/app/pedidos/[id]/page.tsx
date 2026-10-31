"use client";

import { useParams, useSearchParams } from "next/navigation";
import { Suspense } from "react";
import { RequireRole } from "@/components/auth/require-role";
import { OrderView } from "@/components/order/order-view";

function View() {
  const { id } = useParams<{ id: string }>();
  const isNew = useSearchParams().get("nuevo") === "1";
  return <OrderView id={Number(id)} isNew={isNew} />;
}

export default function Page() {
  return (
    <div className="mx-auto max-w-2xl px-4 py-6">
      <Suspense>
        <RequireRole><View /></RequireRole>
      </Suspense>
    </div>
  );
}
