// Servicio: reglas del negocio de los pedidos (crear, confirmar, entregar, cancelar).
package pe.lachacrita.service.impl;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.dao.DisputeDao;
import pe.lachacrita.dao.FarmDao;
import pe.lachacrita.dao.OrderDao;
import pe.lachacrita.dao.OrderEventDao;
import pe.lachacrita.dao.ProductDao;
import pe.lachacrita.dto.OrderDto.DisputeIn;
import pe.lachacrita.dto.OrderDto.OrderIn;
import pe.lachacrita.dto.OrderDto.OrderItemIn;
import pe.lachacrita.dto.OrderDto.OrderOut;
import pe.lachacrita.dto.OrderDto.ReviewIn;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.mapper.OrderMapper;
import pe.lachacrita.model.CancelReason;
import pe.lachacrita.model.DeliveryType;
import pe.lachacrita.model.Dispute;
import pe.lachacrita.model.DisputeStatus;
import pe.lachacrita.model.Farm;
import pe.lachacrita.model.Order;
import pe.lachacrita.model.OrderEvent;
import pe.lachacrita.model.OrderItem;
import pe.lachacrita.model.OrderStatus;
import pe.lachacrita.model.Product;
import pe.lachacrita.model.User;
import pe.lachacrita.service.OrderActions;
import pe.lachacrita.service.OrderActions.Rule;
import pe.lachacrita.service.OrderService;
import pe.lachacrita.service.ReviewService;
import pe.lachacrita.support.Geo;
import pe.lachacrita.support.Money;

/**
 * Pedidos. Los cambios de estado son UPDATE condicionales (WHERE status = el esperado) y el stock se descuenta
 * con UPDATE ... WHERE stock >= cantidad, dentro de una transacción: si algo falla, no queda nada a medias.
 */
@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger audit = LoggerFactory.getLogger("lachacrita.audit");
    private static final String CHANGED = "El pedido cambió de estado. Actualiza la página.";

    private final OrderDao orders;
    private final OrderEventDao events;
    private final ProductDao products;
    private final FarmDao farms;
    private final DisputeDao disputes;
    private final ReviewService reviews;
    private final OrderMapper mapper;
    private final AppProperties props;

    public OrderServiceImpl(OrderDao orders, OrderEventDao events, ProductDao products, FarmDao farms,
                            DisputeDao disputes, ReviewService reviews, OrderMapper mapper, AppProperties props) {
        this.orders = orders;
        this.events = events;
        this.products = products;
        this.farms = farms;
        this.disputes = disputes;
        this.reviews = reviews;
        this.mapper = mapper;
        this.props = props;
    }

    @Override
    @Transactional
    public OrderOut create(User buyer, OrderIn in) {
        Farm farm = farms.findBySlugAndHiddenFalse(in.farm())
                .orElseThrow(() -> ApiException.notFound("Esa chacra no existe"));
        if (farm.getUser().getId().equals(buyer.getId())) {
            throw ApiException.badRequest("No puedes hacerte un pedido a ti mismo");
        }
        // Comprador nuevo (sin entregas): máximo 2 pedidos esperando respuesta
        if (orders.countByBuyerIdAndStatus(buyer.getId(), OrderStatus.DELIVERED) == 0
                && orders.countByBuyerIdAndStatus(buyer.getId(), OrderStatus.PENDING) >= props.newBuyerMaxPending()) {
            throw ApiException.tooMany(
                    "Tienes pedidos esperando respuesta. Espera a que te confirmen uno para pedir más.");
        }
        DeliveryType type = in.deliveryType();
        if (!farm.offers(type)) {
            throw ApiException.badRequest("Esta chacra no ofrece esa forma de entrega");
        }
        if (type == DeliveryType.DELIVERY) {
            if (StringUtils.isBlank(in.address())) {
                throw ApiException.badRequest("Escribe la dirección de entrega");
            }
            if (in.lat() != null && in.lng() != null
                    && Geo.distanceKm(farm.getLat(), farm.getLng(), in.lat(), in.lng()) > farm.getDeliveryRadiusKm()) {
                throw ApiException.badRequest("Esta chacra entrega hasta " + farm.getDeliveryRadiusKm()
                        + " km. Elige recojo o punto de encuentro.");
            }
        }
        List<Long> ids = in.items().stream().map(OrderItemIn::productId).toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw ApiException.badRequest("Hay productos repetidos en el pedido");
        }
        Map<Long, Product> byId = products.findAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        Instant now = Instant.now();
        Order order = new Order(buyer, farm, type);
        order.setAddress(type == DeliveryType.DELIVERY ? in.address().strip() : null);
        order.setLat(in.lat());
        order.setLng(in.lng());
        order.setDesiredDate(in.desiredDate());
        order.setNote(StringUtils.defaultString(in.note()).strip());
        order.setExpiresAt(now.plus(Duration.ofHours(props.orderPendingHours())));

        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderItemIn item : in.items()) {
            Product p = byId.get(item.productId());
            if (p == null || !p.getFarm().getId().equals(farm.getId()) || !p.isActive() || p.isHidden()) {
                throw ApiException.badRequest("Uno de los productos ya no está disponible");
            }
            BigDecimal q = item.quantity();
            String unit = p.getUnit().json();
            if (q.compareTo(p.getMinQty()) < 0) {
                throw ApiException.badRequest(p.getName() + ": el mínimo es " + Money.plain(p.getMinQty()) + " " + unit);
            }
            if (!Money.isMultiple(q, p.getStep())) {
                String step = Money.plain(p.getStep());
                throw ApiException.badRequest(p.getName() + ": se vende de " + step + " en " + step + " " + unit);
            }
            if (q.compareTo(p.getStock()) > 0) {
                throw ApiException.badRequest(p.getName() + ": solo quedan " + Money.plain(p.getStock()) + " " + unit);
            }
            BigDecimal line = Money.cents(p.getPrice().multiply(q));
            subtotal = subtotal.add(line);
            order.addItem(new OrderItem(p, q, line));
        }
        if (farm.getMinOrder() != null && subtotal.compareTo(farm.getMinOrder()) < 0) {
            throw ApiException.badRequest("El pedido mínimo de esta chacra es S/ " + Money.cents(farm.getMinOrder()));
        }
        BigDecimal fee = type == DeliveryType.DELIVERY ? farm.getDeliveryFee() : BigDecimal.ZERO;
        order.setSubtotal(subtotal);
        order.setDeliveryFee(fee);
        order.setTotal(subtotal.add(fee));
        order.addEvent(new OrderEvent(OrderStatus.PENDING, buyer.getId(), "", now));
        Order saved = orders.save(order);
        audit.info("PEDIDO #{} creado comprador={} chacra={} total={}", saved.getId(), buyer.getId(),
                farm.getSlug(), saved.getTotal());
        return mapper.toOut(saved, buyer);
    }

    @Override
    @Transactional
    public List<OrderOut> myOrders(User buyer) {
        expireDue(null, buyer.getId(), null);
        return orders.findByBuyerIdOrderByIdDesc(buyer.getId(), PageRequest.of(0, 50)).stream()
                .map(o -> mapper.toOut(o, buyer)).toList();
    }

    @Override
    @Transactional
    public List<OrderOut> farmOrders(User farmer, String group) {
        Farm farm = farms.findByUserId(farmer.getId())
                .orElseThrow(() -> ApiException.notFound("Todavía no creaste tu chacra"));
        expireDue(null, null, farm.getId());
        List<OrderStatus> states = switch (StringUtils.defaultIfBlank(group, "new")) {
            case "active" -> List.of(OrderStatus.CONFIRMED, OrderStatus.READY);
            case "done" -> List.of(OrderStatus.DELIVERED, OrderStatus.CANCELLED);
            default -> List.of(OrderStatus.PENDING);
        };
        Sort sort = "done".equals(group) ? Sort.by(Sort.Direction.DESC, "id") : Sort.by("id");
        return orders.findByFarmIdAndStatusIn(farm.getId(), states, PageRequest.of(0, 50, sort)).stream()
                .map(o -> mapper.toOut(o, farmer)).toList();
    }

    @Override
    @Transactional
    public OrderOut get(Long orderId, User user) {
        return mapper.toOut(load(orderId, user), user);
    }

    @Override
    @Transactional
    public OrderOut act(Long orderId, User user, String action, Map<Long, BigDecimal> quantities) {
        Order order = load(orderId, user);
        Rule rule = OrderActions.rule(action).orElseThrow(() -> ApiException.notFound("Acción desconocida"));
        if (!rule.who().equals(OrderMapper.roleOf(order, user))) {
            throw ApiException.forbidden("No puedes hacer esto con este pedido");
        }
        OrderStatus previous = order.getStatus();
        if (!rule.from().contains(previous)) {
            throw ApiException.conflict(CHANGED);
        }
        boolean confirm = "confirm".equals(action);
        if (confirm && quantities != null && !quantities.isEmpty()) {
            lowerQuantities(order, quantities);
        }
        // Copia antes del UPDATE: la consulta limpia el contexto de persistencia
        Map<Long, BigDecimal> moves = new LinkedHashMap<>();
        order.getItems().forEach(i -> moves.merge(i.getProductId(), i.getQuantity(), BigDecimal::add));

        Instant now = Instant.now();
        Instant deliveredAt = rule.to() == OrderStatus.DELIVERED ? now : null;
        if (orders.transition(orderId, previous, rule.to(), rule.reason(), deliveredAt, now) == 0) {
            throw ApiException.conflict(CHANGED);
        }
        if (confirm) {
            moves.forEach((productId, qty) -> {
                if (products.takeStock(productId, qty) == 0) {
                    // La excepción revierte toda la transacción, también el cambio de estado
                    throw ApiException.conflict(
                            "Ya no tienes stock suficiente para este pedido. Actualiza tu stock o recházalo.");
                }
            });
        }
        if (rule.to() == OrderStatus.CANCELLED && OrderActions.STOCK_TAKEN.contains(previous)) {
            moves.forEach(products::returnStock);
        }
        OrderEvent event = new OrderEvent(rule.to(), user.getId(), "", now);
        event.setOrder(orders.getReferenceById(orderId));
        events.save(event);
        audit.info("PEDIDO #{} {} → {} por usuario={}", orderId, previous, rule.to(), user.getId());
        return mapper.toOut(orders.findById(orderId).orElseThrow(), user);
    }

    @Override
    @Transactional
    public OrderOut review(Long orderId, User user, ReviewIn in) {
        Order order = load(orderId, user);
        reviews.create(order, user, in.stars(), in.comment());
        return mapper.toOut(order, user);
    }

    @Override
    @Transactional
    public OrderOut openDispute(Long orderId, User user, DisputeIn in) {
        Order order = load(orderId, user);
        boolean alreadyOpen = disputes.findByOrderIdOrderByIdDesc(orderId).stream()
                .anyMatch(d -> d.getStatus() == DisputeStatus.OPEN && d.getAuthor().getId().equals(user.getId()));
        if (alreadyOpen) {
            throw ApiException.conflict("Ya enviaste un reclamo sobre este pedido. Lo estamos revisando.");
        }
        disputes.save(new Dispute(order, user, in.reason().strip(), Instant.now()));
        audit.info("RECLAMO pedido #{} por usuario={}", orderId, user.getId());
        return mapper.toOut(order, user);
    }

    @Override
    @Transactional
    public int expireDue(Long orderId, Long buyerId, Long farmId) {
        Instant now = Instant.now();
        int expired = 0;
        for (Long id : orders.findExpiredIds(now, orderId, buyerId, farmId)) {
            if (orders.transition(id, OrderStatus.PENDING, OrderStatus.CANCELLED, CancelReason.EXPIRED, null, now) > 0) {
                OrderEvent event = new OrderEvent(OrderStatus.CANCELLED, null, "Venció sin respuesta del agricultor", now);
                event.setOrder(orders.getReferenceById(id));
                events.save(event);
                expired++;
            }
        }
        return expired;
    }

    /** Vence lo pendiente y devuelve el pedido; 404 también si es ajeno (no se revela que existe). */
    private Order load(Long orderId, User user) {
        expireDue(orderId, null, null);
        Order order = orders.findById(orderId).orElse(null);
        if (order == null || OrderMapper.roleOf(order, user) == null) {
            throw ApiException.notFound("Pedido no encontrado");
        }
        return order;
    }

    /** Al confirmar, el agricultor puede bajar cantidades (nunca subirlas). */
    private static void lowerQuantities(Order order, Map<Long, BigDecimal> quantities) {
        for (OrderItem item : order.getItems()) {
            BigDecimal q = quantities.get(item.getId());
            if (q == null) {
                continue;
            }
            if (q.signum() <= 0 || q.compareTo(item.getQuantity()) > 0) {
                throw ApiException.badRequest("Solo puedes bajar la cantidad al confirmar");
            }
            item.setQuantity(q);
            item.setSubtotal(Money.cents(item.getUnitPrice().multiply(q)));
        }
        BigDecimal subtotal = order.getItems().stream().map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setSubtotal(subtotal);
        order.setTotal(subtotal.add(Objects.requireNonNullElse(order.getDeliveryFee(), BigDecimal.ZERO)));
    }
}
