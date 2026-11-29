package cl.bancocloud.mensajeria;

import cl.bancocloud.mensajeria.service.RabbitAdminService;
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

@SpringBootTest(properties={"banco.rabbit-admin.username=test","banco.rabbit-admin.password=test"})
@AutoConfigureMockMvc
class AdminSecurityTest {
    @Autowired MockMvc mvc;
    @MockitoBean RabbitAdminService service;
    @MockitoBean JwtDecoder decoder;
    @Test void sinToken401() throws Exception {
        mvc.perform(get("/api/mensajeria/queues")).andExpect(status().isUnauthorized()); verifyNoInteractions(service);
    }
    @Test void cliente403() throws Exception {
        mvc.perform(get("/api/mensajeria/queues").with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_banco-cloud-access"),new SimpleGrantedAuthority("ROLE_CLIENTE"))))
            .andExpect(status().isForbidden()); verifyNoInteractions(service);
    }
    @Test void adminSinScope403() throws Exception {
        mvc.perform(get("/api/mensajeria/queues").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
            .andExpect(status().isForbidden()); verifyNoInteractions(service);
    }
    @Test void adminConScopePuedeCrear() throws Exception {
        mvc.perform(post("/api/mensajeria/queues").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"),new SimpleGrantedAuthority("SCOPE_banco-cloud-access")))
            .contentType("application/json").content("{\"name\":\"banco.admin.demo\",\"maxLength\":100}"))
            .andExpect(status().isCreated()); verify(service).createQueue(any());
    }
    @Test void validaNombreYLimite() throws Exception {
        mvc.perform(post("/api/mensajeria/queues").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"),new SimpleGrantedAuthority("SCOPE_banco-cloud-access")))
            .contentType("application/json").content("{\"name\":\"amq.default\",\"maxLength\":0}"))
            .andExpect(status().isBadRequest()); verifyNoInteractions(service);
    }
}
