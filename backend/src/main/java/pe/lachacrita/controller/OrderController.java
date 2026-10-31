// Controlador (C de MVC): recibe las peticiones de pedidos y delega al servicio.
package pe.lachacrita.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.lachacrita.dto.OrderDto.ConfirmIn;
import pe.lachacrita.dto.OrderDto.DisputeIn;
import pe.lachacrita.dto.OrderDto.OrderIn;
import pe.lachacrita.dto.OrderDto.OrderOut;
import pe.lachacrita.dto.OrderDto.ReviewIn;
import pe.lachacrita.model.User;
import pe.lachacrita.security.CurrentUser;
import pe.lachacrita.service.OrderService;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderOut create(@CurrentUser User user, @Valid @RequestBody OrderIn data) {
        return orders.create(user, data);
    }

    /** Pedidos que hice como comprador (los recibidos como agricultor están en /farms/me/orders). */
    @GetMapping
    public List<OrderOut> mine(@CurrentUser User user) {
        return orders.myOrders(user);
    }

    @GetMapping("/{id}")
    public OrderOut detail(@CurrentUser User user, @PathVariable Long id) {
        return orders.get(id, user);
    }

    @PostMapping("/{id}/review")
    public OrderOut review(@CurrentUser User user, @PathVariable Long id, @Valid @RequestBody ReviewIn data) {
        return orders.review(id, user, data);
    }

    @PostMapping("/{id}/dispute")
    public OrderOut dispute(@CurrentUser User user, @PathVariable Long id, @Valid @RequestBody DisputeIn data) {
        return orders.openDispute(id, user, data);
    }

    /** confirm, reject, ready, deliver, no-show, farmer-cancel o cancel. */
    @PostMapping("/{id}/{action}")
    public OrderOut act(@CurrentUser User user, @PathVariable Long id, @PathVariable String action,
                        @RequestBody(required = false) ConfirmIn data) {
        return orders.act(id, user, action, data == null ? null : data.quantities());
    }
}
