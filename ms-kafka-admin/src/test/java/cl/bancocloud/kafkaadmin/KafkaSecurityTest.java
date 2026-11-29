package cl.bancocloud.kafkaadmin;
import cl.bancocloud.kafkaadmin.service.KafkaAdminService;
import org.apache.kafka.clients.admin.Admin;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest @AutoConfigureMockMvc
class KafkaSecurityTest {
    @Autowired MockMvc mvc;@MockitoBean KafkaAdminService service;@MockitoBean JwtDecoder decoder;@MockitoBean Admin admin;
    @Test void sinToken401()throws Exception{mvc.perform(get("/api/kafka/topics")).andExpect(status().isUnauthorized());verifyNoInteractions(service);}
    @Test void cliente403()throws Exception{mvc.perform(get("/api/kafka/topics").with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_banco-cloud-access"),new SimpleGrantedAuthority("ROLE_CLIENTE")))).andExpect(status().isForbidden());verifyNoInteractions(service);}
    @Test void adminSinScope403()throws Exception{mvc.perform(get("/api/kafka/topics").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))).andExpect(status().isForbidden());}
    @Test void adminCreaTopicoValido()throws Exception{mvc.perform(post("/api/kafka/topics").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"),new SimpleGrantedAuthority("SCOPE_banco-cloud-access"))).contentType("application/json").content("{\"name\":\"banco.admin.prueba\",\"partitions\":3,\"replicas\":3,\"retentionMs\":3600000,\"cleanupPolicy\":\"delete\"}")).andExpect(status().isCreated());verify(service).create(any());}
    @Test void rechazaReplicaInsuficiente()throws Exception{mvc.perform(post("/api/kafka/topics").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"),new SimpleGrantedAuthority("SCOPE_banco-cloud-access"))).contentType("application/json").content("{\"name\":\"banco.admin.prueba\",\"partitions\":3,\"replicas\":1,\"retentionMs\":3600000,\"cleanupPolicy\":\"delete\"}")).andExpect(status().isBadRequest());verifyNoInteractions(service);}
    @Test void protegeTopicosDeNegocio(){assertThatThrownBy(()->KafkaAdminService.managed("banco.inscripciones.v1")).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);}
    @Test void impideTraversal(){assertThatThrownBy(()->KafkaAdminService.managed("banco.admin../x")).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);}
}
