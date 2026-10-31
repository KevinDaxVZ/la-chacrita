package pe.lachacrita.service;

import java.util.List;
import pe.lachacrita.dto.CatalogDto.BaseProductOut;
import pe.lachacrita.dto.CatalogDto.CategoryOut;
import pe.lachacrita.dto.CatalogDto.FarmCard;
import pe.lachacrita.dto.CatalogDto.FarmDetail;
import pe.lachacrita.dto.CatalogDto.SearchOut;

/** Lo público: categorías, catálogo maestro, búsqueda y chacras ordenadas por cercanía. */
public interface CatalogService {

    List<CategoryOut> categories();

    List<BaseProductOut> baseProducts(String query, String category);

    List<FarmCard> farms(double lat, double lng, String category, int limit);

    SearchOut search(String query, String category, double lat, double lng);

    FarmDetail farm(String slug, double lat, double lng);
}
