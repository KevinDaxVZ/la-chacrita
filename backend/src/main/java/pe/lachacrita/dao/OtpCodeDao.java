package pe.lachacrita.dao;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import pe.lachacrita.model.OtpCode;

public interface OtpCodeDao extends JpaRepository<OtpCode, Long> {

    long countByPhoneAndCreatedAtAfter(String phone, Instant since);

    Optional<OtpCode> findFirstByPhoneAndUsedAtIsNullOrderByIdDesc(String phone);

    /** Solo vale el último código: invalida los anteriores del mismo celular. */
    @Modifying
    @Query("update OtpCode c set c.usedAt = :now where c.phone = :phone and c.usedAt is null")
    int invalidateActive(String phone, Instant now);
}
