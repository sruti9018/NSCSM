package in.res.ncscm.filetransfer.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

import in.res.ncscm.filetransfer.dao.userLoginLogDao;
import in.res.ncscm.filetransfer.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Clears the JWT cookie and records the logout event.
 */
@Component
public class JwtLogoutHandler implements LogoutHandler {

    private final JwtCookieService cookieService;
    private final userLoginLogDao userloginlogdao;
    private final AuditService auditService;

    public JwtLogoutHandler(JwtCookieService cookieService,
                            userLoginLogDao userloginlogdao,
                            AuditService auditService) {
        this.cookieService = cookieService;
        this.userloginlogdao = userloginlogdao;
        this.auditService = auditService;
    }

    @Override
    public void logout(HttpServletRequest request,
                       HttpServletResponse response,
                       Authentication authentication) {
        cookieService.clear(response);

        String actor = authentication != null ? authentication.getName() : "Unknown";
        String sessionId = (request.getSession(false) != null) ? request.getSession(false).getId() : null;

        // Record logout event in dedicated user_login_logs table
        try {
            userloginlogdao.recordLogout(actor, sessionId);
        } catch (Exception ex) {
            System.err.println("[LOGIN LOGS] Failed to record logout hook: " + ex.getMessage());
        }

        auditService.log(request, actor, "USER_LOGOUT", "AUTH", "SUCCESS",
                "User '" + actor + "' logged out");
    }
}
