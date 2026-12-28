package com.MCIT.ArchiveManagementSystem.security;

import java.time.LocalDate;
import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.MCIT.ArchiveManagementSystem.config.OAuth2LoginSuccessHandler;
import com.MCIT.ArchiveManagementSystem.models.AppRole;
import com.MCIT.ArchiveManagementSystem.models.Management;
import com.MCIT.ArchiveManagementSystem.models.Role;
import com.MCIT.ArchiveManagementSystem.models.User;
import com.MCIT.ArchiveManagementSystem.repositories.ManagementRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RoleRepository;
import com.MCIT.ArchiveManagementSystem.repositories.UserRepository;
import com.MCIT.ArchiveManagementSystem.security.jwt.AuthEntryPointJwt;
import com.MCIT.ArchiveManagementSystem.security.jwt.AuthTokenFilter;
import com.MCIT.ArchiveManagementSystem.security.services.UserDetailsImpl;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true, securedEnabled = true, jsr250Enabled = true)
public class SecurityConfig {

        private static final Logger logger = LoggerFactory.getLogger(SecurityConfig.class);

        private static final long ARCHIVE_ID = 1L;
        private static final long HIFZIYA_ID = 2L;
        private static final long MAKHZAN_ID = 3L;

        // Master data: everyone logged in can read it, only an admin can change it
        private static final String[] MASTER_DATA = {
                        "/api/org/**", "/api/cabinet/**", "/api/locations/**", "/api/departments/**",
                        "/api/type/**", "/api/sub-type/**", "/api/doc-type/**" };

        @Autowired
        private AuthEntryPointJwt unauthorizedHandler;

        @Autowired
        @Lazy
        private OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;

        @Autowired
        private AuthTokenFilter authTokenFilter;

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                http
                                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                                .csrf(AbstractHttpConfigurer::disable)
                                .exceptionHandling(exception -> exception.authenticationEntryPoint(unauthorizedHandler))
                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                                                .requestMatchers("/", "/health", "/error").permitAll()
                                                .requestMatchers("/favicon.*").permitAll()
                                                // Users are created only by an admin
                                                .requestMatchers("/api/auth/public/signup").denyAll()
                                                .requestMatchers("/api/auth/public/**").permitAll()
                                                .requestMatchers("/oauth2/**").permitAll()
                                                .requestMatchers("/api/csrf-token").permitAll()
                                                .requestMatchers("/uploads/profile-images/**").permitAll()
                                                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                                                .requestMatchers("/api/user-management/**").hasRole("ADMIN")
                                                // Not used by the frontend and has no department check of its own
                                                .requestMatchers("/api/files/**").hasRole("ADMIN")
                                                .requestMatchers("/api/reports/hifziya/**")
                                                .access(inDepartment(HIFZIYA_ID))
                                                .requestMatchers("/api/reports/makhzan/**")
                                                .access(inDepartment(MAKHZAN_ID))
                                                .requestMatchers("/api/reports/**").access(inDepartment(ARCHIVE_ID))
                                                .requestMatchers(HttpMethod.GET, MASTER_DATA).authenticated()
                                                .requestMatchers(MASTER_DATA).hasRole("ADMIN")
                                                .anyRequest().authenticated())
                                .addFilterBefore(authTokenFilter, UsernamePasswordAuthenticationFilter.class);

                return http.build();
        }

        // Admins pass everywhere, other users only in their own department
        private static AuthorizationManager<RequestAuthorizationContext> inDepartment(long managementId) {
                return (authentication, context) -> {
                        boolean allowed = authentication.get() != null
                                        && authentication.get().getPrincipal() instanceof UserDetailsImpl user
                                        && (user.getAuthorities().stream()
                                                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))
                                                        || (user.getManagement() != null
                                                                        && user.getManagement().getManagementId()
                                                                                        .equals(managementId)));
                        return new AuthorizationDecision(allowed);
                };
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();

                config.setAllowedOriginPatterns(Arrays.asList(
                                "http://localhost:*",
                                "http://127.0.0.1:*",
                                "http://103.132.98.157:8085",
                                "http://180.94.71.139:8085"));

                config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
                config.setAllowedHeaders(Arrays.asList("*"));
                config.setExposedHeaders(Arrays.asList("Authorization"));
                config.setAllowCredentials(true); // ✅ Works with patterns
                config.setMaxAge(3600L);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", config);
                return source;
        }

        @Bean
        public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
                return config.getAuthenticationManager();
        }

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public CommandLineRunner initData(RoleRepository roleRepository,
                        UserRepository userRepository,
                        PasswordEncoder passwordEncoder,
                        ManagementRepository managementRepository,
                        @Value("${ADMIN_USERNAME:admin}") String adminUsername,
                        @Value("${ADMIN_EMAIL:}") String adminEmail,
                        @Value("${ADMIN_PASSWORD:}") String adminPassword,
                        @Value("${ADMIN_RESET_USERNAME:}") String resetUsername,
                        @Value("${ADMIN_RESET_PASSWORD:}") String resetPassword) {
                return args -> {
                        logger.info("Starting database initialization...");

                        // Create managements
                        Management archiveManagement = createManagementIfNotExists(managementRepository, 1L, "Archive");
                        createManagementIfNotExists(managementRepository, 2L, "Hifziya");
                        createManagementIfNotExists(managementRepository, 3L, "Makhzan");

                        logger.info("Managements initialized: Archive, Hifziya, Makhzan");

                        // Create roles
                        roleRepository.findByRoleName(AppRole.ROLE_USER)
                                        .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_USER)));

                        Role adminRole = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                                        .orElseGet(() -> roleRepository.save(new Role(AppRole.ROLE_ADMIN)));

                        logger.info("Roles initialized: ROLE_USER, ROLE_ADMIN");

                        // First admin: created only when the system has no admin at all
                        if (!userRepository.existsByRole_RoleName(AppRole.ROLE_ADMIN)) {
                                createFirstAdmin(userRepository, passwordEncoder, adminRole, archiveManagement,
                                                adminUsername, adminEmail, adminPassword);
                        }

                        // Emergency reset: runs only when both variables are set on the server
                        if (!resetUsername.isBlank() && !resetPassword.isBlank()) {
                                resetAdminPassword(userRepository, passwordEncoder, resetUsername, resetPassword);
                        }

                        logger.info("Database initialization complete!");
                };
        }

        private Management createManagementIfNotExists(ManagementRepository repository, Long id, String name) {
                return repository.findById(id).orElseGet(() -> {
                        Management m = new Management();
                        m.setManagementName(name);
                        return repository.save(m);
                });
        }

        private void createFirstAdmin(UserRepository userRepository, PasswordEncoder passwordEncoder,
                        Role adminRole, Management management,
                        String username, String email, String password) {
                if (email.isBlank() || password.length() < 12) {
                        logger.error("No admin exists. Set ADMIN_EMAIL and ADMIN_PASSWORD (at least 12 characters) and restart.");
                        return;
                }
                if (userRepository.existsByUserName(username) || userRepository.existsByEmail(email)) {
                        logger.error("First admin was not created: username or email is already used.");
                        return;
                }

                User admin = new User(username, email, passwordEncoder.encode(password));
                admin.setCredentialsExpiryDate(LocalDate.now().plusYears(1));
                admin.setAccountExpiryDate(LocalDate.now().plusYears(1));
                admin.setSignUpMethod("email");
                admin.setRole(adminRole);
                admin.setManagement(management);
                userRepository.save(admin);
                logger.info("First admin created: {}", username);
        }

        private void resetAdminPassword(UserRepository userRepository, PasswordEncoder passwordEncoder,
                        String username, String password) {
                User admin = userRepository.findByUserName(username).orElse(null);
                if (admin == null || admin.getRole() == null
                                || admin.getRole().getRoleName() != AppRole.ROLE_ADMIN) {
                        logger.error("Admin reset failed: '{}' is not an admin user.", username);
                        return;
                }
                if (password.length() < 12) {
                        logger.error("Admin reset failed: password must be at least 12 characters.");
                        return;
                }

                admin.setPassword(passwordEncoder.encode(password));
                admin.setEnabled(true);
                admin.setAccountNonLocked(true);
                admin.setTwoFactorEnabled(false);
                userRepository.save(admin);
                logger.warn("Password of admin '{}' was reset. Remove ADMIN_RESET_* and restart.", username);
        }
}