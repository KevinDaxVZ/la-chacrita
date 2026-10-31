package pe.lachacrita.dao;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.lachacrita.model.Farm;

public interface FarmDao extends JpaRepository<Farm, Long> {

    Optional<Farm> findBySlugAndHiddenFalse(String slug);

    Optional<Farm> findByUserId(Long userId);

    boolean existsBySlug(String slug);

    boolean existsByUserId(Long userId);

    List<Farm> findTop100ByOrderByIdDesc();

    /** Chacras visibles con al menos un producto disponible (de la categoría, si se indica). */
    @Query("""
            select f from Farm f where f.hidden = false and f.id in (
              select p.farm.id from Product p
              where p.active = true and p.hidden = false and p.stock > 0
                and (:category is null or p.base.category.slug = :category))
            """)
    List<Farm> findWithAvailableProducts(String category);
}
