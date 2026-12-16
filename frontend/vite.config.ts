import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig(() => {
  // Server-only override for isolated verification. Never exposed through VITE_*.
  const target = process.env.TUNIT_API_PROXY_TARGET || "http://127.0.0.1:8080";
  const url = new URL(target);
  if (url.protocol !== "http:" || !["127.0.0.1", "localhost"].includes(url.hostname) || url.username || url.password || url.pathname !== "/" || url.search || url.hash)
    throw new Error("TUNIT_API_PROXY_TARGET must be a loopback HTTP origin.");
  return {
    plugins: [react()],
    server: { host: "127.0.0.1", proxy: { "/api": { target: url.origin, changeOrigin: false } } },
  };
});
