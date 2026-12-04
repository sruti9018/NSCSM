package in.res.ncscm.filetransfer.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

/**
 * Authentication building blocks kept separate from {@link SecurityConfig} so
 * that beans which depend on them do not create a circular dependency with the
 * security filter chain itself.
 */
@Configuration
public class AuthenticationBeansConfig {

    /**
     * Hashes passwords with BCrypt and transparently upgrades legacy plain-text
     * passwords the next time their owner logs in successfully.
     */
    @Bean
    public PasswordEncoder passwordEncoder(MigratingPasswordEncoder encoder) {
        return encoder;
    }

    /**
     * Uses our database lookup plus the password encoder, and hands Spring
     * Security the service that rewrites legacy passwords as BCrypt hashes
     * after a successful login.
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider(UserDetailsService userDetailsService,
                                                            PasswordEncoder passwordEncoder,
                                                            DatabaseUserPasswordService passwordService) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        provider.setUserDetailsPasswordService(passwordService);
        return provider;
    }

    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository() {
        return CookieCsrfTokenRepository.withHttpOnlyFalse();
    }
}
