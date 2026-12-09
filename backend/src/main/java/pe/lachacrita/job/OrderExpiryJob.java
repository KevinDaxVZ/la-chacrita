package pe.lachacrita.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pe.lachacrita.service.OrderService;

/**
 * Tarea programada (cron): cada hora cancela los pedidos que nadie respondió en 24 h.
 * También corre al arrancar: el monitoreo (métrica chacrita_pedidos_vencidos_sin_procesar) mostró que si el
 * servidor estuvo apagado, los pedidos vencidos esperaban hasta la siguiente hora en punto.
 */
@Component
public class OrderExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(OrderExpiryJob.class);

    private final OrderService orders;

    public OrderExpiryJob(OrderService orders) {
        this.orders = orders;
    }

    @Scheduled(cron = "0 0 * * * *")
    @EventListener(ApplicationReadyEvent.class)
    public void expirePendingOrders() {
        int expired = orders.expireDue(null, null, null);
        if (expired > 0) {
            log.info("Pedidos vencidos cancelados: {}", expired);
        }
    }
}
