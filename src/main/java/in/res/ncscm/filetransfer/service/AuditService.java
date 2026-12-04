package in.res.ncscm.filetransfer.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import in.res.ncscm.filetransfer.bean.auditLogBean;
import in.res.ncscm.filetransfer.bean.userBean;
import in.res.ncscm.filetransfer.dao.auditLogDao;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Service
public class AuditService {

    @Autowired
    private auditLogDao auditlogdao;

    public void log(String actor, String action, String module, String status, String ipAddress, String details) {
        try {
            auditLogBean entry = new auditLogBean(
                (actor != null && !actor.trim().isEmpty()) ? actor.trim() : "System",
                action,
                module,
                status,
                (ipAddress != null && !ipAddress.trim().isEmpty()) ? ipAddress.trim() : "127.0.0.1",
                details
            );
            auditlogdao.saveAuditLog(entry);
        } catch (Exception e) {
            System.err.println("[AUDIT LOG ERROR] Failed to record audit log: " + e.getMessage());
        }
    }

    public void log(HttpServletRequest request, String actor, String action, String module, String status, String details) {
        String clientIp = extractClientIp(request);
        log(actor, action, module, status, clientIp, details);
    }

    public void logFromSession(HttpSession session, HttpServletRequest request, String fallbackActor, String action, String module, String status, String details) {
        String actor = fallbackActor;
        boolean resolved = false;

        if (session != null) {
            Object userObj = session.getAttribute("user");
            if (userObj instanceof userBean) {
                userBean ub = (userBean) userObj;
                if (ub.getUsername() != null) {
                    actor = ub.getUsername();
                    resolved = true;
                } else if (ub.getEmail() != null) {
                    actor = ub.getEmail();
                    resolved = true;
                }
            } else if (session.getAttribute("username") != null) {
                actor = session.getAttribute("username").toString();
                resolved = true;
            }
        }

        if (!resolved) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null
                    && authentication.isAuthenticated()
                    && !(authentication instanceof AnonymousAuthenticationToken)) {
                actor = authentication.getName();
            }
        }

        log(request, actor, action, module, status, details);
    }

    private String extractClientIp(HttpServletRequest request) {
        if (request == null) {
            return "127.0.0.1";
        }
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return (ip != null && !ip.isEmpty()) ? ip : "127.0.0.1";
    }
}

