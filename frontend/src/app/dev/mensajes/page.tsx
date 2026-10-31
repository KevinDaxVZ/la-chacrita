import { Outbox } from "./outbox";

export const metadata = { title: "Mensajes de prueba", robots: { index: false } };

export default function Page() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-8">
      <h1 className="text-3xl font-bold tracking-tight">Mensajes de prueba</h1>
      <p className="mt-2 text-apagado">
        Solo en desarrollo: como aún no hay proveedor de SMS, los códigos de ingreso no salen al celular y se muestran aquí.
      </p>
      <div className="mt-8"><Outbox /></div>
    </div>
  );
}
