package pe.lachacrita.service.impl;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.lachacrita.dao.DisputeDao;
import pe.lachacrita.dao.FarmDao;
import pe.lachacrita.dao.ProductDao;
import pe.lachacrita.dao.ReviewDao;
import pe.lachacrita.dto.OrderDto.DisputeOut;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.model.Dispute;
import pe.lachacrita.model.DisputeStatus;
import pe.lachacrita.model.Order;
import pe.lachacrita.model.User;
import pe.lachacrita.service.AdminService;
import pe.lachacrita.support.Times;

@Service
public class AdminServiceImpl implements AdminService {

    private static final Logger audit = LoggerFactory.getLogger("lachacrita.audit");

    private final ReviewDao reviews;
    private final ProductDao products;
    private final FarmDao farms;
    private final DisputeDao disputes;

    public AdminServiceImpl(ReviewDao reviews, ProductDao products, FarmDao farms, DisputeDao disputes) {
        this.reviews = reviews;
        this.products = products;
        this.farms = farms;
        this.disputes = disputes;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> reviews() {
        return reviews.findTop100ByOrderByIdDesc().stream().map(r -> row(
                "id", r.getId(), "order_id", r.getOrder().getId(), "farm_id", r.getFarmId(),
                "direction", r.getDirection().json(), "author", r.getAuthor().getFullName(), "stars", r.getStars(),
                "comment", r.getComment(), "hidden", r.isHidden(), "created_at", Times.iso(r.getCreatedAt())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> products() {
        return products.findTop100ByOrderByIdDesc().stream().map(p -> row(
                "id", p.getId(), "name", p.getName(), "farm", p.getFarm().getName(), "farm_slug", p.getFarm().getSlug(),
                "price", p.getPrice().doubleValue(), "unit", p.getUnit().json(), "image", p.getImage(),
                "hidden", p.isHidden(), "is_active", p.isActive()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> farms() {
        return farms.findTop100ByOrderByIdDesc().stream().map(f -> row(
                "id", f.getId(), "slug", f.getSlug(), "name", f.getName(), "owner", f.getUser().getFullName(),
                "phone", f.getUser().getPhone(), "district", f.getDistrict(), "verified", f.isVerified(),
                "hidden", f.isHidden()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DisputeOut> disputes() {
        return disputes.findTop100ByOrderByStatusAscIdDesc().stream().map(AdminServiceImpl::disputeOut).toList();
    }

    @Override
    @Transactional
    public Map<String, Object> flag(String kind, Long id, String field, boolean value, User admin) {
        switch (kind + "." + field) {
            case "reviews.hidden" -> reviews.findById(id).orElseThrow(AdminServiceImpl::missing).setHidden(value);
            case "products.hidden" -> products.findById(id).orElseThrow(AdminServiceImpl::missing).setHidden(value);
            case "farms.hidden" -> farms.findById(id).orElseThrow(AdminServiceImpl::missing).setHidden(value);
            case "farms.verified" -> farms.findById(id).orElseThrow(AdminServiceImpl::missing).setVerified(value);
            default -> throw ApiException.notFound("Not Found");
        }
        audit.info("ADMIN usuario={} {} #{} {}={}", admin.getId(), kind, id, field, value);
        return row("id", id, field, value);
    }

    @Override
    @Transactional
    public DisputeOut resolve(Long disputeId, String resolution, User admin) {
        Dispute d = disputes.findById(disputeId).orElseThrow(AdminServiceImpl::missing);
        d.setStatus(DisputeStatus.RESOLVED);
        d.setResolution(resolution.strip());
        d.setResolvedAt(Instant.now());
        audit.info("ADMIN usuario={} resolvió el reclamo #{} del pedido #{}", admin.getId(), d.getId(),
                d.getOrder().getId());
        return disputeOut(d);
    }

    private static DisputeOut disputeOut(Dispute d) {
        Order o = d.getOrder();
        String role = d.getAuthor().getId().equals(o.getBuyer().getId()) ? "buyer" : "farmer";
        return new DisputeOut(d.getId(), o.getId(), o.getStatus().json(), o.getTotal(), o.getFarm().getName(),
                o.getBuyer().getFullName(), d.getAuthor().getFullName(), role, d.getReason(), d.getStatus(),
                d.getResolution(), Times.iso(d.getCreatedAt()), Times.iso(d.getResolvedAt()));
    }

    private static ApiException missing() {
        return ApiException.notFound("No encontrado");
    }

    /** Mapa ordenado a partir de pares clave/valor (los valores pueden ser null). */
    private static Map<String, Object> row(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
