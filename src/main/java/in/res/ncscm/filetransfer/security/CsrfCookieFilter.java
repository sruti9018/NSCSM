package in.res.ncscm.filetransfer.security;

import java.io.IOException;

import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Makes sure the CSRF token cookie exists before the response starts streaming.
 * Thymeleaf needs ${_csrf} while rendering, and a stateless application cannot
 * create the token lazily after the response has been committed.
 */
@Component
public class CsrfCookieFilter extends OncePerRequestFilter {

    private final CookieCsrfTokenRepository tokenRepository;

    public CsrfCookieFilter(CookieCsrfTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        CsrfToken token = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (token != null) {
            token.getToken();
            tokenRepository.saveToken(token, request, response);
        }
        filterChain.doFilter(request, response);
    }
}
