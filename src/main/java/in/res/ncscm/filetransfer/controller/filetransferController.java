package in.res.ncscm.filetransfer.controller;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import in.res.ncscm.filetransfer.bean.uploadFormBean;
import in.res.ncscm.filetransfer.bean.userBean;
import in.res.ncscm.filetransfer.bean.userLoginLogBean;
import in.res.ncscm.filetransfer.bean.userStorageAllocationBean;
import in.res.ncscm.filetransfer.dao.uploadFormDao;
import in.res.ncscm.filetransfer.dao.userDao;
import in.res.ncscm.filetransfer.dao.userLoginLogDao;
import in.res.ncscm.filetransfer.service.AuditService;
import in.res.ncscm.filetransfer.service.StorageQuotaService;
import in.res.ncscm.filetransfer.dao.auditLogDao;
import jakarta.servlet.http.HttpServletRequest;

@Controller 
public class filetransferController {

    @Autowired 
    userDao userdao;

    @Autowired 
    uploadFormDao uploadformdao;

    @Autowired
    userLoginLogDao userloginlogdao;

    @Autowired
    StorageQuotaService storageQuotaService;

    @Autowired
    AuditService auditService;

    @Autowired
    auditLogDao auditlogdao;

    @Autowired
    org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Value("${spring.security.oauth2.client.registration.google.client-id:not-configured}")
    private String googleClientId;

    @Value("${app.oauth.enabled:false}")
    private boolean oauthEnabled;

    @Value("${app.company.short-name:NCSCM}")
    private String companyShortName;

    @Value("${app.company.name:National Centre for Sustainable Coastal Management}")
    private String companyName;

    @Value("${app.company.subtitle:Ministry of Environment, Forest and Climate Change, Government of India}")
    private String companySubtitle;

    @Value("${app.company.product-name:NCSCM File Transfer}")
    private String productName;

    @RequestMapping("/")
    public String root() {
        return "redirect:/dashboard";
    }

    @RequestMapping("/home")
    public String home() {
        return "redirect:/dashboard";
    }

    @RequestMapping("/dashboard")
    public String dashboard(Model model) {
        List<uploadFormBean> allTransfers = null;
        List<userBean> allUsers = null;
        try {
            allTransfers = uploadformdao.getAllUploadForms();
        } catch (Exception e) {
            allTransfers = new ArrayList<>();
        }
        try {
            allUsers = userdao.getAllUsers();
        } catch (Exception e) {
            allUsers = new ArrayList<>();
        }

        int totalTransfers = (allTransfers != null) ? allTransfers.size() : 0;
        int totalUsers = (allUsers != null) ? allUsers.size() : 0;

        LocalDateTime now = LocalDateTime.now();
        long activeTransfers = 0;
        List<uploadFormBean> recentTransfers = new ArrayList<>();

        if (allTransfers != null) {
            activeTransfers = allTransfers.stream()
                .filter(t -> t.getExpiretime() == null || t.getExpiretime().isAfter(now))
                .count();

            List<uploadFormBean> reversed = new ArrayList<>(allTransfers);
            Collections.reverse(reversed);
            recentTransfers = reversed.stream().limit(5).collect(Collectors.toList());
        }

        model.addAttribute("totalTransfers", totalTransfers);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("activeTransfers", activeTransfers);
        model.addAttribute("recentTransfers", recentTransfers);
        model.addAttribute("recentLoginLogs", userloginlogdao.getRecentLoginLogs(5));
        model.addAttribute("activeSessionsCount", userloginlogdao.getActiveSessionsCount());

        return "forward:/app/index.html";
    }

    @RequestMapping("/api/dashboard")
    @ResponseBody
    public Map<String, Object> dashboardApi(HttpServletRequest request) {
        List<uploadFormBean> allTransfers;
        List<userBean> allUsers;
        try { allTransfers = uploadformdao.getAllUploadForms(); } catch (Exception e) { allTransfers = new ArrayList<>(); }
        try { allUsers = userdao.getAllUsers(); } catch (Exception e) { allUsers = new ArrayList<>(); }
        boolean admin = isAdmin(request);
        String actor = currentActor(request);
        List<uploadFormBean> transferRows = allTransfers == null ? new ArrayList<uploadFormBean>() : allTransfers;
        List<uploadFormBean> visibleTransfers = transferRows.stream()
                .filter(t -> admin || ownedByCurrentUser(t, request))
                .collect(Collectors.toList());
        LocalDateTime now = LocalDateTime.now();
        List<uploadFormBean> recent = new ArrayList<>(visibleTransfers);
        Collections.reverse(recent);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("totalTransfers", visibleTransfers.size());
        payload.put("totalUsers", admin && allUsers != null ? allUsers.size() : 0);
        payload.put("activeTransfers", visibleTransfers.stream().filter(t -> t.getExpiretime() == null || t.getExpiretime().isAfter(now)).count());
        payload.put("recentTransfers", recent.stream().limit(8).collect(Collectors.toList()));
        List<userLoginLogBean> activityLogs = admin ? userloginlogdao.getRecentLoginLogs(5) : userloginlogdao.getLoginLogsByUsername(actor);
        activityLogs.forEach(log -> log.setIpAddress(null));
        payload.put("recentLoginLogs", activityLogs);
        payload.put("activeSessionsCount", admin ? userloginlogdao.getActiveSessionsCount() : 0);
        payload.put("userStorage", storageQuotaService.getUserStorageAllocation(actor));
        return payload;
    }

    @RequestMapping("/api/me")
    @ResponseBody
    public Map<String, Object> currentUserApi(HttpServletRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        String principalName = request.getUserPrincipal() == null ? "" : request.getUserPrincipal().getName();
        userBean user = userdao.getUserByUsername(principalName);
        if (user == null) user = userdao.getUserByEmail(principalName);
        if (user != null) {
            payload.put("username", user.getUsername());
            payload.put("fullname", user.getFullname());
            payload.put("email", user.getEmail());
            payload.put("role", user.getRoll_());
            payload.put("storage", storageQuotaService.getUserStorageAllocation(user.getUsername()));
        }
        return payload;
    }

    @RequestMapping("/api/config")
    @ResponseBody
    public Map<String, Object> companyConfig() {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("shortName", companyShortName);
        config.put("name", companyName);
        config.put("subtitle", companySubtitle);
        config.put("productName", productName);
        return config;
    }

    @RequestMapping("/api/transfers")
    @ResponseBody
    public List<uploadFormBean> transfersApi(HttpServletRequest request) {
        try {
            List<uploadFormBean> all = uploadformdao.getAllUploadForms();
            if (isAdmin(request)) return all;
            String actor = currentActor(request);
            return all.stream().filter(t -> ownedByCurrentUser(t, request)).collect(Collectors.toList());
        }
        catch (Exception e) { return new ArrayList<>(); }
    }

    @RequestMapping("/api/transfers/{id}")
    @ResponseBody
    public Map<String, Object> transferApi(@PathVariable("id") int id, HttpServletRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        try {
            uploadFormBean transfer = uploadformdao.getUploadFormById(id);
            if (!isAdmin(request) && !ownedByCurrentUser(transfer, request)) {
                payload.put("error", "Transfer not found");
                return payload;
            }
            payload.put("transfer", transfer);
            payload.put("views", uploadformdao.getFileShareViews(id));
            return payload;
        } catch (Exception e) {
            payload.put("error", "Transfer not found");
            return payload;
        }
    }

    @RequestMapping(value = "/api/transfers/{id}/edit", method = {RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH})
    @ResponseBody
    public Map<String, Object> editTransfer(@PathVariable("id") int id,
                                            @org.springframework.web.bind.annotation.RequestParam String subject,
                                            @org.springframework.web.bind.annotation.RequestParam(required = false, defaultValue = "") String description,
                                            @org.springframework.web.bind.annotation.RequestParam(required = false, defaultValue = "") String emailto,
                                            @org.springframework.web.bind.annotation.RequestParam(required = false, defaultValue = "") String emailcc,
                                            @org.springframework.web.bind.annotation.RequestParam(required = false, defaultValue = "") String emailbcc,
                                            @org.springframework.web.bind.annotation.RequestParam(required = false, defaultValue = "false") boolean passwordprotection,
                                            @org.springframework.web.bind.annotation.RequestParam(required = false) String passwordvalue,
                                            @org.springframework.web.bind.annotation.RequestParam(required = false) String expiretime,
                                            HttpServletRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        try {
            uploadFormBean transfer = uploadformdao.getUploadFormById(id);
            if (transfer == null || (!isAdmin(request) && !ownedByCurrentUser(transfer, request))) {
                response.put("ok", false);
                response.put("message", "Only the sender or an administrator can edit this transfer.");
                return response;
            }
            LocalDateTime expiry = (expiretime == null || expiretime.isBlank()) ? null : LocalDateTime.parse(expiretime);
            String storedPassword = passwordprotection ? transfer.getPasswordvalue() : null;
            if (passwordprotection && passwordvalue != null && !passwordvalue.isBlank()) {
                storedPassword = passwordEncoder.encode(passwordvalue);
            }
            uploadformdao.updateTransferDetails(id, emailto, emailcc, emailbcc, subject, description, expiry, passwordprotection, storedPassword);
            auditService.log(request, currentActor(request), "FILE_EDIT", "FILE_TRANSFER", "SUCCESS", "Updated transfer #" + id);
            response.put("ok", true);
            return response;
        } catch (Exception ex) {
            response.put("ok", false);
            response.put("message", "Unable to update this transfer.");
            return response;
        }
    }

    @RequestMapping("/api/users")
    @ResponseBody
    public List<Map<String, Object>> usersApi(HttpServletRequest request) {
        List<Map<String, Object>> safeUsers = new ArrayList<>();
        if (!isAdmin(request)) return safeUsers;
        try {
            for (userBean user : userdao.getAllUsers()) {
                Map<String, Object> safe = new LinkedHashMap<>();
                safe.put("id", user.getId());
                safe.put("username", user.getUsername());
                safe.put("fullname", user.getFullname());
                safe.put("mobile", user.getMobile());
                safe.put("gender", user.getGender());
                safe.put("email", user.getEmail());
                safe.put("roll_", user.getRoll_());
                safeUsers.add(safe);
            }
        } catch (Exception ignored) { }
        return safeUsers;
    }

    @RequestMapping("/api/users/{username}")
    @ResponseBody
    public Map<String, Object> userApi(@PathVariable("username") String username, HttpServletRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (!isAdmin(request)) return payload;
        userBean user = userdao.getUserByUsername(username);
        if (user == null) user = userdao.getUserByEmail(username);
        if (user != null) {
            payload.put("id", user.getId());
            payload.put("username", user.getUsername());
            payload.put("fullname", user.getFullname());
            payload.put("mobile", user.getMobile());
            payload.put("gender", user.getGender());
            payload.put("email", user.getEmail());
            payload.put("roll_", user.getRoll_());
            payload.put("storage", storageQuotaService.getUserStorageAllocation(user.getUsername()));
            payload.put("loginLogs", userloginlogdao.getLoginLogsByUsername(user.getUsername()));
            payload.put("transfers", storageQuotaService.getUserUploadedFiles(user.getUsername()));
        }
        return payload;
    }

    @RequestMapping(value = "/api/users/{username}", method = RequestMethod.DELETE)
    @ResponseBody
    public Map<String, Object> deleteUserApi(@PathVariable("username") String username, HttpServletRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (!isAdmin(request)) {
            response.put("ok", false);
            response.put("message", "Administrator access is required.");
            return response;
        }
        String actor = currentActor(request);
        if (actor.equalsIgnoreCase(username)) {
            response.put("ok", false);
            response.put("message", "You cannot remove your own administrator account.");
            return response;
        }
        userBean target = userdao.getUserByUsername(username);
        if (target == null) target = userdao.getUserByEmail(username);
        if (target == null) {
            response.put("ok", false);
            response.put("message", "User not found.");
            return response;
        }
        if ("admin".equalsIgnoreCase(target.getRoll_())) {
            response.put("ok", false);
            response.put("message", "Administrator accounts cannot be removed from this screen.");
            return response;
        }
        userdao.deleteUser(target.getId());
        auditService.log(request, actor, "USER_DELETE", "USER_DIRECTORY", "SUCCESS", "Removed user " + target.getUsername());
        response.put("ok", true);
        return response;
    }

    @RequestMapping("/api/audit")
    @ResponseBody
    public List<in.res.ncscm.filetransfer.bean.auditLogBean> auditApi(HttpServletRequest request) {
        if (!isAdmin(request)) return new ArrayList<>();
        return auditlogdao.getAllLogs();
    }

    @RequestMapping("/api/login-logs")
    @ResponseBody
    public List<userLoginLogBean> loginLogsApi(HttpServletRequest request) {
        if (!isAdmin(request)) return new ArrayList<>();
        return userloginlogdao.getAllLoginLogs();
    }

    private boolean isAdmin(HttpServletRequest request) {
        if (request == null || request.getUserPrincipal() == null) return false;
        if (request.isUserInRole("ROLE_ADMIN") || request.isUserInRole("admin")) return true;
        userBean user = userdao.getUserByUsername(request.getUserPrincipal().getName());
        if (user == null) user = userdao.getUserByEmail(request.getUserPrincipal().getName());
        return user != null && "admin".equalsIgnoreCase(user.getRoll_());
    }

    private String currentActor(HttpServletRequest request) {
        return request != null && request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : "";
    }

    private boolean ownedByCurrentUser(uploadFormBean transfer, HttpServletRequest request) {
        if (transfer == null || request == null || request.getUserPrincipal() == null) return false;
        String principal = request.getUserPrincipal().getName();
        userBean user = userdao.getUserByUsername(principal);
        if (user == null) user = userdao.getUserByEmail(principal);
        String username = user == null ? principal : user.getUsername();
        String email = user == null ? principal : user.getEmail();
        return storageQuotaService.isOwner(transfer, username, email);
    }

    @RequestMapping("/login")
    public String login(Model model, @org.springframework.web.bind.annotation.RequestParam(value = "next", required = false) String next) {
        String target = (next == null || next.isBlank()) ? "" : "?next=" + java.net.URLEncoder.encode(next, java.nio.charset.StandardCharsets.UTF_8);
        return "redirect:/app/index.html#/login" + target;
    }

    /**
     * Keep the demo profile from falling through to a Whitelabel 404. In a
     * configured production profile Spring Security handles this path before
     * MVC and starts the real Google OAuth flow. The local demo profile gives
     * the presenter a clear return to the login page instead.
     */
    @RequestMapping("/oauth2/authorization/google")
    public String googleAuthorization() {
        if (!oauthEnabled) {
            return "redirect:/app/index.html#/login?oauthError=google-not-configured";
        }
        return "redirect:/login";
    }

    @RequestMapping("/register")
    public String register() {
        return "redirect:/app/index.html#/register";
    }

    @RequestMapping(value = "/saveUser", method = RequestMethod.POST)
    public String saveUser(@ModelAttribute userBean user, RedirectAttributes redirectAttributes, HttpServletRequest request) {
        // Never store the raw password: hash it with BCrypt first.
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        // Public registration creates regular users only. Administrator roles are managed server-side.
        user.setRoll_("users");
        userdao.saveUser(user);
        auditService.log(request, user.getUsername(), "USER_REGISTER", "USER_MGMT", "SUCCESS", "New user registered: " + user.getUsername() + " (" + user.getEmail() + "), Role: " + user.getRoll_());
        redirectAttributes.addFlashAttribute("message", "User registered successfully!");
        return "redirect:/viewdetails";
    }   

    @RequestMapping("/viewdetails")   
    public String viewDetails(Model model) {
        if (model != null) return "redirect:/dashboard#/people";
        model.addAttribute("users", userdao.getAllUsers());
        model.addAttribute("userStorageList", storageQuotaService.getAllUsersStorageAllocations());
        model.addAttribute("userStorageMap", storageQuotaService.getAllUsersStorageAllocationsMap());
        model.addAttribute("userLoginLogsMap", userloginlogdao.getAllLoginLogsGroupedByUsername());
        return "viewdetails";
    }   

    @RequestMapping({"/useroverview", "/userdetails"})
    public String userOverview(@org.springframework.web.bind.annotation.RequestParam(value = "username", required = false) String username,
                               Model model,
                               java.security.Principal principal) {
        if (model != null) return "redirect:/dashboard#/people/" + (username == null ? "" : java.net.URLEncoder.encode(username, java.nio.charset.StandardCharsets.UTF_8));
        String targetUsername = (username != null && !username.trim().isEmpty()) 
                ? username.trim() 
                : (principal != null ? principal.getName() : "test");

        userBean user = userdao.getUserByUsername(targetUsername);
        if (user == null) {
            user = userdao.getUserByEmail(targetUsername);
        }
        if (user == null) {
            user = new userBean();
            user.setUsername(targetUsername);
            user.setFullname(targetUsername);
            user.setEmail(targetUsername + "@ncscm.res.in");
            user.setRoll_("users");
        }

        userStorageAllocationBean storageAlloc = storageQuotaService.getUserStorageAllocation(user.getUsername());
        List<userLoginLogBean> logs = userloginlogdao.getLoginLogsByUsername(user.getUsername());
        List<uploadFormBean> userFiles = storageQuotaService.getUserUploadedFiles(user.getUsername());

        model.addAttribute("targetUser", user);
        model.addAttribute("userStorage", storageAlloc);
        model.addAttribute("loginLogs", logs);
        model.addAttribute("userFiles", userFiles);

        return "useroverview";
    }   

    
}
