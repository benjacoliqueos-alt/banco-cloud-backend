package cl.bancocloud.mensajeria.config;

import org.apache.hc.client5.http.impl.classic.*;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class BrokerConfiguration {
    @Bean(destroyMethod="close") CloseableHttpClient brokerHttpClient() {
        var pool=PoolingHttpClientConnectionManagerBuilder.create().setDefaultConnectionConfig(
            ConnectionConfig.custom().setConnectTimeout(Timeout.ofSeconds(3)).build()).build();
        return HttpClients.custom().setConnectionManager(pool).disableRedirectHandling().disableAutomaticRetries().build();
    }
    @Bean("brokerClient") RestClient brokerClient(CloseableHttpClient http,
            @Value("${banco.rabbit-admin.url}") String url,
            @Value("${banco.rabbit-admin.username}") String user,
            @Value("${banco.rabbit-admin.password}") String password) {
        if(user.isBlank() || password.isBlank()) throw new IllegalArgumentException("Credenciales de administracion requeridas");
        var factory=new HttpComponentsClientHttpRequestFactory(http);
        factory.setConnectionRequestTimeout(3000); factory.setReadTimeout(5000);
        return RestClient.builder().baseUrl(url).requestFactory(factory)
            .defaultHeaders(headers -> headers.setBasicAuth(user,password)).build();
    }
}
