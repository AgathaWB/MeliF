package br.edu.melif.config;

import br.edu.melif.model.User;
import br.edu.melif.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Cria um usuário administrador padrão na primeira vez que a aplicação
 * é executada (somente se ainda não existir nenhum usuário no banco).
 *
 * Login padrão:
 *   e-mail: admin@melif.edu.br
 *   senha:  admin123
 *
 * IMPORTANTE: troque essa senha (ou remova este usuário) em ambiente de produção.
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            User admin = new User();
            admin.setName("Administrador MeliF");
            admin.setEmail("admin@melif.edu.br");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setRole(User.Role.ADMIN);
            userRepository.save(admin);

            System.out.println("========================================================");
            System.out.println(" Usuário administrador padrão criado:");
            System.out.println("   e-mail: admin@melif.edu.br");
            System.out.println("   senha : admin123");
            System.out.println(" Troque essa senha após o primeiro login.");
            System.out.println("========================================================");
        }
    }
}
