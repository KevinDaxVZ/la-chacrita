// DAO: acceso a la tabla products con Spring Data JPA.
package pe.lachacrita.dao;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import pe.lachacrita.model.Product;

public interface ProductDao extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findByIdAndFarmId(Long id, Long farmId);

    List<Product> findByFarmIdOrderByActiveDescIdDesc(Long farmId);

    List<Product> findTop100ByOrderByIdDesc();

    long countByFarmId(Long farmId);

    long countByFarmIdAndActiveTrue(Long farmId);

    @Query("""
            select p from Product p
            where p.farm.id in :farmIds and p.active = true and p.hidden = false and p.stock > 0
            order by p.id
            """)
    List<Product> findAvailableByFarmIds(Collection<Long> farmIds);

    /** Productos del perfil público: los agotados al final. */
    @Query("""
            select p from Product p
            where p.farm.id = :farmId and p.active = true and p.hidden = false
            order by case when p.stock <= 0 then 1 else 0 end, p.id
            """)
    List<Product> findListedByFarmId(Long farmId);

    /**
     * Descuenta stock de forma atómica: solo si alcanza. Devuelve 0 si no alcanzó,
     * así dos confirmaciones simultáneas nunca dejan stock negativo.
     */
    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.stock = p.stock - :qty where p.id = :id and p.stock >= :qty")
    int takeStock(Long id, BigDecimal qty);

    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.stock = p.stock + :qty where p.id = :id")
    int returnStock(Long id, BigDecimal qty);
}
