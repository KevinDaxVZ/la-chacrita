package pe.lachacrita.dao;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.lachacrita.model.Category;

public interface CategoryDao extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderBySortAsc();

    Optional<Category> findBySlug(String slug);
}
