import Link from "next/link";

/** Marca: una papa que hace de canasta del carrito, con su brote. */
export function LogoMark({ className = "size-9" }: { className?: string }) {
  return (
    <svg viewBox="0 0 48 48" className={className} aria-hidden="true">
      <path d="M3 9h5l4.5 13" fill="none" stroke="var(--tierra)" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
      <path d="M11.5 23.5c-.6-5.6 6.4-8.2 14.6-8.2 8.6 0 16.6 1.6 16.4 8-.2 6.5-5.4 10.5-15.6 10.5-9.3 0-14.8-4.2-15.4-10.3z" fill="#c08a4f" />
      <circle cx="20" cy="23" r="1.4" fill="#7a5230" />
      <circle cx="30" cy="20.5" r="1.2" fill="#7a5230" />
      <circle cx="35" cy="27" r="1.4" fill="#7a5230" />
      <path d="M27 16v-5" stroke="var(--chacra)" strokeWidth="2.4" strokeLinecap="round" />
      <path d="M27 11.5c.2-5.2 4-8.5 9.5-8.3-.3 5.1-4 8.4-9.5 8.3z" fill="var(--chacra)" />
      <path d="M26.8 12.5c-.9-3.3-3.6-5.3-7.2-5.1.7 3.2 3.4 5.2 7.2 5.1z" fill="#5aa04a" />
      <circle cx="18" cy="40" r="3.2" fill="var(--tierra)" />
      <circle cx="35" cy="40" r="3.2" fill="var(--tierra)" />
    </svg>
  );
}

export function Logo() {
  return (
    <Link href="/" className="flex items-center gap-1.5 text-xl font-bold tracking-tight text-chacra" aria-label="La Chacrita, inicio">
      <LogoMark />
      <span>La Chacrita</span>
    </Link>
  );
}
