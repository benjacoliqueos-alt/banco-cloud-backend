package cl.bancocloud.streaming;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Validator;
public class EventCodec {
    private final ObjectMapper mapper; private final Validator validator;
    public EventCodec(ObjectMapper mapper,Validator validator){this.mapper=mapper;this.validator=validator;}
    public <T> T decode(String body,Class<T> type) {
        if(body==null || body.length()>65536) throw new IllegalArgumentException("Payload ausente o demasiado grande");
        try {T value=mapper.readValue(body,type);check(value);return value;}
        catch(com.fasterxml.jackson.core.JsonProcessingException ex){throw new IllegalArgumentException("JSON no valido",ex);}
    }
    public String encode(Object event){
        check(event);
        try{return mapper.writeValueAsString(event);}
        catch(com.fasterxml.jackson.core.JsonProcessingException ex){throw new IllegalArgumentException("Evento no serializable",ex);}
    }
    private void check(Object event){
        if(event==null || !validator.validate(event).isEmpty()) throw new IllegalArgumentException("Contrato de evento no valido");
    }
}
