package pe.lachacrita.controller;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.dto.CatalogDto.BaseProductOut;
import pe.lachacrita.dto.CatalogDto.CategoryOut;
import pe.lachacrita.dto.CatalogDto.FarmCard;
import pe.lachacrita.dto.CatalogDto.FarmDetail;
import pe.lachacrita.dto.CatalogDto.SearchOut;
import pe.lachacrita.service.CatalogService;

/** Lo público (sin sesión): categorías, catálogo maestro, búsqueda y chacras. */
@RestController
public class CatalogController {

    private final CatalogService catalog;
    private final AppProperties props;

    public CatalogController(CatalogService catalog, AppProperties props) {
        this.catalog = catalog;
        this.props = props;
    }

    @GetMapping("/categories")
    public List<CategoryOut> categories() {
        return catalog.categories();
    }

    @GetMapping("/base-products")
    public List<BaseProductOut> baseProducts(@RequestParam(defaultValue = "") String q,
                                             @RequestParam(required = false) String category) {
        return catalog.baseProducts(q, category);
    }

    @GetMapping("/farms")
    public List<FarmCard> farms(@RequestParam(required = false) Double lat, @RequestParam(required = false) Double lng,
                                @RequestParam(required = false) String category,
                                @RequestParam(defaultValue = "30") int limit) {
        return catalog.farms(lat(lat, lng), lng(lat, lng), category, Math.clamp(limit, 1, 100));
    }

    @GetMapping("/search")
    public SearchOut search(@RequestParam(defaultValue = "") String q,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) Double lat, @RequestParam(required = false) Double lng) {
        return catalog.search(q, category, lat(lat, lng), lng(lat, lng));
    }

    @GetMapping("/farms/{slug}")
    public FarmDetail farm(@PathVariable String slug, @RequestParam(required = false) Double lat,
                           @RequestParam(required = false) Double lng) {
        return catalog.farm(slug, lat(lat, lng), lng(lat, lng));
    }

    /** Sin ubicación del comprador se usa la Plaza de Armas de Huaral. */
    private double lat(Double lat, Double lng) {
        return lat != null && lng != null ? lat : props.defaultLat();
    }

    private double lng(Double lat, Double lng) {
        return lat != null && lng != null ? lng : props.defaultLng();
    }
}
