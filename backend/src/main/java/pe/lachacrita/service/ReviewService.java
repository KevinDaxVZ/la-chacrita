package pe.lachacrita.service;

import java.util.Collection;
import java.util.Map;
import pe.lachacrita.dto.CatalogDto.Rating;
import pe.lachacrita.dto.OrderDto.Reputation;
import pe.lachacrita.model.Order;
import pe.lachacrita.model.Review;
import pe.lachacrita.model.User;

/** Calificaciones a ciegas: nadie ve la nota del otro hasta que ambos califican o pasa el plazo. */
public interface ReviewService {

    Map<Long, Rating> farmRatings(Collection<Long> farmIds);

    Reputation buyerReputation(Long buyerId);

    boolean canReview(Order order, User user);

    Review create(Order order, User author, int stars, String comment);
}
