package in.res.ncscm.filetransfer.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import in.res.ncscm.filetransfer.bean.userStorageAllocationBean;
import in.res.ncscm.filetransfer.service.StorageQuotaService;

/**
 * Exposes the authenticated username and 10 GB file system storage allocation
 * to every Thymeleaf template.
 */
@ControllerAdvice
public class CurrentUserAdvice {

    @Autowired
    private StorageQuotaService storageQuotaService;

    @ModelAttribute("currentUsername")
    public String currentUsername(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authentication.getName();
    }

    @ModelAttribute("currentUserStorage")
    public userStorageAllocationBean currentUserStorage(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return new userStorageAllocationBean("Guest", "Guest", "", 0, 0);
        }
        return storageQuotaService.getUserStorageAllocation(authentication.getName());
    }
}
