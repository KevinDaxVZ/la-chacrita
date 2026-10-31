// Estados del pedido en una tabla inmutable de Guava (SOLID: abierto/cerrado).
package pe.lachacrita.service;

import static pe.lachacrita.model.OrderStatus.CANCELLED;
import static pe.lachacrita.model.OrderStatus.CONFIRMED;
import static pe.lachacrita.model.OrderStatus.DELIVERED;
import static pe.lachacrita.model.OrderStatus.PENDING;
import static pe.lachacrita.model.OrderStatus.READY;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import pe.lachacrita.model.CancelReason;
import pe.lachacrita.model.OrderStatus;

/**
 * Máquina de estados del pedido como tabla (Guava ImmutableMap): quién puede hacer cada acción,
 * desde qué estados y a qué estado lleva. Agregar una acción no obliga a tocar el servicio (abierto/cerrado).
 */
public final class OrderActions {

    public static final String BUYER = "buyer";
    public static final String FARMER = "farmer";

    public record Rule(String who, Set<OrderStatus> from, OrderStatus to, CancelReason reason) {
    }

    private static final ImmutableMap<String, Rule> RULES = ImmutableMap.<String, Rule>builder()
            .put("confirm", new Rule(FARMER, ImmutableSet.of(PENDING), CONFIRMED, null))
            .put("reject", new Rule(FARMER, ImmutableSet.of(PENDING), CANCELLED, CancelReason.REJECTED))
            .put("ready", new Rule(FARMER, ImmutableSet.of(CONFIRMED), READY, null))
            .put("deliver", new Rule(FARMER, ImmutableSet.of(CONFIRMED, READY), DELIVERED, null))
            .put("no-show", new Rule(FARMER, ImmutableSet.of(READY), CANCELLED, CancelReason.NO_SHOW))
            .put("farmer-cancel", new Rule(FARMER, ImmutableSet.of(CONFIRMED, READY), CANCELLED, CancelReason.FARMER))
            .put("cancel", new Rule(BUYER, ImmutableSet.of(PENDING), CANCELLED, CancelReason.BUYER))
            .build();

    /** Al salir de estos estados hacia cancelado, el stock ya descontado vuelve. */
    public static final Set<OrderStatus> STOCK_TAKEN = ImmutableSet.of(CONFIRMED, READY);

    /** Estados en los que las partes ven el teléfono de la otra para coordinar. */
    public static final Set<OrderStatus> CONTACT_STATES = ImmutableSet.of(CONFIRMED, READY);

    private OrderActions() {
    }

    public static Optional<Rule> rule(String action) {
        return Optional.ofNullable(RULES.get(action));
    }

    /** Lo que esa persona puede hacer ahora con el pedido (el frontend muestra solo esos botones). */
    public static List<String> allowed(OrderStatus status, String role) {
        return RULES.entrySet().stream()
                .filter(e -> e.getValue().who().equals(role) && e.getValue().from().contains(status))
                .map(java.util.Map.Entry::getKey)
                .toList();
    }
}
