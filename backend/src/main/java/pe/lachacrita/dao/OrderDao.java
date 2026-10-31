package pe.lachacrita.dao;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import pe.lachacrita.model.CancelReason;
import pe.lachacrita.model.Order;
import pe.lachacrita.model.OrderStatus;

public interface OrderDao extends JpaRepository<Order, Long> {

    long countByBuyerIdAndStatus(Long buyerId, OrderStatus status);

    long countByBuyerIdAndCancelReason(Long buyerId, CancelReason reason);

    List<Order> findByBuyerIdOrderByIdDesc(Long buyerId, Pageable page);

    List<Order> findByFarmIdAndStatusIn(Long farmId, Collection<OrderStatus> states, Pageable page);

    /** Pendientes vencidos (opcionalmente de un pedido, comprador o chacra). */
    @Query("""
            select o.id from Order o where o.status = pe.lachacrita.model.OrderStatus.PENDING
              and o.expiresAt < :now
              and (:orderId is null or o.id = :orderId)
              and (:buyerId is null or o.buyer.id = :buyerId)
              and (:farmId is null or o.farm.id = :farmId)
            """)
    List<Long> findExpiredIds(Instant now, Long orderId, Long buyerId, Long farmId);

    /**
     * Cambio de estado condicional: solo si el pedido sigue en el estado esperado.
     * Si otra persona lo cambió antes, devuelve 0 y el servicio responde 409.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Order o set o.status = :to, o.cancelReason = :reason,
              o.deliveredAt = :deliveredAt, o.updatedAt = :now
            where o.id = :id and o.status = :from
            """)
    int transition(Long id, OrderStatus from, OrderStatus to, CancelReason reason, Instant deliveredAt, Instant now);

    @Query("""
            select coalesce(sum(o.total), 0), count(o) from Order o
            where o.farm.id = :farmId and o.status = pe.lachacrita.model.OrderStatus.DELIVERED
              and o.deliveredAt >= :since
            """)
    List<Object[]> salesSince(Long farmId, Instant since);

    @Query("select o.status, count(o) from Order o where o.farm.id = :farmId group by o.status")
    List<Object[]> countByStatus(Long farmId);

    // ===== Reportes (Apache POI) =====

    @Query("""
            select f.name, f.district, count(o), coalesce(sum(o.total), 0) from Order o join o.farm f
            where o.status = pe.lachacrita.model.OrderStatus.DELIVERED
            group by f.id, f.name, f.district order by coalesce(sum(o.total), 0) desc
            """)
    List<Object[]> salesByFarm();

    @Query("select o.status, count(o), coalesce(sum(o.total), 0) from Order o group by o.status")
    List<Object[]> totalsByStatus();

    @Query("""
            select i.name, count(distinct o.id), sum(i.quantity), sum(i.subtotal) from OrderItem i join i.order o
            where o.status = pe.lachacrita.model.OrderStatus.DELIVERED and (:farmId is null or o.farm.id = :farmId)
            group by i.name order by count(distinct o.id) desc, sum(i.subtotal) desc
            """)
    List<Object[]> topProducts(Long farmId);

    List<Order> findByFarmIdOrderByIdDesc(Long farmId);
}
