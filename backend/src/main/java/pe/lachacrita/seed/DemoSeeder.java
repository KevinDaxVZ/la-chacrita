package pe.lachacrita.seed;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.dao.BaseProductDao;
import pe.lachacrita.dao.CategoryDao;
import pe.lachacrita.dao.FarmDao;
import pe.lachacrita.dao.OrderDao;
import pe.lachacrita.dao.ProductDao;
import pe.lachacrita.dao.ReviewDao;
import pe.lachacrita.dao.UserDao;
import pe.lachacrita.model.BaseProduct;
import pe.lachacrita.model.Category;
import pe.lachacrita.model.DeliveryType;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.Order;
import pe.lachacrita.model.OrderEvent;
import pe.lachacrita.model.OrderItem;
import pe.lachacrita.model.OrderStatus;
import pe.lachacrita.model.Product;
import pe.lachacrita.model.Review;
import pe.lachacrita.model.ReviewDirection;
import pe.lachacrita.model.Role;
import pe.lachacrita.model.Unit;
import pe.lachacrita.model.User;
import pe.lachacrita.support.Money;
import pe.lachacrita.support.SearchIndex;
import tools.jackson.databind.json.JsonMapper;

/**
 * Datos demo al arrancar con la base vacía: catálogo maestro (7 categorías, 52 productos) y 12 chacras
 * del valle de Huaral (más 2 lejanas) con pedidos entregados y reseñas, para que la app no se vea vacía.
 * Datos en resources/seed/demo.json; fotos en assets/seed/photos (Pixabay, ver manifest.json).
 */
@Component
public class DemoSeeder implements ApplicationRunner {

    record SeedData(List<SeedCategory> categories, List<SeedBase> baseProducts, List<SeedFarm> farms,
                    List<SeedBuyer> buyers, List<SeedComment> reviewComments) {
    }

    record SeedCategory(String slug, String name, String icon) {
    }

    record SeedBase(String category, String slug, String name, String synonyms, String unit) {
    }

    record SeedFarm(String slug, String name, String owner, String phone, String district, double lat, double lng,
                    String cover, boolean verified, String description, boolean pickup, boolean delivery, String fee,
                    int radius, String meetupPlace, String meetupDay, List<SeedProduct> products) {
    }

    record SeedProduct(String base, String variety, String price, String unit, String unitKg, String minQty,
                       String step, String stock) {
    }

    record SeedBuyer(String phone, String name) {
    }

    record SeedComment(int stars, String comment) {
    }

    private static final Logger log = LoggerFactory.getLogger(DemoSeeder.class);

    private final AppProperties props;
    private final JsonMapper json;
    private final CategoryDao categories;
    private final BaseProductDao baseProducts;
    private final UserDao users;
    private final FarmDao farms;
    private final ProductDao products;
    private final OrderDao orders;
    private final ReviewDao reviews;

    public DemoSeeder(AppProperties props, JsonMapper json, CategoryDao categories, BaseProductDao baseProducts,
                      UserDao users, FarmDao farms, ProductDao products, OrderDao orders, ReviewDao reviews) {
        this.props = props;
        this.json = json;
        this.categories = categories;
        this.baseProducts = baseProducts;
        this.users = users;
        this.farms = farms;
        this.products = products;
        this.orders = orders;
        this.reviews = reviews;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (!props.seedDemo() || categories.count() > 0) {
            return;
        }
        SeedData data;
        try (InputStream in = new ClassPathResource("seed/demo.json").getInputStream()) {
            data = json.readValue(in, SeedData.class);
        }
        Map<String, BaseProduct> bases = seedCatalog(data);
        List<User> buyers = data.buyers().stream()
                .map(b -> {
                    User u = new User(b.phone(), b.name());
                    u.setDistrict("Huaral");
                    u.setLat(props.defaultLat());
                    u.setLng(props.defaultLng());
                    return users.save(u);
                })
                .toList();
        Random rnd = new Random(7);
        for (SeedFarm f : data.farms()) {
            Farm farm = seedFarm(f, bases);
            if (!"chacra-nueva-esperanza".equals(f.slug())) {  // chacra nueva: sin reseñas ("Nuevo")
                seedHistory(farm, buyers, data.reviewComments(), rnd);
            }
        }
        User admin = new User("+51" + props.adminPhone(), "Administración La Chacrita");
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Datos demo: {} productos base, {} chacras, {} compradores. Admin: {}", bases.size(),
                data.farms().size(), buyers.size(), props.adminPhone());
    }

    private Map<String, BaseProduct> seedCatalog(SeedData data) {
        Map<String, Category> cats = new HashMap<>();
        int sort = 0;
        for (SeedCategory c : data.categories()) {
            cats.put(c.slug(), categories.save(new Category(c.slug(), c.name(), c.icon(), sort++)));
        }
        Map<String, BaseProduct> bases = new HashMap<>();
        for (SeedBase b : data.baseProducts()) {
            BaseProduct base = new BaseProduct(b.slug(), b.name(), cats.get(b.category()), b.synonyms(), Unit.of(b.unit()));
            base.setPhotoUrl(photo(b.slug(), "catalog"));
            bases.put(b.slug(), baseProducts.save(base));
        }
        return bases;
    }

    private Farm seedFarm(SeedFarm f, Map<String, BaseProduct> bases) {
        User owner = new User(f.phone(), f.owner());
        owner.setDistrict(f.district());
        owner = users.save(owner);
        Farm farm = new Farm(owner, f.slug());
        farm.setName(f.name());
        farm.setDescription(f.description());
        farm.setDistrict(f.district());
        farm.setLat(f.lat());
        farm.setLng(f.lng());
        farm.setVerified(f.verified());
        farm.setCoverUrl(photo("cover-" + f.cover(), "covers"));
        farm.setOffersPickup(f.pickup());
        farm.setOffersDelivery(f.delivery());
        farm.setDeliveryFee(new BigDecimal(f.fee()));
        farm.setDeliveryRadiusKm(f.radius());
        farm.setOffersMeetup(f.meetupPlace() != null);
        farm.setMeetupPlace(f.meetupPlace());
        farm.setMeetupDay(f.meetupDay());
        farm.setSearchText(SearchIndex.of(farm));
        farm = farms.save(farm);
        for (SeedProduct sp : f.products()) {
            Product p = new Product(farm, bases.get(sp.base()));
            p.setVariety(sp.variety());
            p.setPrice(new BigDecimal(sp.price()));
            p.setUnit(Unit.of(sp.unit()));
            p.setUnitKg(sp.unitKg() == null ? null : new BigDecimal(sp.unitKg()));
            p.setMinQty(new BigDecimal(sp.minQty()));
            p.setStep(new BigDecimal(sp.step()));
            p.setStock(new BigDecimal(sp.stock()));
            p.setSearchText(SearchIndex.of(p));
            products.save(p);
        }
        return farm;
    }

    /** Pedidos entregados y calificados por ambas partes, para que haya estrellas reales. */
    private void seedHistory(Farm farm, List<User> buyers, List<SeedComment> comments, Random rnd) {
        List<Product> list = new ArrayList<>(products.findByFarmIdOrderByActiveDescIdDesc(farm.getId()));
        int count = 3 + rnd.nextInt(4);
        for (int k = 0; k < count; k++) {
            User buyer = buyers.get(k % buyers.size());
            Product p = list.get(rnd.nextInt(list.size()));
            BigDecimal qty = p.getMinQty().max(BigDecimal.valueOf(1 + rnd.nextInt(5)));
            Instant when = Instant.now().minus(Duration.ofDays(8 + rnd.nextInt(53)));
            BigDecimal line = Money.cents(p.getPrice().multiply(qty));
            Order order = new Order(buyer, farm, DeliveryType.PICKUP);
            order.setStatus(OrderStatus.DELIVERED);
            order.setSubtotal(line);
            order.setTotal(line);
            order.setExpiresAt(when.plus(Duration.ofHours(24)));
            order.setDeliveredAt(when.plus(Duration.ofDays(1)));
            order.setCreatedAt(when);
            order.addItem(new OrderItem(p, qty, line));
            order.addEvent(new OrderEvent(OrderStatus.PENDING, buyer.getId(), "", when));
            order.addEvent(new OrderEvent(OrderStatus.CONFIRMED, farm.getUser().getId(), "", when.plus(Duration.ofHours(2))));
            order.addEvent(new OrderEvent(OrderStatus.DELIVERED, farm.getUser().getId(), "", when.plus(Duration.ofDays(1))));
            order = orders.save(order);

            SeedComment c = comments.get(rnd.nextInt(comments.size()));
            Instant published = when.plus(Duration.ofDays(2));
            reviews.save(review(order, buyer, ReviewDirection.TO_FARM, c.stars(), c.comment(), farm.getUser().getId(), published));
            reviews.save(review(order, farm.getUser(), ReviewDirection.TO_BUYER, 5, "Puntual y amable.", buyer.getId(), published));
        }
    }

    private static Review review(Order order, User author, ReviewDirection dir, int stars, String comment,
                                 Long target, Instant at) {
        Review r = new Review(order, author, dir, stars, comment);
        r.setFarmId(order.getFarm().getId());
        r.setTargetUserId(target);
        r.setCreatedAt(at);
        r.setPublishedAt(at);
        return r;
    }

    /** Copia la foto demo a media/ y devuelve su URL pública, o null si no hay foto. */
    private String photo(String name, String folder) {
        Path src = Path.of(props.seedPhotosDir(), name + ".jpg");
        if (!Files.exists(src)) {
            return null;
        }
        try {
            Path dir = Files.createDirectories(Path.of(props.mediaDir(), folder));
            Files.copy(src, dir.resolve(name + ".jpg"), StandardCopyOption.REPLACE_EXISTING);
            return props.mediaUrl() + "/" + folder + "/" + name + ".jpg";
        } catch (IOException e) {
            log.warn("No se pudo copiar la foto {}", src, e);
            return null;
        }
    }
}
