package com.stockflow.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.stockflow.domain.Role;
import com.stockflow.domain.User;
import com.stockflow.repository.UserRepository;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final String DEFAULT_PASSWORD = "admin123";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final BootstrapProperties properties;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder,
            BootstrapProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            return;
        }
        if (properties.adminEmail() == null || properties.adminEmail().isBlank()
                || properties.adminPassword() == null || properties.adminPassword().isBlank()) {
            log.warn("Usuário administrador inicial não criado: configure stockflow.bootstrap.admin-email/admin-password.");
            return;
        }

        String email = properties.adminEmail().trim().toLowerCase();
        String name = properties.adminName() == null || properties.adminName().isBlank()
                ? "Administrador"
                : properties.adminName().trim();

        User admin = new User(name, email,
                passwordEncoder.encode(properties.adminPassword()), Role.ADMIN);
        userRepository.save(admin);

        log.info("Usuário administrador inicial criado: {}", email);
        if (DEFAULT_PASSWORD.equals(properties.adminPassword())) {
            log.warn("A senha padrão do administrador está em uso. Altere-a antes de expor a API publicamente.");
        }
    }
}
