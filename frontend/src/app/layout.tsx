import type { Metadata, Viewport } from "next";
import { Atkinson_Hyperlegible, Permanent_Marker } from "next/font/google";
import Link from "next/link";
import { Suspense } from "react";
import { SessionProvider } from "@/components/auth/session-provider";
import { BottomNav } from "@/components/bottom-nav";
import { Header } from "@/components/header";
import "./globals.css";

// Atkinson Hyperlegible: diseñada para leerse fácil (público con poca experiencia digital).
// Permanent Marker: solo para precios, como escritos con plumón en cartulina.
const atkinson = Atkinson_Hyperlegible({ variable: "--font-atkinson", subsets: ["latin"], weight: ["400", "700"] });
const marker = Permanent_Marker({ variable: "--font-marker", subsets: ["latin"], weight: "400" });

export const metadata: Metadata = {
  title: { default: "La Chacrita: compra directo al agricultor", template: "%s | La Chacrita" },
  description: "Frutas, verduras y más, directo de la chacra a tu mesa. Sin intermediarios, a precio justo.",
};

export const viewport: Viewport = { themeColor: "#1f6b3a" };

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="es-PE" className={`${atkinson.variable} ${marker.variable} h-full antialiased`}>
      <body className="flex min-h-full flex-col font-sans">
        <SessionProvider>
          <Header />
          <div className="hidden md:block">
            <Suspense fallback={<div className="h-17" />}><BottomNav /></Suspense>
          </div>
          <main className="flex-1 pb-24 md:pb-10">{children}</main>
          <footer className="hidden border-t border-linea py-6 text-sm text-apagado md:block">
            <div className="mx-auto flex max-w-6xl flex-wrap gap-x-6 gap-y-2 px-4">
              <span>La Chacrita: de la chacra a tu mesa, sin intermediarios.</span>
              <Link href="/libro-de-reclamaciones" className="underline">Libro de reclamaciones</Link>
              <Link href="/legal/terminos" className="underline">Términos</Link>
              <Link href="/legal/privacidad" className="underline">Privacidad</Link>
            </div>
          </footer>
          <div className="md:hidden">
            <Suspense fallback={null}><BottomNav /></Suspense>
          </div>
        </SessionProvider>
      </body>
    </html>
  );
}
