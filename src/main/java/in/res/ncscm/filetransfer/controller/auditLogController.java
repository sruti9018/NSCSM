package in.res.ncscm.filetransfer.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import in.res.ncscm.filetransfer.bean.auditLogBean;
import in.res.ncscm.filetransfer.dao.auditLogDao;

@Controller
public class auditLogController {

    @Autowired
    private auditLogDao auditlogdao;

    @RequestMapping("/auditlog")
    public String viewAuditLogs(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "module", required = false) String module,
            @RequestParam(value = "status", required = false) String status,
            Model model) {

        if (model != null) return "redirect:/dashboard#/audit";

        List<auditLogBean> allLogs = auditlogdao.getAllLogs();
        List<auditLogBean> filteredLogs;

        boolean hasFilter = (search != null && !search.trim().isEmpty())
                || (module != null && !module.trim().isEmpty() && !"ALL".equalsIgnoreCase(module))
                || (status != null && !status.trim().isEmpty() && !"ALL".equalsIgnoreCase(status));

        if (hasFilter) {
            filteredLogs = auditlogdao.getFilteredLogs(search, module, status);
        } else {
            filteredLogs = allLogs;
        }

        long totalCount = allLogs.size();
        long authCount = allLogs.stream().filter(l -> "AUTH".equalsIgnoreCase(l.getModule())).count();
        long transferCount = allLogs.stream().filter(l -> "FILE_TRANSFER".equalsIgnoreCase(l.getModule())).count();
        long failedCount = allLogs.stream().filter(l -> "FAILED".equalsIgnoreCase(l.getStatus())).count();

        model.addAttribute("logs", filteredLogs);
        model.addAttribute("totalLogs", totalCount);
        model.addAttribute("authCount", authCount);
        model.addAttribute("transferCount", transferCount);
        model.addAttribute("failedCount", failedCount);
        model.addAttribute("currentSearch", search != null ? search : "");
        model.addAttribute("currentModule", module != null ? module : "ALL");
        model.addAttribute("currentStatus", status != null ? status : "ALL");

        return "auditlog";
    }
}

