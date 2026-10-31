package pe.lachacrita.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pe.lachacrita.dto.CatalogDto.MyProductOut;
import pe.lachacrita.dto.CatalogDto.ProductIn;
import pe.lachacrita.dto.CatalogDto.ProductUpdate;
import pe.lachacrita.dto.FarmDto.FarmIn;
import pe.lachacrita.dto.FarmDto.FarmSummary;
import pe.lachacrita.dto.FarmDto.FarmUpdate;
import pe.lachacrita.dto.FarmDto.MyFarmOut;
import pe.lachacrita.dto.OrderDto.OrderOut;
import pe.lachacrita.model.User;
import pe.lachacrita.security.CurrentUser;
import pe.lachacrita.service.MyFarmService;
import pe.lachacrita.service.OrderService;
import pe.lachacrita.service.ReportService;

/** La chacra del usuario actual: perfil, productos, pedidos recibidos, resumen y reportes. */
@RestController
@RequestMapping("/farms/me")
public class MyFarmController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final MyFarmService farms;
    private final OrderService orders;
    private final ReportService reports;

    public MyFarmController(MyFarmService farms, OrderService orders, ReportService reports) {
        this.farms = farms;
        this.orders = orders;
        this.reports = reports;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MyFarmOut create(@CurrentUser User user, @Valid @RequestBody FarmIn data) {
        return farms.create(user, data);
    }

    @GetMapping
    public MyFarmOut get(@CurrentUser User user) {
        return farms.get(user);
    }

    @PatchMapping
    public MyFarmOut update(@CurrentUser User user, @Valid @RequestBody FarmUpdate data) {
        return farms.update(user, data);
    }

    @PostMapping("/photo")
    public MyFarmOut photo(@CurrentUser User user, @RequestPart("file") MultipartFile file,
                           @RequestParam(defaultValue = "cover") String kind) {
        return farms.uploadPhoto(user, kind, file);
    }

    @GetMapping("/products")
    public List<MyProductOut> products(@CurrentUser User user) {
        return farms.products(user);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public MyProductOut createProduct(@CurrentUser User user, @Valid @RequestBody ProductIn data) {
        return farms.createProduct(user, data);
    }

    @PatchMapping("/products/{id}")
    public MyProductOut updateProduct(@CurrentUser User user, @PathVariable Long id,
                                      @Valid @RequestBody ProductUpdate data) {
        return farms.updateProduct(user, id, data);
    }

    @PostMapping("/products/{id}/photo")
    public MyProductOut productPhoto(@CurrentUser User user, @PathVariable Long id,
                                     @RequestPart("file") MultipartFile file) {
        return farms.uploadProductPhoto(user, id, file);
    }

    @GetMapping("/orders")
    public List<OrderOut> orders(@CurrentUser User user, @RequestParam(defaultValue = "new") String group) {
        return orders.farmOrders(user, group);
    }

    @GetMapping("/summary")
    public FarmSummary summary(@CurrentUser User user) {
        return farms.summary(user);
    }

    @GetMapping("/reports/ventas.xlsx")
    public ResponseEntity<byte[]> salesReport(@CurrentUser User user) {
        return file(reports.farmReport(farms.require(user)), "ventas-la-chacrita.xlsx", XLSX);
    }

    @GetMapping("/reports/pedidos.csv")
    public ResponseEntity<byte[]> ordersCsv(@CurrentUser User user) {
        return file(reports.farmOrdersCsv(farms.require(user)), "pedidos-la-chacrita.csv",
                MediaType.parseMediaType("text/csv; charset=UTF-8"));
    }

    static ResponseEntity<byte[]> file(byte[] body, String name, MediaType type) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + name + "\"")
                .contentType(type)
                .body(body);
    }
}
