package in.res.ncscm.filetransfer.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import in.res.ncscm.filetransfer.bean.userLoginLogBean;
import in.res.ncscm.filetransfer.bean.userStorageAllocationBean;
import in.res.ncscm.filetransfer.dao.userLoginLogDao;
import in.res.ncscm.filetransfer.service.StorageQuotaService;
import jakarta.servlet.http.HttpServletRequest;

@Controller
public class loginLogController {

    @Autowired
    private userLoginLogDao userloginlogdao;

    @Autowired
    private StorageQuotaService storageQuotaService;

    @RequestMapping("/loginlogs")
    public String viewLoginLogs(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "method", required = false) String method,
            Model model,
            HttpServletRequest request) {

        if (request.getHeader("X-Legacy-UI") == null) return "redirect:/dashboard#/login-logs";

        List<userLoginLogBean> allLogs = userloginlogdao.getAllLoginLogs();
        List<userLoginLogBean> filteredLogs;

        boolean hasFilter = (search != null && !search.trim().isEmpty())
                || (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status))
                || (method != null && !method.trim().isEmpty() && !"ALL".equalsIgnoreCase(method));

        if (hasFilter) {
            filteredLogs = userloginlogdao.getFilteredLoginLogs(search, status, method);
        } else {
            filteredLogs = allLogs;
        }

        long totalCount = allLogs.size();
        long activeSessions = allLogs.stream().filter(l -> "ACTIVE".equalsIgnoreCase(l.getStatus())).count();
        long passwordCount = allLogs.stream().filter(l -> "PASSWORD".equalsIgnoreCase(l.getLoginMethod())).count();
        long oauthCount = allLogs.stream().filter(l -> l.getLoginMethod() != null && l.getLoginMethod().toUpperCase().contains("OAUTH")).count();

        // Storage allocations (10 GB per user quota)
        List<userStorageAllocationBean> storageAllocations = storageQuotaService.getAllUsersStorageAllocations();
        String currentActor = (request.getUserPrincipal() != null) ? request.getUserPrincipal().getName() : "test";
        userStorageAllocationBean currentStorage = storageQuotaService.getUserStorageAllocation(currentActor);

        model.addAttribute("loginLogs", filteredLogs);
        model.addAttribute("totalLogins", totalCount);
        model.addAttribute("activeSessions", activeSessions);
        model.addAttribute("passwordCount", passwordCount);
        model.addAttribute("oauthCount", oauthCount);
        model.addAttribute("userStorageList", storageAllocations);
        model.addAttribute("currentUserStorage", currentStorage);
        model.addAttribute("currentSearch", search != null ? search : "");
        model.addAttribute("currentStatus", status != null ? status : "ALL");
        model.addAttribute("currentMethod", method != null ? method : "ALL");

        return "loginlogs";
    }
}
