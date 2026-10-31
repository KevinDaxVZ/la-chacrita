package pe.lachacrita.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** La chacra vista y editada por su dueño. */
public final class FarmDto {

    private FarmDto() {
    }

    public record FarmIn(
            @NotNull(message = "Escribe el nombre de tu chacra") @Size(min = 2, max = 100,
                    message = "Escribe el nombre de tu chacra") String name,
            @Size(max = 1000) String description,
            @NotNull(message = "Elige tu distrito") @Size(min = 2, max = 80) String district,
            @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng,
            @DecimalMin("0") @DecimalMax("100000") BigDecimal minOrder,
            Boolean offersPickup,
            Boolean offersDelivery,
            @DecimalMin("0") @DecimalMax("1000") BigDecimal deliveryFee,
            @Min(1) @Max(500) Integer deliveryRadiusKm,
            Boolean offersMeetup,
            @Size(max = 120) String meetupPlace,
            @Size(max = 80) String meetupDay) {
    }

    /** Todos opcionales: solo se cambia lo que llega. */
    public record FarmUpdate(
            @Size(min = 2, max = 100) String name,
            @Size(max = 1000) String description,
            @Size(min = 2, max = 80) String district,
            @DecimalMin("-90") @DecimalMax("90") Double lat,
            @DecimalMin("-180") @DecimalMax("180") Double lng,
            @DecimalMin("0") @DecimalMax("100000") BigDecimal minOrder,
            Boolean offersPickup,
            Boolean offersDelivery,
            @DecimalMin("0") @DecimalMax("1000") BigDecimal deliveryFee,
            @Min(1) @Max(500) Integer deliveryRadiusKm,
            Boolean offersMeetup,
            @Size(max = 120) String meetupPlace,
            @Size(max = 80) String meetupDay) {
    }

    /** Incluye la ubicación exacta: solo la ve el dueño. */
    public record MyFarmOut(Long id, String slug, String name, String description, String photoUrl,
                            String coverUrl, String district, double lat, double lng, boolean verified,
                            boolean hidden, BigDecimal minOrder, boolean offersPickup, boolean offersDelivery,
                            BigDecimal deliveryFee, int deliveryRadiusKm, boolean offersMeetup, String meetupPlace,
                            String meetupDay) {
    }

    public record FarmSummary(double salesMonth, long ordersMonth, long pending, long active,
                              Double ratingAverage, long ratingCount, long productsActive, long productsPaused) {
    }
}
