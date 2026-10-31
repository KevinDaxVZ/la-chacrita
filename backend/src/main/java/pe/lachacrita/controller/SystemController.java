package pe.lachacrita.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.lachacrita.service.impl.DevOutboxSmsSender;
import pe.lachacrita.service.impl.DevOutboxSmsSender.OutboxMessage;

@RestController
public class SystemController {

    private final DevOutboxSmsSender outbox;

    public SystemController(DevOutboxSmsSender outbox) {
        this.outbox = outbox;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    /** SMS que se habrían enviado (códigos de ingreso). Solo para desarrollo, sin proveedor real. */
    @GetMapping("/dev/outbox")
    public List<OutboxMessage> devOutbox() {
        return outbox.recent();
    }
}
