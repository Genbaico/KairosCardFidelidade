package br.com.kairoscartaofidelidade.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;


@Configuration
public class SecurityConfig {
	
	@Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/*.html", "/css/**", "/js/**", "/static/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .anyRequest().permitAll() // temporário: libera tudo por enquanto
            )
            .csrf(csrf -> csrf.disable()); // facilita testar POST via fetch por enquanto

        return http.build();
    }
}
