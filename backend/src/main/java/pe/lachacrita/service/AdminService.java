package pe.lachacrita.service;

import java.util.List;
import java.util.Map;
import pe.lachacrita.dto.OrderDto.DisputeOut;
import pe.lachacrita.model.User;

/** Moderación: ocultar lo que incumple normas, verificar chacras y resolver reclamos. */
public interface AdminService {

    List<Map<String, Object>> reviews();

    List<Map<String, Object>> products();

    List<Map<String, Object>> farms();

    List<DisputeOut> disputes();

    Map<String, Object> flag(String kind, Long id, String field, boolean value, User admin);

    DisputeOut resolve(Long disputeId, String resolution, User admin);
}
