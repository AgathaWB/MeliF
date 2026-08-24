package br.edu.melif.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Bean de PasswordEncoder isolado em sua própria classe de configuração.
 *
 * Motivo: SecurityConfig precisa de UserService (para autenticação), e
 * UserService precisa de PasswordEncoder (para registrar/checar senhas).
 * Se o PasswordEncoder fosse declarado dentro do próprio SecurityConfig,
 * o Spring cairia em uma dependência circular ao tentar criar os beans
 * (SecurityConfig -> UserService -> PasswordEncoder -> SecurityConfig).
 * Isolando aqui, o PasswordEncoder é criado de forma independente.
 */
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
