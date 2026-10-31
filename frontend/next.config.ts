import type { NextConfig } from "next";

const API_URL = process.env.API_URL ?? "http://localhost:8080";

const nextConfig: NextConfig = {
  cacheComponents: true,
  partialPrefetching: true,
  output: "standalone",
  // El indicador de desarrollo tapa la barra inferior en el celular
  devIndicators: false,
  images: {
    // Fotos de chacras y productos servidas por la API (vía el rewrite de /api) + banners de /public
    localPatterns: [{ pathname: "/api/media/**", search: "" }, { pathname: "/banners/**", search: "" }],
    formats: ["image/avif", "image/webp"],
  },
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
  // El navegador habla solo con Next.js; /api/* se reenvía al backend Java (Spring Boot); mismo origen → cookies first-party
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${API_URL}/:path*` }];
  },
};

export default nextConfig;
