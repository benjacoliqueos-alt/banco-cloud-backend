package cl.bancocloud.mensajeria.security;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean JwtDecoder jwtDecoder(@Value("${banco.security.issuer}") String issuer,
            @Value("${banco.security.jwks}") String jwks,@Value("${banco.security.audience}") String audience) {
        var decoder=NimbusJwtDecoder.withJwkSetUri(jwks).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        decoder.setJwtValidator(validators(issuer,audience)); return decoder;
    }
    public static OAuth2TokenValidator<Jwt> validators(String issuer,String audience) {
        OAuth2TokenValidator<Jwt> required=jwt -> {
            if(jwt.getSubject()==null || jwt.getSubject().isBlank() || jwt.getSubject().length()>255
                    || jwt.getExpiresAt()==null || !jwt.getAudience().contains(audience)
                    || !"Bearer".equals(jwt.getClaimAsString("typ")))
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","Token de acceso no valido",null));
            return OAuth2TokenValidatorResult.success();
        };
        return new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer),required);
    }
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        var converter=new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> result=new ArrayList<>(new JwtGrantedAuthoritiesConverter().convert(jwt));
            if(jwt.getClaims().get("resource_access") instanceof Map<?,?> map
                    && map.get("banco-cloud-api") instanceof Map<?,?> api
                    && api.get("roles") instanceof Collection<?> roles && roles.contains("ADMIN"))
                result.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
            return result;
        });
        return http.csrf(c -> c.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.anyRequest().hasAuthority("SCOPE_banco-cloud-access"))
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter))).build();
    }
}
