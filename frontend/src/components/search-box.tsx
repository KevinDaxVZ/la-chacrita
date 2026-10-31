import { Search } from "lucide-react";

/** Buscador grande. Formulario GET simple: funciona incluso sin JavaScript. */
export function SearchBox({ defaultValue = "", autoFocus = false, category }: { defaultValue?: string; autoFocus?: boolean; category?: string }) {
  return (
    <form action="/buscar" role="search" className="relative">
      <label htmlFor="q" className="sr-only">Buscar productos o agricultores</label>
      <input id="q" name="q" type="search" defaultValue={defaultValue} autoFocus={autoFocus} enterKeyHint="search"
        placeholder="Naranja, papa, palta…"
        className="block min-h-15 w-full rounded-2xl border-2 border-linea bg-superficie py-3 pl-5 pr-16 text-lg shadow-sm outline-none placeholder:text-apagado focus:border-chacra" />
      {category && <input type="hidden" name="cat" value={category} />}
      <button type="submit" aria-label="Buscar"
        className="absolute right-2 top-1/2 flex size-11 -translate-y-1/2 items-center justify-center rounded-xl bg-chacra text-white hover:bg-chacra-oscuro">
        <Search size={22} />
      </button>
    </form>
  );
}
