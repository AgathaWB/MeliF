package br.edu.melif.service;

import br.edu.melif.model.User;
import br.edu.melif.repository.AnalysisRepository;
import br.edu.melif.repository.SampleRepository;
import br.edu.melif.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepository repo;
    private final AnalysisRepository analysisRepo;
    private final SampleRepository sampleRepo;
    private final PasswordEncoder encoder;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User u = repo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + email));
        return new org.springframework.security.core.userdetails.User(
                u.getEmail(), u.getPassword(),
                List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name()))
        );
    }

    public User register(String name, String email, String rawPassword, User.Role role) {
        if (repo.existsByEmail(email)) throw new IllegalArgumentException("E-mail já cadastrado.");
        User u = new User();
        u.setName(name); u.setEmail(email);
        u.setPassword(encoder.encode(rawPassword));
        u.setRole(role);
        return repo.save(u);
    }

    public User findByEmail(String email) {
        return repo.findByEmail(email).orElseThrow();
    }

    public List<User> findAll() { return repo.findAll(); }

    @Transactional
    public void delete(Long id) {
        User u = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado."));
        long count = analysisRepo.countByUser(u);
        if (count > 0) {
            throw new IllegalStateException(
                    "Este usuário possui " + count + " análise(s) cadastrada(s) e não pode ser excluído. "
                            + "Exclua as análises dele primeiro (ou reatribua a outro analista).");
        }
        sampleRepo.clearCreator(u); // amostras cadastradas por ele continuam existindo
        repo.deleteById(id);
    }
}