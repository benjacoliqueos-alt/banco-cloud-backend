package cl.bancocloud.beneficios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@org.springframework.context.annotation.Import(cl.bancocloud.streaming.StreamingConfiguration.class)
@SpringBootApplication
public class BeneficiosApplication {
    public static void main(String[] args) {
        SpringApplication.run(BeneficiosApplication.class, args);
    }
}
