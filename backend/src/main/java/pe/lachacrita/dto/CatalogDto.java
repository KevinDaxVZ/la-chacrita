package pe.lachacrita.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import pe.lachacrita.model.Unit;

/** Lo que ve el comprador: categorías, productos, chacras y reseñas. */
public final class CatalogDto {

    private CatalogDto() {
    }

    public record CategoryOut(Long id, String name, String slug, String icon) {
    }

    public record BaseProductOut(Long id, String name, String slug, String category, String photoUrl,
                                 Unit defaultUnit) {
    }

    /** average = null cuando todavía no hay reseñas visibles. */
    public record Rating(Double average, long count) {
        public static final Rating NONE = new Rating(null, 0);
    }

    public record FarmRef(String slug, String name, String district, boolean verified, Rating rating,
                          double distanceKm) {
    }

    public record ProductOut(Long id, String name, String base, String category, String variety,
                             String description, String image, BigDecimal price, Unit unit, BigDecimal unitKg,
                             BigDecimal pricePerKg, BigDecimal minQty, BigDecimal step, BigDecimal stock,
                             FarmRef farm) {
    }

    public record MyProductOut(@JsonUnwrapped ProductOut product, boolean isActive, boolean hidden,
                               String photoUrl) {
    }

    public record FarmCard(String slug, String name, String ownerName, String district, String coverUrl,
                           String photoUrl, boolean verified, Rating rating, double distanceKm,
                           List<String> products, boolean offersPickup, boolean offersDelivery,
                           boolean offersMeetup) {
    }

    public record ReviewOut(Long id, String author, int stars, String comment, String createdAt) {
    }

    public record FarmDetail(@JsonUnwrapped FarmCard card, String description, BigDecimal minOrder,
                             BigDecimal deliveryFee, int deliveryRadiusKm, String meetupPlace, String meetupDay,
                             String memberSince, List<ProductOut> productList, List<ReviewOut> reviews) {
    }

    public record SearchOut(List<ProductOut> products, List<FarmCard> farms) {
    }

    public record ProductIn(
            @NotNull(message = "Elige un producto de la lista") Long baseProductId,
            @Size(max = 60) String variety,
            @Size(max = 500) String description,
            @NotNull(message = "Escribe el precio") @DecimalMin(value = "0", inclusive = false,
                    message = "El precio debe ser mayor que 0") @DecimalMax("100000") @Digits(integer = 6, fraction = 2)
            BigDecimal price,
            @NotNull(message = "Elige la unidad") Unit unit,
            @DecimalMin(value = "0", inclusive = false) @DecimalMax("1000") BigDecimal unitKg,
            @DecimalMin(value = "0", inclusive = false) BigDecimal minQty,
            @DecimalMin(value = "0", inclusive = false) BigDecimal step,
            @NotNull(message = "Escribe cuánto tienes") @DecimalMin("0") @DecimalMax("1000000") BigDecimal stock) {
    }

    public record ProductUpdate(
            @Size(max = 60) String variety,
            @Size(max = 500) String description,
            @DecimalMin(value = "0", inclusive = false) @DecimalMax("100000") BigDecimal price,
            Unit unit,
            @DecimalMin(value = "0", inclusive = false) @DecimalMax("1000") BigDecimal unitKg,
            @DecimalMin(value = "0", inclusive = false) BigDecimal minQty,
            @DecimalMin(value = "0", inclusive = false) BigDecimal step,
            @DecimalMin("0") @DecimalMax("1000000") BigDecimal stock,
            Boolean isActive) {
    }
}
