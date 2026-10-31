package pe.lachacrita.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import pe.lachacrita.dto.OrderDto.DisputeIn;
import pe.lachacrita.dto.OrderDto.OrderIn;
import pe.lachacrita.dto.OrderDto.OrderOut;
import pe.lachacrita.dto.OrderDto.ReviewIn;
import pe.lachacrita.model.User;

/** Pedidos: creación, cambios de estado con stock atómico, calificaciones y reclamos. */
public interface OrderService {

    OrderOut create(User buyer, OrderIn data);

    List<OrderOut> myOrders(User buyer);

    List<OrderOut> farmOrders(User farmer, String group);

    OrderOut get(Long orderId, User user);

    OrderOut act(Long orderId, User user, String action, Map<Long, BigDecimal> quantities);

    OrderOut review(Long orderId, User user, ReviewIn data);

    OrderOut openDispute(Long orderId, User user, DisputeIn data);

    /** Cancela los pendientes vencidos (nadie respondió a tiempo). Devuelve cuántos. */
    int expireDue(Long orderId, Long buyerId, Long farmId);
}
