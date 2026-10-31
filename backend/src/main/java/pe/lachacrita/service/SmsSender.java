package pe.lachacrita.service;

/** Envío de SMS. Hoy: bandeja de desarrollo. Mañana: Twilio o WhatsApp, sin tocar a quien lo usa. */
public interface SmsSender {

    void send(String phone, String text);
}
