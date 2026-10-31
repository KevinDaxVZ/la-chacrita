package pe.lachacrita.mapper;

import static pe.lachacrita.service.OrderActions.BUYER;
import static pe.lachacrita.service.OrderActions.FARMER;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;
import pe.lachacrita.dao.DisputeDao;
import pe.lachacrita.dto.OrderDto.DisputeView;
import pe.lachacrita.dto.OrderDto.FarmPartyOut;
import pe.lachacrita.dto.OrderDto.MyReviewOut;
import pe.lachacrita.dto.OrderDto.OrderEventOut;
import pe.lachacrita.dto.OrderDto.OrderItemOut;
import pe.lachacrita.dto.OrderDto.OrderOut;
import pe.lachacrita.dto.OrderDto.PartyOut;
import pe.lachacrita.model.DeliveryType;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.Order;
import pe.lachacrita.model.Review;
import pe.lachacrita.model.User;
import pe.lachacrita.service.OrderActions;
import pe.lachacrita.service.ReviewService;
import pe.lachacrita.support.Phones;
import pe.lachacrita.support.Times;

/**
 * Arma el pedido tal como lo ve cada parte. Reglas de privacidad:
 * el teléfono de la otra parte solo con el pedido confirmado o listo; el punto de recojo exacto
 * solo para el comprador con recojo; el nombre completo del comprador solo para el agricultor.
 */
@Component
public class OrderMapper {

    private final ReviewService reviews;
    private final DisputeDao disputes;

    public OrderMapper(ReviewService reviews, DisputeDao disputes) {
        this.reviews = reviews;
        this.disputes = disputes;
    }

    public static String roleOf(Order order, User user) {
        if (Objects.equals(order.getBuyer().getId(), user.getId())) {
            return BUYER;
        }
        if (Objects.equals(order.getFarm().getUser().getId(), user.getId())) {
            return FARMER;
        }
        return null;
    }

    public OrderOut toOut(Order order, User user) {
        String role = roleOf(order, user);
        boolean contact = OrderActions.CONTACT_STATES.contains(order.getStatus());
        Farm farm = order.getFarm();
        User buyer = order.getBuyer();
        boolean showPin = contact && order.getDeliveryType() == DeliveryType.PICKUP && BUYER.equals(role);

        PartyOut buyerOut = new PartyOut(
                FARMER.equals(role) ? buyer.getFullName() : Phones.shortName(buyer.getFullName()),
                contact || BUYER.equals(role) ? buyer.getPhone() : null,
                FARMER.equals(role) ? reviews.buyerReputation(buyer.getId()) : null);
        FarmPartyOut farmOut = new FarmPartyOut(farm.getName(),
                contact || FARMER.equals(role) ? farm.getUser().getPhone() : null, null,
                farm.getSlug(), farm.getDistrict(), farm.getCoverUrl(),
                showPin ? farm.getLat() : null, showPin ? farm.getLng() : null,
                farm.getMeetupPlace(), farm.getMeetupDay());

        Review mine = order.getReviews().stream()
                .filter(r -> r.getAuthor().getId().equals(user.getId())).findFirst().orElse(null);
        Review theirs = order.getReviews().stream()
                .filter(r -> !r.getAuthor().getId().equals(user.getId())).findFirst().orElse(null);

        List<OrderItemOut> items = order.getItems().stream()
                .map(i -> new OrderItemOut(i.getId(), i.getProductId(), i.getName(), i.getUnit(), i.getImage(),
                        i.getUnitPrice(), i.getQuantity(), i.getSubtotal()))
                .toList();
        List<OrderEventOut> events = order.getEvents().stream()
                .map(e -> new OrderEventOut(e.getStatus(), by(order, e.getActorId()), e.getNote(),
                        Times.iso(e.getCreatedAt())))
                .toList();
        List<DisputeView> disputeViews = disputes.findByOrderIdOrderByIdDesc(order.getId()).stream()
                .map(d -> new DisputeView(d.getId(), d.getReason(), d.getStatus(), d.getResolution(),
                        Times.iso(d.getCreatedAt())))
                .toList();

        return new OrderOut(order.getId(), order.getStatus(), order.getCancelReason(), order.getDeliveryType(),
                order.getAddress(), order.getDesiredDate(), order.getNote(), order.getSubtotal(),
                order.getDeliveryFee(), order.getTotal(), Times.iso(order.getCreatedAt()),
                Times.iso(order.getExpiresAt()), Times.iso(order.getDeliveredAt()), role,
                OrderActions.allowed(order.getStatus(), role), farmOut, buyerOut, items, events,
                reviewView(mine, true), reviewView(theirs, false), reviews.canReview(order, user), disputeViews);
    }

    private static String by(Order order, Long actorId) {
        if (actorId == null) {
            return "system";
        }
        if (actorId.equals(order.getBuyer().getId())) {
            return BUYER;
        }
        return actorId.equals(order.getFarm().getUser().getId()) ? FARMER : "system";
    }

    /** La reseña de la otra parte solo se muestra cuando ya está publicada (calificación a ciegas). */
    private static MyReviewOut reviewView(Review r, boolean mine) {
        if (r == null || (r.isHidden() && !mine)) {
            return null;
        }
        boolean published = r.getPublishedAt() != null && !r.getPublishedAt().isAfter(Instant.now());
        if (!mine && !published) {
            return null;
        }
        return new MyReviewOut(r.getStars(), r.getComment(), published);
    }
}
