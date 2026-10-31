package pe.lachacrita.dao;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.lachacrita.model.UserToken;

public interface UserTokenDao extends JpaRepository<UserToken, Long> {

    Optional<UserToken> findByTokenHashAndPurpose(String tokenHash, String purpose);
}
