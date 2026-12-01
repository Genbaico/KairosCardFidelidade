package br.com.kairoscartaofidelidade.config;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import br.com.kairoscartaofidelidade.model.Admin;
import br.com.kairoscartaofidelidade.repository.AdminRepository;


@Component
public class AdminInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String senha;

    public AdminInicial(AdminRepository adminRepository,
                        PasswordEncoder passwordEncoder,
                        @Value("${kairos.admin.email}") String email,
                        @Value("${kairos.admin.senha}") String senha) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email.trim().toLowerCase();
        this.senha = senha;
    }

    @Override
    public void run(String... args) {
        Optional<Admin> existente = adminRepository.findByEmail(email);

        if (existente.isPresent()) {
            Admin admin = existente.get();
            if (!passwordEncoder.matches(senha, admin.getSenha())) {
                admin.setSenha(passwordEncoder.encode(senha));
                adminRepository.save(admin);
                log.info("Senha do admin {} atualizada", email);
            }
            return;
        }

        Admin admin = new Admin();
        admin.setEmail(email);
        admin.setSenha(passwordEncoder.encode(senha));
        adminRepository.save(admin);
        log.info("Admin criado: {}", email);
    }
}