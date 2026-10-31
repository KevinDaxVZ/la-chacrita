import type { MetadataRoute } from "next";

// Instalable como app en el celular (PWA)
export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "La Chacrita",
    short_name: "La Chacrita",
    description: "Compra directo al agricultor, sin intermediarios.",
    start_url: "/",
    display: "standalone",
    background_color: "#f2f5ef",
    theme_color: "#1f6b3a",
    lang: "es-PE",
    icons: [{ src: "/icon.svg", sizes: "any", type: "image/svg+xml" }],
  };
}
