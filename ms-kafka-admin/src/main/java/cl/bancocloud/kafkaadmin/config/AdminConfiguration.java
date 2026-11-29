package cl.bancocloud.kafkaadmin.config;

import java.util.Map;
import org.apache.kafka.clients.admin.Admin;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
@Configuration
public class AdminConfiguration {
    @Bean(destroyMethod="close") Admin admin(@Value("${spring.kafka.bootstrap-servers}")String brokers){
        return Admin.create(Map.of("bootstrap.servers",brokers,"request.timeout.ms",5000,"default.api.timeout.ms",8000,"client.id","banco-kafka-admin"));
    }
}
