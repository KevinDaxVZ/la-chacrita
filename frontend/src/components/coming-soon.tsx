import { ButtonLink } from "./ui";

export function ComingSoon({ title, text }: { title: string; text: string }) {
  return (
    <div className="mx-auto max-w-2xl px-4 py-20 text-center">
      <h1 className="text-3xl font-bold tracking-tight">{title}</h1>
      <p className="mt-3 text-lg text-apagado">{text}</p>
      <ButtonLink href="/" className="mt-8">Volver al inicio</ButtonLink>
    </div>
  );
}
