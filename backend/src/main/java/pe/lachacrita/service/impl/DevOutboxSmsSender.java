package pe.lachacrita.service.impl;

import com.google.common.collect.EvictingQueue;
import com.google.common.collect.Lists;
import java.time.Instant;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.lachacrita.service.SmsSender;
import pe.lachacrita.support.Times;

/**
 * SMS de desarrollo: no envía nada, guarda los últimos 50 mensajes (Guava EvictingQueue)
 * para verlos en /dev/mensajes del frontend.
 */
@Service
public class DevOutboxSmsSender implements SmsSender {

    public record OutboxMessage(String to, String text, String code, String sentAt) {
    }

    private static final Logger log = LoggerFactory.getLogger(DevOutboxSmsSender.class);
    private static final Pattern CODE = Pattern.compile("\\b\\d{6}\\b");

    private final EvictingQueue<OutboxMessage> outbox = EvictingQueue.create(50);

    @Override
    public synchronized void send(String phone, String text) {
        Matcher m = CODE.matcher(text);
        outbox.add(new OutboxMessage(phone, text, m.find() ? m.group() : null, Times.iso(Instant.now())));
        log.warn("SMS (sin proveedor) a {}: {}", phone, text);
    }

    /** Del más reciente al más antiguo. */
    public synchronized List<OutboxMessage> recent() {
        return Lists.reverse(List.copyOf(outbox));
    }
}
