package pe.lachacrita.dao;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.lachacrita.model.User;

/** DAO de usuarios. Spring Data JPA genera la implementación en tiempo de arranque. */
public interface UserDao extends JpaRepository<User, Long> {

    Optional<User> findByPhone(String phone);
}
