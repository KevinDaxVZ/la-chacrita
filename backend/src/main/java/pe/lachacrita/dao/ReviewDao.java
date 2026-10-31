package pe.lachacrita.dao;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.lachacrita.model.Review;

public interface ReviewDao extends JpaRepository<Review, Long> {

    /** [farmId, promedio, cantidad] de las reseñas visibles hacia cada chacra. */
    @Query("""
            select r.farmId, avg(r.stars), count(r) from Review r
            where r.farmId in :farmIds and r.direction = pe.lachacrita.model.ReviewDirection.TO_FARM
              and r.publishedAt <= :now and r.hidden = false
            group by r.farmId
            """)
    List<Object[]> farmRatings(Collection<Long> farmIds, Instant now);

    @Query("""
            select avg(r.stars), count(r) from Review r
            where r.targetUserId = :buyerId and r.direction = pe.lachacrita.model.ReviewDirection.TO_BUYER
              and r.publishedAt <= :now and r.hidden = false
            """)
    List<Object[]> buyerRating(Long buyerId, Instant now);

    @Query("""
            select r from Review r
            where r.farmId = :farmId and r.direction = pe.lachacrita.model.ReviewDirection.TO_FARM
              and r.publishedAt <= :now and r.hidden = false
            order by r.createdAt desc
            """)
    List<Review> visibleForFarm(Long farmId, Instant now, Pageable page);

    List<Review> findByOrderIdOrderByIdAsc(Long orderId);

    List<Review> findTop100ByOrderByIdDesc();

    @Query("""
            select f.name, avg(r.stars), count(r) from Review r, Farm f
            where f.id = r.farmId and r.direction = pe.lachacrita.model.ReviewDirection.TO_FARM
              and r.publishedAt <= :now and r.hidden = false
            group by f.id, f.name order by avg(r.stars) desc, count(r) desc
            """)
    List<Object[]> ratingsByFarm(Instant now);
}
