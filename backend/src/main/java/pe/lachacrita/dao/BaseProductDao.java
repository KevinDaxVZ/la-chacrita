package pe.lachacrita.dao;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.lachacrita.model.BaseProduct;

public interface BaseProductDao extends JpaRepository<BaseProduct, Long> {

    @Query("select b from BaseProduct b order by b.category.sort, b.name")
    List<BaseProduct> findAllSorted();

    Optional<BaseProduct> findBySlug(String slug);
}
