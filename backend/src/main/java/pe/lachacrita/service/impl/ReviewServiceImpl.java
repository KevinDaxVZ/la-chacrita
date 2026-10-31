package pe.lachacrita.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.dao.OrderDao;
import pe.lachacrita.dao.ReviewDao;
import pe.lachacrita.dto.CatalogDto.Rating;
import pe.lachacrita.dto.OrderDto.Reputation;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.model.CancelReason;
import pe.lachacrita.model.Order;
import pe.lachacrita.model.OrderStatus;
import pe.lachacrita.model.Review;
import pe.lachacrita.model.ReviewDirection;
import pe.lachacrita.model.User;
import pe.lachacrita.service.ReviewService;

@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewDao reviews;
    private final OrderDao orders;
    private final AppProperties props;

    public ReviewServiceImpl(ReviewDao reviews, OrderDao orders, AppProperties props) {
        this.reviews = reviews;
        this.orders = orders;
        this.props = props;
    }

    @Override
    public Map<Long, Rating> farmRatings(Collection<Long> farmIds) {
        Map<Long, Rating> out = new HashMap<>();
        farmIds.forEach(id -> out.put(id, Rating.NONE));
        if (farmIds.isEmpty()) {
            return out;
        }
        for (Object[] row : reviews.farmRatings(farmIds, Instant.now())) {
            out.put((Long) row[0], new Rating(round1(row[1]), ((Number) row[2]).longValue()));
        }
        return out;
    }

    @Override
    public Reputation buyerReputation(Long buyerId) {
        List<Object[]> rows = reviews.buyerRating(buyerId, Instant.now());
        Object[] row = rows.isEmpty() ? new Object[] {null, 0L} : rows.get(0);
        long delivered = orders.countByBuyerIdAndStatus(buyerId, OrderStatus.DELIVERED);
        long noShows = orders.countByBuyerIdAndCancelReason(buyerId, CancelReason.NO_SHOW);
        return new Reputation(round1(row[0]), ((Number) row[1]).longValue(), delivered, noShows);
    }

    @Override
    public boolean canReview(Order order, User user) {
        if (order.getStatus() != OrderStatus.DELIVERED || order.getDeliveredAt() == null) {
            return false;
        }
        if (order.getDeliveredAt().plus(Duration.ofDays(props.reviewDays())).isBefore(Instant.now())) {
            return false;
        }
        return order.getReviews().stream().noneMatch(r -> r.getAuthor().getId().equals(user.getId()));
    }

    /**
     * A ciegas: si la otra parte ya calificó, ambas reseñas se publican ahora;
     * si no, esta se publica sola cuando se cumpla el plazo (entrega + 7 días).
     */
    @Override
    public Review create(Order order, User author, int stars, String comment) {
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw ApiException.conflict("Solo puedes calificar un pedido entregado");
        }
        if (!canReview(order, author)) {
            throw ApiException.conflict("Ya calificaste este pedido o pasó el plazo para hacerlo");
        }
        boolean isBuyer = order.getBuyer().getId().equals(author.getId());
        Review review = new Review(order, author, isBuyer ? ReviewDirection.TO_FARM : ReviewDirection.TO_BUYER,
                stars, comment == null ? "" : comment.strip());
        review.setFarmId(order.getFarm().getId());
        review.setTargetUserId(isBuyer ? order.getFarm().getUser().getId() : order.getBuyer().getId());
        Instant now = Instant.now();
        review.setCreatedAt(now);
        Review other = order.getReviews().stream().filter(r -> !r.getAuthor().getId().equals(author.getId()))
                .findFirst().orElse(null);
        if (other != null) {
            review.setPublishedAt(now);
            if (other.getPublishedAt().isAfter(now)) {
                other.setPublishedAt(now);
            }
        } else {
            review.setPublishedAt(order.getDeliveredAt().plus(Duration.ofDays(props.reviewBlindDays())));
        }
        Review saved = reviews.save(review);
        order.getReviews().add(saved);
        return saved;
    }

    private static Double round1(Object avg) {
        if (avg == null) {
            return null;
        }
        return BigDecimal.valueOf(((Number) avg).doubleValue()).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
