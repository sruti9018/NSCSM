package in.res.ncscm.filetransfer.security;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import in.res.ncscm.filetransfer.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Records failed password/OAuth logins in the audit log.
 */
@Component
public class AuditAuthenticationFailureHandler implements AuthenticationFailureHandler {

    private final AuditService auditService;

    public AuditAuthenticationFailureHandler(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String username = request.getParameter("username");
        String actor = (username == null || username.trim().isEmpty()) ? "OAuth User" : username.trim();

        auditService.log(request, actor, "LOGIN_FAILED", "AUTH", "FAILED",
                "Failed authentication attempt for '" + actor + "' ("
                        + exception.getClass().getSimpleName() + ")");

        response.sendRedirect(request.getContextPath() + "/login?error");
    }
}
