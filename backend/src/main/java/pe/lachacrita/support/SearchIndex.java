package pe.lachacrita.support;

import pe.lachacrita.model.Farm;
import pe.lachacrita.model.Product;

/** Qué palabras hacen encontrable a un producto o a una chacra. */
public final class SearchIndex {

    private SearchIndex() {
    }

    /** Nombre, sinónimos ("palta" también se encuentra como "aguacate"), variedad y categoría. */
    public static String of(Product p) {
        return SearchText.build(p.getBase().getName(), p.getBase().getSynonyms(), p.getVariety(),
                p.getBase().getCategory().getName());
    }

    public static String of(Farm farm) {
        return SearchText.build(farm.getName(), farm.getUser().getFullName(), farm.getDistrict());
    }
}
