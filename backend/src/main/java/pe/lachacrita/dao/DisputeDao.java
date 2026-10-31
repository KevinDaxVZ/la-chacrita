package pe.lachacrita.dao;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.lachacrita.model.Dispute;

public interface DisputeDao extends JpaRepository<Dispute, Long> {

    List<Dispute> findByOrderIdOrderByIdDesc(Long orderId);

    List<Dispute> findTop100ByOrderByStatusAscIdDesc();
}
