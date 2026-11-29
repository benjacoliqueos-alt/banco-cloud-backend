package cl.bancocloud.inscripciones.messaging;

import cl.bancocloud.inscripciones.comprobantes.ComprobanteService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rabbitmq.client.Channel;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.amqp.core.*;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.retry.support.RetryTemplate;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class ComprobanteListenerTest {
    ComprobanteService service=mock(ComprobanteService.class);
    Channel channel=mock(Channel.class);
    ObjectMapper json=new ObjectMapper();
    ComprobanteListener listener=new ComprobanteListener(service,json,RetryTemplate.builder()
        .maxAttempts(3).noBackoff().retryOn(TransientDataAccessResourceException.class).build());
    UUID id=UUID.randomUUID();
    Message message(String body) {
        var properties=new MessageProperties(); properties.setDeliveryTag(7);
        return new Message(body.getBytes(StandardCharsets.UTF_8),properties);
    }
    Message valid() throws Exception { return message(json.writeValueAsString(new InscripcionCreada(1,id))); }
    @Test void confirmaSoloDespuesDeGuardar() throws Exception {
        listener.consumir(valid(),channel);
        var order=inOrder(service,channel);
        order.verify(service).generar(id); order.verify(channel).basicAck(7,false);
        verify(channel,never()).basicNack(anyLong(),anyBoolean(),anyBoolean());
    }
    @Test void jsonInvalidoVaADlqSinProcesar() throws Exception {
        listener.consumir(message("no-json"),channel);
        verifyNoInteractions(service); verify(channel).basicNack(7,false,false);
    }
    @Test void versionInvalidaVaADlq() throws Exception {
        listener.consumir(message("{\"version\":2,\"inscripcionId\":\""+id+"\"}"),channel);
        verifyNoInteractions(service); verify(channel).basicNack(7,false,false);
    }
    @Test void transitorioSeReintentaYConfirma() throws Exception {
        doThrow(new TransientDataAccessResourceException("temporal")).doNothing().when(service).generar(id);
        listener.consumir(valid(),channel);
        verify(service,times(2)).generar(id); verify(channel).basicAck(7,false);
    }
    @Test void agotadosTresIntentosNoHayRequeueInfinito() throws Exception {
        doThrow(new TransientDataAccessResourceException("temporal")).when(service).generar(id);
        listener.consumir(valid(),channel);
        verify(service,times(3)).generar(id); verify(channel).basicNack(7,false,false);
        verify(channel,never()).basicAck(anyLong(),anyBoolean());
    }
    @Test void permanenteNoSeReintenta() throws Exception {
        doThrow(new IllegalArgumentException("inexistente")).when(service).generar(id);
        listener.consumir(valid(),channel);
        verify(service,times(1)).generar(id); verify(channel).basicNack(7,false,false);
    }
    @Test void falloDeAckNoEnviaUnSegundoRechazo() throws Exception {
        doThrow(new IOException("conexion cerrada")).when(channel).basicAck(7,false);
        assertThatThrownBy(() -> listener.consumir(valid(),channel)).isInstanceOf(IOException.class);
        verify(channel,never()).basicNack(anyLong(),anyBoolean(),anyBoolean());
    }
}
