package cl.bancocloud.inscripciones.messaging;

import cl.bancocloud.inscripciones.comprobantes.*;
import cl.bancocloud.inscripciones.integration.UsuarioAccess;
import cl.bancocloud.inscripciones.messaging.outbox.*;
import cl.bancocloud.inscripciones.repository.InscripcionRepository;
import cl.bancocloud.inscripciones.service.InscripcionService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ComprobantePersistenceTest {
    @Autowired InscripcionService inscripciones;
    @Autowired InscripcionRepository repository;
    @Autowired EventoPendienteRepository eventos;
    @Autowired ComprobanteRepository comprobantes;
    @Autowired ComprobanteService service;
    @Autowired PlatformTransactionManager transactions;
    @Autowired MockMvc mvc;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean UsuarioAccess usuarios;
    @MockitoBean cl.bancocloud.inscripciones.integration.BeneficioAccess beneficios;
    @Test void inscripcionYEventoSonAtomicos() {
        UUID[] id=new UUID[1];
        assertThatThrownBy(() -> new TransactionTemplate(transactions).execute(status -> {
            id[0]=inscripciones.crear("cliente",UUID.randomUUID()).id();
            assertThat(eventos.existsById(id[0])).isTrue();
            throw new IllegalStateException("rollback controlado");
        })).isInstanceOf(IllegalStateException.class);
        assertThat(repository.existsById(id[0])).isFalse();
        assertThat(eventos.existsById(id[0])).isFalse();
    }
    @Test void duplicadoGeneraUnSoloComprobanteYNoExponeOtrosClientes() {
        var id=inscripciones.crear("propietario",UUID.randomUUID()).id();
        assertThat(eventos.existsById(id)).isTrue();
        assertThat(service.consultar(id,"propietario")).containsEntry("estado","PENDIENTE");
        service.generar(id); var first=comprobantes.findById(id).orElseThrow().getGenerado();
        service.generar(id);
        assertThat(comprobantes.findById(id).orElseThrow().getGenerado()).isEqualTo(first);
        assertThat(service.consultar(id,"propietario")).containsEntry("estado","GENERADO");
        assertThatThrownBy(() -> service.consultar(id,"otro")).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
    @Test void endpointExigeTokenRolYPropiedad() throws Exception {
        var id=inscripciones.crear("propietario",UUID.randomUUID()).id();
        String path="/api/inscripciones/"+id+"/comprobante";
        mvc.perform(get(path)).andExpect(status().isUnauthorized());
        mvc.perform(get(path).with(jwt().jwt(j->j.subject("propietario")).authorities(
            new SimpleGrantedAuthority("SCOPE_banco-cloud-access"),new SimpleGrantedAuthority("ROLE_ADMIN"))))
            .andExpect(status().isForbidden());
        mvc.perform(get(path).with(jwt().jwt(j->j.subject("otro")).authorities(
            new SimpleGrantedAuthority("SCOPE_banco-cloud-access"),new SimpleGrantedAuthority("ROLE_CLIENTE"))))
            .andExpect(status().isNotFound());
        mvc.perform(get(path).with(jwt().jwt(j->j.subject("propietario")).authorities(
            new SimpleGrantedAuthority("SCOPE_banco-cloud-access"),new SimpleGrantedAuthority("ROLE_CLIENTE"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }
}
