package pe.lachacrita.service.impl;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pe.lachacrita.dao.BaseProductDao;
import pe.lachacrita.dao.FarmDao;
import pe.lachacrita.dao.OrderDao;
import pe.lachacrita.dao.ProductDao;
import pe.lachacrita.dao.UserDao;
import pe.lachacrita.dto.CatalogDto.MyProductOut;
import pe.lachacrita.dto.CatalogDto.ProductIn;
import pe.lachacrita.dto.CatalogDto.ProductUpdate;
import pe.lachacrita.dto.CatalogDto.Rating;
import pe.lachacrita.dto.FarmDto.FarmIn;
import pe.lachacrita.dto.FarmDto.FarmSummary;
import pe.lachacrita.dto.FarmDto.FarmUpdate;
import pe.lachacrita.dto.FarmDto.MyFarmOut;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.mapper.CatalogMapper;
import pe.lachacrita.model.BaseProduct;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.OrderStatus;
import pe.lachacrita.model.Product;
import pe.lachacrita.model.User;
import pe.lachacrita.service.MediaStorage;
import pe.lachacrita.service.MyFarmService;
import pe.lachacrita.service.OrderService;
import pe.lachacrita.service.ReviewService;
import pe.lachacrita.support.Money;
import pe.lachacrita.support.SearchIndex;
import pe.lachacrita.support.SearchText;

@Service
public class MyFarmServiceImpl implements MyFarmService {

    private static final Set<String> RESERVED_SLUGS = Set.of("me", "nueva", "admin");

    private final FarmDao farms;
    private final UserDao users;
    private final ProductDao products;
    private final BaseProductDao baseProducts;
    private final OrderDao orders;
    private final OrderService orderService;
    private final ReviewService reviews;
    private final MediaStorage media;
    private final CatalogMapper mapper;

    public MyFarmServiceImpl(FarmDao farms, UserDao users, ProductDao products, BaseProductDao baseProducts,
                             OrderDao orders, OrderService orderService, ReviewService reviews, MediaStorage media,
                             CatalogMapper mapper) {
        this.farms = farms;
        this.users = users;
        this.products = products;
        this.baseProducts = baseProducts;
        this.orders = orders;
        this.orderService = orderService;
        this.reviews = reviews;
        this.media = media;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public MyFarmOut create(User user, FarmIn in) {
        if (farms.existsByUserId(user.getId())) {
            throw ApiException.conflict("Ya tienes una chacra");
        }
        Farm farm = new Farm(users.findById(user.getId()).orElseThrow(), uniqueSlug(in.name()));
        farm.setName(in.name().strip());
        farm.setDescription(StringUtils.defaultString(in.description()).strip());
        farm.setDistrict(in.district().strip());
        farm.setLat(in.lat());
        farm.setLng(in.lng());
        farm.setMinOrder(in.minOrder());
        farm.setOffersPickup(in.offersPickup() == null || in.offersPickup());
        farm.setOffersDelivery(Boolean.TRUE.equals(in.offersDelivery()));
        if (in.deliveryFee() != null) {
            farm.setDeliveryFee(in.deliveryFee());
        }
        if (in.deliveryRadiusKm() != null) {
            farm.setDeliveryRadiusKm(in.deliveryRadiusKm());
        }
        farm.setOffersMeetup(Boolean.TRUE.equals(in.offersMeetup()));
        farm.setMeetupPlace(StringUtils.trimToNull(in.meetupPlace()));
        farm.setMeetupDay(StringUtils.trimToNull(in.meetupDay()));
        checkDelivery(farm);
        farm.setSearchText(SearchIndex.of(farm));
        return mapper.myFarm(farms.save(farm));
    }

    @Override
    @Transactional(readOnly = true)
    public Farm require(User user) {
        return farms.findByUserId(user.getId())
                .orElseThrow(() -> ApiException.notFound("Todavía no creaste tu chacra"));
    }

    @Override
    @Transactional(readOnly = true)
    public MyFarmOut get(User user) {
        return mapper.myFarm(require(user));
    }

    @Override
    @Transactional
    public MyFarmOut update(User user, FarmUpdate in) {
        Farm farm = require(user);
        if (in.name() != null) farm.setName(in.name().strip());
        if (in.description() != null) farm.setDescription(in.description().strip());
        if (in.district() != null) farm.setDistrict(in.district().strip());
        if (in.lat() != null) farm.setLat(in.lat());
        if (in.lng() != null) farm.setLng(in.lng());
        if (in.minOrder() != null) farm.setMinOrder(in.minOrder().signum() == 0 ? null : in.minOrder());
        if (in.offersPickup() != null) farm.setOffersPickup(in.offersPickup());
        if (in.offersDelivery() != null) farm.setOffersDelivery(in.offersDelivery());
        if (in.deliveryFee() != null) farm.setDeliveryFee(in.deliveryFee());
        if (in.deliveryRadiusKm() != null) farm.setDeliveryRadiusKm(in.deliveryRadiusKm());
        if (in.offersMeetup() != null) farm.setOffersMeetup(in.offersMeetup());
        if (in.meetupPlace() != null) farm.setMeetupPlace(StringUtils.trimToNull(in.meetupPlace()));
        if (in.meetupDay() != null) farm.setMeetupDay(StringUtils.trimToNull(in.meetupDay()));
        checkDelivery(farm);
        farm.setSearchText(SearchIndex.of(farm));
        return mapper.myFarm(farms.save(farm));
    }

    @Override
    @Transactional
    public MyFarmOut uploadPhoto(User user, String kind, MultipartFile file) {
        Farm farm = require(user);
        String url = media.save(file, "farms");
        if ("photo".equals(kind)) {
            farm.setPhotoUrl(url);
        } else {
            farm.setCoverUrl(url);
        }
        return mapper.myFarm(farms.save(farm));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MyProductOut> products(User user) {
        return products.findByFarmIdOrderByActiveDescIdDesc(require(user).getId()).stream()
                .map(mapper::myProduct).toList();
    }

    @Override
    @Transactional
    public MyProductOut createProduct(User user, ProductIn in) {
        Farm farm = require(user);
        BaseProduct base = baseProducts.findById(in.baseProductId())
                .orElseThrow(() -> ApiException.badRequest("Elige un producto de la lista"));
        Product p = new Product(farm, base);
        p.setVariety(StringUtils.trimToNull(in.variety()));
        p.setDescription(StringUtils.defaultString(in.description()).strip());
        p.setPrice(in.price());
        p.setUnit(in.unit());
        p.setUnitKg(in.unitKg());
        if (in.minQty() != null) p.setMinQty(in.minQty());
        if (in.step() != null) p.setStep(in.step());
        p.setStock(in.stock());
        checkStep(p);
        p.setSearchText(SearchIndex.of(p));
        return mapper.myProduct(products.save(p));
    }

    @Override
    @Transactional
    public MyProductOut updateProduct(User user, Long productId, ProductUpdate in) {
        Product p = myProduct(user, productId);
        if (in.variety() != null) p.setVariety(StringUtils.trimToNull(in.variety()));
        if (in.description() != null) p.setDescription(in.description().strip());
        if (in.price() != null) p.setPrice(in.price());
        if (in.unit() != null) p.setUnit(in.unit());
        if (in.unitKg() != null) p.setUnitKg(in.unitKg());
        if (in.minQty() != null) p.setMinQty(in.minQty());
        if (in.step() != null) p.setStep(in.step());
        if (in.stock() != null) p.setStock(in.stock());
        if (in.isActive() != null) p.setActive(in.isActive());
        checkStep(p);
        p.setSearchText(SearchIndex.of(p));
        return mapper.myProduct(products.save(p));
    }

    @Override
    @Transactional
    public MyProductOut uploadProductPhoto(User user, Long productId, MultipartFile file) {
        Product p = myProduct(user, productId);
        p.setPhotoUrl(media.save(file, "products"));
        return mapper.myProduct(products.save(p));
    }

    @Override
    @Transactional
    public FarmSummary summary(User user) {
        Farm farm = require(user);
        orderService.expireDue(null, null, farm.getId());
        Instant month = ZonedDateTime.now(ZoneOffset.UTC).withDayOfMonth(1).toLocalDate()
                .atStartOfDay(ZoneOffset.UTC).toInstant();
        Object[] sales = orders.salesSince(farm.getId(), month).get(0);
        Map<OrderStatus, Long> byStatus = new EnumMap<>(OrderStatus.class);
        for (Object[] row : orders.countByStatus(farm.getId())) {
            byStatus.put((OrderStatus) row[0], ((Number) row[1]).longValue());
        }
        Rating rating = reviews.farmRatings(List.of(farm.getId())).get(farm.getId());
        long active = products.countByFarmIdAndActiveTrue(farm.getId());
        long total = products.countByFarmId(farm.getId());
        return new FarmSummary(((Number) sales[0]).doubleValue(), ((Number) sales[1]).longValue(),
                byStatus.getOrDefault(OrderStatus.PENDING, 0L),
                byStatus.getOrDefault(OrderStatus.CONFIRMED, 0L) + byStatus.getOrDefault(OrderStatus.READY, 0L),
                rating.average(), rating.count(), active, total - active);
    }

    private Product myProduct(User user, Long productId) {
        return products.findByIdAndFarmId(productId, require(user).getId())
                .orElseThrow(() -> ApiException.notFound("Producto no encontrado"));
    }

    private String uniqueSlug(String name) {
        String base = StringUtils.left(SearchText.normalize(name).replace(' ', '-'), 60);
        if (base.isEmpty()) {
            base = "chacra";
        }
        String slug = base;
        for (int n = 2; RESERVED_SLUGS.contains(slug) || farms.existsBySlug(slug); n++) {
            slug = base + "-" + n;
        }
        return slug;
    }

    private static void checkDelivery(Farm farm) {
        if (!(farm.isOffersPickup() || farm.isOffersDelivery() || farm.isOffersMeetup())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "Elige al menos una forma de entrega");
        }
        if (farm.isOffersMeetup() && farm.getMeetupPlace() == null) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "Indica el punto de encuentro");
        }
    }

    private static void checkStep(Product p) {
        if (!Money.isMultiple(p.getMinQty(), p.getStep())) {
            throw ApiException.badRequest("La cantidad mínima debe ser múltiplo del salto");
        }
    }
}
