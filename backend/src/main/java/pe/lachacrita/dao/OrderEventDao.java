package pe.lachacrita.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.lachacrita.model.OrderEvent;

public interface OrderEventDao extends JpaRepository<OrderEvent, Long> {
}
