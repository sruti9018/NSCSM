package in.res.ncscm.filetransfer.security;

import java.io.IOException;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import in.res.ncscm.filetransfer.bean.userBean;
import in.res.ncscm.filetransfer.dao.userDao;
import in.res.ncscm.filetransfer.dao.userLoginLogDao;
import in.res.ncscm.filetransfer.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Runs after a successful password login or Google OAuth2 login. It maps the
 * authenticated identity to a local user, issues a JWT and stores it in an
 * HttpOnly cookie.
 */
@Component
public class JwtAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtService jwtService;
    private final JwtCookieService cookieService;
    private final userDao userdao;
    private final userLoginLogDao userloginlogdao;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;

    public JwtAuthenticationSuccessHandler(JwtService jwtService,
                                           JwtCookieService cookieService,
                                           userDao userdao,
                                           userLoginLogDao userloginlogdao,
                                           AuditService auditService,
                                           PasswordEncoder passwordEncoder) {
        this.jwtService = jwtService;
        this.cookieService = cookieService;
        this.userdao = userdao;
        this.userloginlogdao = userloginlogdao;
        this.auditService = auditService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        userBean user = resolveUser(authentication);
        if (user == null) {
            throw new IOException("Authenticated user could not be resolved: " + authentication.getName());
        }

        String token = jwtService.generateToken(user);
        cookieService.write(response, token);

        // Populate HTTP session attributes for templates and controllers
        HttpSession session = request.getSession(true);
        session.setAttribute("user", user);
        session.setAttribute("username", user.getUsername());

        String loginMethod = authentication instanceof OAuth2AuthenticationToken ? "GOOGLE_OAUTH2" : "PASSWORD";
        String ipAddress = request.getHeader("X-Forwarded-For");
        if (ipAddress == null || ipAddress.isBlank()) {
            ipAddress = request.getRemoteAddr();
        }
        if (ipAddress != null && ipAddress.contains(",")) {
            ipAddress = ipAddress.split(",")[0].trim();
        }
        String userAgent = request.getHeader("User-Agent");
        String sessionId = session.getId();

        // Record entry in dedicated user_login_logs table
        try {
            userloginlogdao.recordLogin(user.getUsername(), user.getFullname(), user.getEmail(), ipAddress, sessionId, loginMethod, userAgent);
        } catch (Exception ex) {
            System.err.println("[LOGIN LOGS] Failed to record login hook: " + ex.getMessage());
        }

        auditService.log(request, user.getUsername(), "USER_LOGIN", "AUTH", "SUCCESS",
                "User '" + user.getUsername() + "' logged in successfully via " + loginMethod);

        response.sendRedirect(request.getContextPath() + "/dashboard");
    }

    private userBean resolveUser(Authentication authentication) {
        if (authentication.getPrincipal() instanceof OAuth2User oauth2User) {
            String email = oauth2User.getAttribute("email");
            if ((email == null || email.isBlank()) && oauth2User instanceof OidcUser oidcUser) {
                email = oidcUser.getEmail();
            }
            if (email == null || email.isBlank()) {
                Object emailAttribute = oauth2User.getAttributes().get("email");
                email = emailAttribute != null ? emailAttribute.toString() : null;
            }
            if (email == null || email.isBlank()) {
                throw new IllegalStateException("The Google account did not provide an e-mail address");
            }

            userBean existing = userdao.getUserByEmail(email);
            if (existing != null) {
                return existing;
            }

            // Also check by username if the email matches an existing account username
            existing = userdao.getUserByUsername(email);
            if (existing != null) {
                return existing;
            }

            userBean created = new userBean();
            String username = uniqueUsername(baseUsername(email));
            created.setUsername(username);
            created.setPassword(passwordEncoder.encode(
                    UUID.randomUUID().toString().replace("-", "").substring(0, 16)));
            String fullName = oauth2User.getAttribute("name");
            if (fullName == null && oauth2User instanceof OidcUser oidcUser) {
                fullName = oidcUser.getFullName();
            }
            created.setFullname(truncate(fullName != null && !fullName.isBlank() ? fullName : username, 100));
            created.setEmail(truncate(email, 255));
            created.setRoll_("users");
            userdao.saveUser(created);

            return userdao.getUserByUsername(username);
        }

        return userdao.getUserByUsername(authentication.getName());
    }

    private String baseUsername(String email) {
        int at = email.indexOf('@');
        String base = at > 0 ? email.substring(0, at) : email;
        base = base.toLowerCase().replaceAll("[^a-z0-9._-]", "");
        if (base.isBlank()) {
            base = "googleuser";
        }
        return truncate(base, 80);
    }

    private String uniqueUsername(String base) {
        String candidate = base;
        int suffix = 1;
        while (userdao.getUserByUsername(candidate) != null) {
            candidate = truncate(base + suffix, 100);
            suffix++;
        }
        return candidate;
    }

    private String truncate(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
