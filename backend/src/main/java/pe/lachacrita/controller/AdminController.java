package pe.lachacrita.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.lachacrita.dto.OrderDto.DisputeOut;
import pe.lachacrita.dto.OrderDto.ResolveIn;
import pe.lachacrita.model.User;
import pe.lachacrita.security.CurrentUser;
import pe.lachacrita.service.AdminService;
import pe.lachacrita.service.ReportService;

/** Moderación y reportes. Spring Security exige el rol ADMIN para todo /admin/**. */
@RestController
@RequestMapping("/admin")
public class AdminController {

    public record Flag(@NotNull Boolean value) {
    }

    private final AdminService admin;
    private final ReportService reports;

    public AdminController(AdminService admin, ReportService reports) {
        this.admin = admin;
        this.reports = reports;
    }

    @GetMapping("/reviews")
    public List<Map<String, Object>> reviews() {
        return admin.reviews();
    }

    @GetMapping("/products")
    public List<Map<String, Object>> products() {
        return admin.products();
    }

    @GetMapping("/farms")
    public List<Map<String, Object>> farms() {
        return admin.farms();
    }

    @GetMapping("/disputes")
    public List<DisputeOut> disputes() {
        return admin.disputes();
    }

    /** kind: reviews | products | farms; field: hidden | verified. */
    @PostMapping("/{kind}/{id}/{field}")
    public Map<String, Object> flag(@CurrentUser User user, @PathVariable String kind, @PathVariable Long id,
                                    @PathVariable String field, @Valid @RequestBody Flag data) {
        return admin.flag(kind, id, field, data.value(), user);
    }

    @PostMapping("/disputes/{id}/resolve")
    public DisputeOut resolve(@CurrentUser User user, @PathVariable Long id, @Valid @RequestBody ResolveIn data) {
        return admin.resolve(id, data.resolution(), user);
    }

    @GetMapping("/reports/general.xlsx")
    public ResponseEntity<byte[]> report() {
        return MyFarmController.file(reports.generalReport(), "reporte-general-la-chacrita.xlsx",
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }
}
