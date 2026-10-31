package pe.lachacrita.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import pe.lachacrita.model.CancelReason;
import pe.lachacrita.model.DeliveryType;
import pe.lachacrita.model.DisputeStatus;
import pe.lachacrita.model.OrderStatus;
import pe.lachacrita.model.Unit;

/** Pedidos, calificaciones y reclamos. */
public final class OrderDto {

    private OrderDto() {
    }

    public record OrderItemIn(@NotNull Long productId,
                              @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("100000")
                              BigDecimal quantity) {
    }

    public record OrderIn(
            @NotBlank String farm,
            @NotEmpty(message = "Tu pedido está vacío") @Size(max = 40) List<@Valid OrderItemIn> items,
            @NotNull(message = "Elige cómo recibir tu pedido") DeliveryType deliveryType,
            @Size(max = 200) String address,
            @DecimalMin("-90") @DecimalMax("90") Double lat,
            @DecimalMin("-180") @DecimalMax("180") Double lng,
            LocalDate desiredDate,
            @Size(max = 500) String note) {
    }

    /** item_id → cantidad final (solo a la baja). Vacío = se confirma tal cual. */
    public record ConfirmIn(Map<Long, BigDecimal> quantities) {
    }

    public record ReviewIn(@NotNull @Min(1) @Max(5) Integer stars, @Size(max = 500) String comment) {
    }

    public record OrderItemOut(Long id, Long productId, String name, Unit unit, String image, BigDecimal unitPrice,
                               BigDecimal quantity, BigDecimal subtotal) {
    }

    /** by: "buyer", "farmer" o "system". */
    public record OrderEventOut(OrderStatus status, String by, String note, String at) {
    }

    public record Reputation(Double average, long count, long delivered, long noShows) {
    }

    /** phone solo con el pedido confirmado o listo; reputation solo la ve el agricultor. */
    public record PartyOut(String name, String phone, Reputation reputation) {
    }

    /** pickup_lat/lng solo con recojo y pedido confirmado o listo (para el comprador). */
    public record FarmPartyOut(String name, String phone, Reputation reputation, String slug, String district,
                               String coverUrl, Double pickupLat, Double pickupLng, String meetupPlace,
                               String meetupDay) {
    }

    public record MyReviewOut(int stars, String comment, boolean published) {
    }

    public record DisputeView(Long id, String reason, DisputeStatus status, String resolution, String createdAt) {
    }

    public record OrderOut(Long id, OrderStatus status, CancelReason cancelReason, DeliveryType deliveryType,
                           String address, LocalDate desiredDate, String note, BigDecimal subtotal,
                           BigDecimal deliveryFee, BigDecimal total, String createdAt, String expiresAt,
                           String deliveredAt, String myRole, List<String> actions, FarmPartyOut farm,
                           PartyOut buyer, List<OrderItemOut> items, List<OrderEventOut> events,
                           MyReviewOut myReview, MyReviewOut theirReview, boolean canReview,
                           List<DisputeView> disputes) {
    }

    public record DisputeIn(@NotBlank(message = "Cuéntanos qué pasó") @Size(min = 5, max = 500,
            message = "Cuéntanos qué pasó (al menos 5 letras)") String reason) {
    }

    public record ResolveIn(@NotBlank(message = "Escribe cómo se resolvió") @Size(max = 500) String resolution) {
    }

    /** Reclamo visto por el administrador, con el contexto del pedido. */
    public record DisputeOut(Long id, Long orderId, String orderStatus, BigDecimal orderTotal, String farm,
                             String buyer, String author, String authorRole, String reason, DisputeStatus status,
                             String resolution, String createdAt, String resolvedAt) {
    }
}
