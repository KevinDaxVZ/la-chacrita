package pe.lachacrita.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import pe.lachacrita.model.CancelReason;
import pe.lachacrita.model.OrderStatus;

class OrderActionsTest {

    @Test
    void pendiente_agricultorConfirmaORechaza_compradorCancela() {
        assertThat(OrderActions.allowed(OrderStatus.PENDING, "farmer")).containsExactly("confirm", "reject");
        assertThat(OrderActions.allowed(OrderStatus.PENDING, "buyer")).containsExactly("cancel");
    }

    @Test
    void confirmado_compradorYaNoPuedeCancelar() {
        assertThat(OrderActions.allowed(OrderStatus.CONFIRMED, "buyer")).isEmpty();
        assertThat(OrderActions.allowed(OrderStatus.CONFIRMED, "farmer"))
                .containsExactly("ready", "deliver", "farmer-cancel");
    }

    @Test
    void entregadoOCancelado_nadiePuedeHacerNada() {
        for (String role : new String[] {"buyer", "farmer", null}) {
            assertThat(OrderActions.allowed(OrderStatus.DELIVERED, role)).isEmpty();
            assertThat(OrderActions.allowed(OrderStatus.CANCELLED, role)).isEmpty();
        }
    }

    @Test
    void noVinoCancelaConSuMotivo() {
        var rule = OrderActions.rule("no-show").orElseThrow();
        assertThat(rule.from()).containsExactly(OrderStatus.READY);
        assertThat(rule.to()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(rule.reason()).isEqualTo(CancelReason.NO_SHOW);
        assertThat(OrderActions.rule("volar")).isEmpty();
    }
}
