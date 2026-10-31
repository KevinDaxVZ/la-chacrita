package pe.lachacrita.service.impl;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.lachacrita.dao.BaseProductDao;
import pe.lachacrita.dao.CategoryDao;
import pe.lachacrita.dao.FarmDao;
import pe.lachacrita.dao.ProductDao;
import pe.lachacrita.dao.ReviewDao;
import pe.lachacrita.dto.CatalogDto.BaseProductOut;
import pe.lachacrita.dto.CatalogDto.CategoryOut;
import pe.lachacrita.dto.CatalogDto.FarmCard;
import pe.lachacrita.dto.CatalogDto.FarmDetail;
import pe.lachacrita.dto.CatalogDto.ProductOut;
import pe.lachacrita.dto.CatalogDto.Rating;
import pe.lachacrita.dto.CatalogDto.SearchOut;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.mapper.CatalogMapper;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.Product;
import pe.lachacrita.service.CatalogService;
import pe.lachacrita.service.ReviewService;
import pe.lachacrita.support.SearchText;

@Service
@Transactional(readOnly = true)
public class CatalogServiceImpl implements CatalogService {

    private final CategoryDao categories;
    private final BaseProductDao baseProducts;
    private final FarmDao farms;
    private final ProductDao products;
    private final ReviewDao reviewDao;
    private final ReviewService reviews;
    private final CatalogMapper mapper;

    public CatalogServiceImpl(CategoryDao categories, BaseProductDao baseProducts, FarmDao farms,
                              ProductDao products, ReviewDao reviewDao, ReviewService reviews,
                              CatalogMapper mapper) {
        this.categories = categories;
        this.baseProducts = baseProducts;
        this.farms = farms;
        this.products = products;
        this.reviewDao = reviewDao;
        this.reviews = reviews;
        this.mapper = mapper;
    }

    @Override
    public List<CategoryOut> categories() {
        return categories.findAllByOrderBySortAsc().stream()
                .map(c -> new CategoryOut(c.getId(), c.getName(), c.getSlug(), c.getIcon()))
                .toList();
    }

    @Override
    public List<BaseProductOut> baseProducts(String query, String category) {
        return baseProducts.findAllSorted().stream()
                .filter(b -> category == null || b.getCategory().getSlug().equals(category))
                .filter(b -> StringUtils.isBlank(query)
                        || SearchText.matches(SearchText.build(b.getName(), b.getSynonyms()), query))
                .map(b -> new BaseProductOut(b.getId(), b.getName(), b.getSlug(), b.getCategory().getSlug(),
                        b.getPhotoUrl(), b.getDefaultUnit()))
                .toList();
    }

    @Override
    public List<FarmCard> farms(double lat, double lng, String category, int limit) {
        List<Farm> found = new ArrayList<>(farms.findWithAvailableProducts(StringUtils.trimToNull(category)));
        found.sort(Comparator.comparingDouble(f -> mapper.km(f, lat, lng)));
        return cards(found.stream().limit(limit).toList(), lat, lng);
    }

    /** Productos y chacras que coinciden, de la más cercana a la más lejana (sin ocultar las lejanas). */
    @Override
    public SearchOut search(String query, String category, double lat, double lng) {
        String cat = StringUtils.trimToNull(category);
        List<Product> found = new ArrayList<>(products.findAll(availableMatching(query, cat)));
        found.sort(Comparator.<Product>comparingDouble(p -> mapper.km(p.getFarm(), lat, lng))
                .thenComparing(Product::getPrice));

        // Chacras: primero las que tienen el producto; luego las que coinciden por nombre o distrito
        Map<Long, Farm> withProduct = new LinkedHashMap<>();
        found.forEach(p -> withProduct.putIfAbsent(p.getFarm().getId(), p.getFarm()));
        List<Farm> byName = cat != null || SearchText.words(query).isEmpty() ? List.of()
                : farms.findWithAvailableProducts(null).stream()
                        .filter(f -> !withProduct.containsKey(f.getId()))
                        .filter(f -> SearchText.matches(f.getSearchText(), query))
                        .toList();
        Comparator<Farm> byKm = Comparator.comparingDouble(f -> mapper.km(f, lat, lng));
        List<Farm> ordered = new ArrayList<>(withProduct.values().stream().sorted(byKm).toList());
        ordered.addAll(byName.stream().sorted(byKm).toList());

        Map<Long, Rating> ratings = reviews.farmRatings(ordered.stream().map(Farm::getId).toList());
        List<ProductOut> productOut = found.stream().limit(80)
                .map(p -> mapper.product(p, mapper.farmRef(p.getFarm(), ratings.get(p.getFarm().getId()), lat, lng)))
                .toList();
        return new SearchOut(productOut, cards(ordered.stream().limit(40).toList(), lat, lng));
    }

    @Override
    public FarmDetail farm(String slug, double lat, double lng) {
        Farm farm = farms.findBySlugAndHiddenFalse(slug).orElseThrow(() -> ApiException.notFound("Esa chacra no existe"));
        Rating rating = reviews.farmRatings(List.of(farm.getId())).get(farm.getId());
        List<Product> listed = products.findListedByFarmId(farm.getId());
        List<String> names = listed.stream().map(p -> p.getBase().getName()).distinct().toList();
        return new FarmDetail(mapper.farmCard(farm, rating, lat, lng, names), farm.getDescription(),
                farm.getMinOrder(), farm.getDeliveryFee(), farm.getDeliveryRadiusKm(), farm.getMeetupPlace(),
                farm.getMeetupDay(), mapper.memberSince(farm),
                listed.stream().map(p -> mapper.product(p, null)).toList(),
                reviewDao.visibleForFarm(farm.getId(), Instant.now(), PageRequest.of(0, 20)).stream()
                        .map(mapper::review).toList());
    }

    /** Tarjetas en el orden recibido, con su calificación y hasta 5 productos disponibles. */
    private List<FarmCard> cards(List<Farm> list, double lat, double lng) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> ids = list.stream().map(Farm::getId).toList();
        Map<Long, Rating> ratings = reviews.farmRatings(ids);
        Map<Long, Set<String>> names = products.findAvailableByFarmIds(ids).stream()
                .collect(Collectors.groupingBy(p -> p.getFarm().getId(),
                        Collectors.mapping(p -> p.getBase().getName(), Collectors.toCollection(LinkedHashSet::new))));
        return list.stream()
                .map(f -> mapper.farmCard(f, ratings.get(f.getId()), lat, lng,
                        names.getOrDefault(f.getId(), Set.of()).stream().limit(5).toList()))
                .toList();
    }

    /**
     * Consulta con la API Criteria (Specification): producto disponible, chacra visible y cada palabra
     * de la búsqueda (o su singular) contenida en search_text. Funciona igual en PostgreSQL y H2.
     */
    static Specification<Product> availableMatching(String query, String category) {
        return (root, q, cb) -> {
            List<Predicate> all = new ArrayList<>();
            all.add(cb.isTrue(root.get("active")));
            all.add(cb.isFalse(root.get("hidden")));
            all.add(cb.greaterThan(root.get("stock"), BigDecimal.ZERO));
            all.add(cb.isFalse(root.get("farm").get("hidden")));
            if (category != null) {
                all.add(cb.equal(root.get("base").get("category").get("slug"), category));
            }
            for (String word : SearchText.words(query)) {
                if (word.length() < 2) {
                    continue;
                }
                Predicate[] anyVariant = SearchText.variants(word).stream()
                        .map(v -> cb.like(root.get("searchText"), "%" + v + "%"))
                        .toArray(Predicate[]::new);
                all.add(cb.or(anyVariant));
            }
            return cb.and(all.toArray(Predicate[]::new));
        };
    }
}
