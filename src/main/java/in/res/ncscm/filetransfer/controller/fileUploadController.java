package in.res.ncscm.filetransfer.controller;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import in.res.ncscm.filetransfer.bean.uploadFormBean;
import in.res.ncscm.filetransfer.bean.userBean;
import in.res.ncscm.filetransfer.bean.userLoginLogBean;
import in.res.ncscm.filetransfer.bean.userStorageAllocationBean;
import in.res.ncscm.filetransfer.dao.uploadFormDao;
import in.res.ncscm.filetransfer.dao.userDao;
import in.res.ncscm.filetransfer.dao.userLoginLogDao;
import in.res.ncscm.filetransfer.email.EmailService;
import in.res.ncscm.filetransfer.jms.EmailJmsProducer;
import in.res.ncscm.filetransfer.service.AuditService;
import in.res.ncscm.filetransfer.service.StorageQuotaService;
import in.res.ncscm.filetransfer.service.StorageService;
import jakarta.mail.MessagingException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import in.res.ncscm.filetransfer.bean.fileShareViewBean;
import jakarta.servlet.http.HttpSession;

@Controller 
public class fileUploadController {

    @Autowired 
    userDao userdao;

    @Autowired 
    uploadFormDao uploadformdao;

    @Autowired
    userLoginLogDao userloginlogdao;

    @Autowired 
    EmailService emailService;

    @Autowired
    AuditService auditService;

    @Autowired
    StorageService storageService;

    @Autowired
    StorageQuotaService storageQuotaService;

    @Autowired
    private EmailJmsProducer emailJmsProducer;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @RequestMapping("/uploadform")
    public String uploadForm(org.springframework.ui.Model model, HttpServletRequest request) {
        if (request.getHeader("X-Legacy-UI") == null) return "redirect:/dashboard#/upload";
        String actor = (request.getUserPrincipal() != null) ? request.getUserPrincipal().getName() : "test";
        userStorageAllocationBean alloc = storageQuotaService.getUserStorageAllocation(actor);
        model.addAttribute("userStorage", alloc);

        String currentUserEmail = null;
        userBean user = userdao.getUserByUsername(actor);
        if (user == null) {
            user = userdao.getUserByEmail(actor);
        }
        if (user != null && user.getEmail() != null && !user.getEmail().isBlank()) {
            currentUserEmail = user.getEmail();
        } else if (actor != null && actor.contains("@")) {
            currentUserEmail = actor;
        }
        model.addAttribute("currentUserEmail", currentUserEmail);

        List<userBean> allUsers = userdao.getAllUsers();
        List<String> registeredEmails = new ArrayList<>();
        if (allUsers != null) {
            for (userBean u : allUsers) {
                if (u.getEmail() != null && !u.getEmail().isBlank()) {
                    if (currentUserEmail == null || !u.getEmail().equalsIgnoreCase(currentUserEmail)) {
                        registeredEmails.add(u.getEmail());
                    }
                }
            }
        }
        model.addAttribute("registeredEmails", registeredEmails);
        // Recipients must be entered deliberately by the sender; never prefill a
        // database/demo address into the delivery form.
        model.addAttribute("defaultReceiverEmail", "");

        return "uploadform";
    }   

    @RequestMapping("/multipleupload")
    public String multipleUpload(org.springframework.ui.Model model, HttpServletRequest request) {
        if (request.getHeader("X-Legacy-UI") == null) return "redirect:/dashboard#/multiple-upload";
        String actor = (request.getUserPrincipal() != null) ? request.getUserPrincipal().getName() : "test";
        userStorageAllocationBean alloc = storageQuotaService.getUserStorageAllocation(actor);
        model.addAttribute("userStorage", alloc);

        String currentUserEmail = null;
        userBean user = userdao.getUserByUsername(actor);
        if (user == null) {
            user = userdao.getUserByEmail(actor);
        }
        if (user != null && user.getEmail() != null && !user.getEmail().isBlank()) {
            currentUserEmail = user.getEmail();
        } else if (actor != null && actor.contains("@")) {
            currentUserEmail = actor;
        }
        model.addAttribute("currentUserEmail", currentUserEmail);

        List<userBean> allUsers = userdao.getAllUsers();
        List<String> registeredEmails = new ArrayList<>();
        if (allUsers != null) {
            for (userBean u : allUsers) {
                if (u.getEmail() != null && !u.getEmail().isBlank()) {
                    if (currentUserEmail == null || !u.getEmail().equalsIgnoreCase(currentUserEmail)) {
                        registeredEmails.add(u.getEmail());
                    }
                }
            }
        }
        model.addAttribute("registeredEmails", registeredEmails);
        // Recipients must be entered deliberately by the sender; never prefill a
        // database/demo address into the delivery form.
        model.addAttribute("defaultReceiverEmail", "");

        return "multipleupload";
    }

    @RequestMapping(value = "/uploadformsubmit", method = RequestMethod.POST)
    public String uploadFormSubmit(@ModelAttribute uploadFormBean uploadForm, 
                                   @RequestParam(value = "file", required = false) MultipartFile file,
                                   @RequestParam(value = "files", required = false) MultipartFile[] files,
                                   @RequestParam(value = "scheduleDelayMinutes", required = false, defaultValue = "0") long scheduleDelayMinutes,
                                   @RequestParam(value = "scheduleAt", required = false, defaultValue = "") String scheduleAt,
                                   RedirectAttributes redirectAttributes,
                                   HttpServletRequest request) throws MessagingException {   
        
        String actor = (uploadForm.getFromEmail() != null && !uploadForm.getFromEmail().trim().isEmpty()) 
                       ? uploadForm.getFromEmail().trim() : "Portal User";

        // The authenticated account is the owner of the stored payload. Do not trust a
        // browser-supplied sender address, otherwise storage totals and ownership checks
        // can be assigned to a different user.
        if (request.getUserPrincipal() != null) {
            userBean authenticatedUser = userdao.getUserByUsername(request.getUserPrincipal().getName());
            if (authenticatedUser == null) authenticatedUser = userdao.getUserByEmail(request.getUserPrincipal().getName());
            if (authenticatedUser != null && authenticatedUser.getEmail() != null && !authenticatedUser.getEmail().isBlank()) {
                uploadForm.setFromEmail(authenticatedUser.getEmail());
                actor = authenticatedUser.getUsername();
            }
        }

        // Handle if multiple files were passed or single file
        MultipartFile[] filesToProcess = null;
        if (files != null && files.length > 0 && !files[0].isEmpty()) {
            filesToProcess = files;
        } else if (file != null && !file.isEmpty()) {
            filesToProcess = new MultipartFile[] { file };
        }

        if (filesToProcess == null || filesToProcess.length == 0) {
            auditService.log(request, actor, "FILE_UPLOAD", "FILE_TRANSFER", "FAILED", "Upload rejected: No file provided");
            redirectAttributes.addFlashAttribute("error", "File is empty. Please select a file to upload.");
            return "redirect:/uploadform";
        }

        // 10 GB Storage Quota Enforcement per user
        long incomingBytes = 0;
        for (MultipartFile f : filesToProcess) {
            if (f != null && !f.isEmpty()) {
                incomingBytes += f.getSize();
            }
        }

        String userIdentifier = actor;
        if (request.getUserPrincipal() != null && !request.getUserPrincipal().getName().isBlank()) {
            userIdentifier = request.getUserPrincipal().getName();
        }

        if (!storageQuotaService.hasSufficientQuota(userIdentifier, incomingBytes)) {
            userStorageAllocationBean alloc = storageQuotaService.getUserStorageAllocation(userIdentifier);
            String quotaMsg = "Storage Quota Exceeded: 10 GB allocated per user. Current usage: " 
                + alloc.getFormattedUsed() + " / 10.00 GB. Upload size: " 
                + userStorageAllocationBean.formatBytes(incomingBytes) + ". Transfer blocked.";
            auditService.log(request, actor, "FILE_UPLOAD", "FILE_TRANSFER", "QUOTA_EXCEEDED", quotaMsg);
            redirectAttributes.addFlashAttribute("error", quotaMsg);
            boolean isMultiple = request.getServletPath() != null && request.getServletPath().contains("multiple");
            return "redirect:" + (isMultiple ? "/multipleupload" : "/uploadform");
        }

        try {
            File directory = storageService.getUploadDirectory().toFile();
            if (!directory.exists()) {
                directory.mkdirs();
            }

            StringBuilder fileNames = new StringBuilder();
            List<String> fileNameList = new ArrayList<>();
            List<String> filePathList = new ArrayList<>();
            Set<String> processedFileNames = new HashSet<>();
            double totalSizeMb = 0.0;
            String primaryFileType = "FILE";

            for (MultipartFile f : filesToProcess) {
                if (!f.isEmpty()) {
                    File destFile = storageService.resolveStoredFile(f.getOriginalFilename()).toFile();
                    String fileName = destFile.getName();
                    if (!processedFileNames.add(fileName)) {
                        continue;
                    }
                    f.transferTo(destFile);

                    if (fileNames.length() > 0) fileNames.append(", ");
                    fileNames.append(fileName);
                    fileNameList.add(fileName);
                    filePathList.add(destFile.getPath());

                    double sizeMb = Math.round((f.getSize() / (1024.0 * 1024.0)) * 100.0) / 100.0;
                    if (sizeMb <= 0.0) sizeMb = 0.01;
                    totalSizeMb += sizeMb;

                    String ext = fileName.contains(".") ? fileName.substring(fileName.lastIndexOf(".") + 1).toUpperCase() : "FILE";
                    primaryFileType = ext;
                }
            }

            uploadFormBean entry = new uploadFormBean();
            entry.setShareType(uploadForm.getShareType());
            entry.setFromEmail(uploadForm.getFromEmail());
            entry.setEmailto(uploadForm.getEmailto());
            entry.setEmailcc(uploadForm.getEmailcc());
            entry.setEmailbcc(uploadForm.getEmailbcc());
            entry.setSubjectto(uploadForm.getSubjectto());
            entry.setDescription(uploadForm.getDescription());
            entry.setExpiretime(uploadForm.getExpiretime());
            entry.setPasswordprotection(uploadForm.isPasswordprotection());
            if (uploadForm.isPasswordprotection() && uploadForm.getPasswordvalue() != null && !uploadForm.getPasswordvalue().isBlank()) {
                entry.setPasswordvalue(passwordEncoder.encode(uploadForm.getPasswordvalue()));
            }
            entry.setUploadFilePath(fileNames.toString());
            entry.setFileType(fileNameList.size() > 1 ? "ARCHIVE (" + fileNameList.size() + ")" : primaryFileType);
            entry.setFileSizeMb(Math.round(totalSizeMb * 100.0) / 100.0);
            entry.setUploadDate(java.time.LocalDateTime.now());

            int savedId = uploadformdao.saveUploadForm(entry);

            // Set file list, ID, type and size on the form for the email template & JMS
            uploadForm.setId(savedId);
            uploadForm.setShareToken(entry.getShareToken());
            uploadForm.setUploadFilePath(fileNames.toString());
            uploadForm.setFileType(entry.getFileType());
            uploadForm.setFileSizeMb(entry.getFileSizeMb());

            // Enqueue email transfer notification to JMS Queue (asynchronous worker processing)
            try {
                long effectiveDelay = Math.max(0, scheduleDelayMinutes);
                if ("custom".equalsIgnoreCase(scheduleAt) == false && scheduleAt != null && !scheduleAt.isBlank()) {
                    try {
                        effectiveDelay = Math.max(0, java.time.Duration.between(java.time.LocalDateTime.now(), java.time.LocalDateTime.parse(scheduleAt)).toMinutes());
                    } catch (Exception ignored) { }
                }
                emailJmsProducer.sendEmailToQueue(uploadForm, fileNameList, filePathList, effectiveDelay);
                System.out.println("[EMAIL JMS] Enqueued transfer notification to JMS broker for: " + uploadForm.getEmailto());
            } catch (Exception ex) {
                System.err.println("[EMAIL JMS ERROR] Failed to enqueue to JMS, falling back to direct delivery: " + ex.getMessage());
                try {
                    emailService.sendTransferNotification(uploadForm, fileNameList, filePathList);
                } catch (Exception directEx) {
                    System.err.println("[EMAIL DIRECT ERROR] Direct notification failed: " + directEx.getMessage());
                }
            }

            // Send asynchronous upload confirmation alert to sender
            try {
                emailService.sendUploadConfirmationAlert(uploadForm, fileNameList);
            } catch (Exception ex) {
                System.err.println("[UPLOAD ALERT ERROR] Could not dispatch confirmation alert to sender: " + ex.getMessage());
            }

            String auditNarrative = "Dispatched " + fileNameList.size() + " file(s) [" + fileNames.toString() + "] to recipient: " 
                + uploadForm.getEmailto() + (uploadForm.isPasswordprotection() ? " (Encrypted/Password Protected)" : "");
            auditService.log(request, actor, "FILE_UPLOAD", "FILE_TRANSFER", "SUCCESS", auditNarrative);

            redirectAttributes.addFlashAttribute("message", "File(s) uploaded successfully: " + fileNames.toString());

        } catch (IOException e) {
            e.printStackTrace();
            auditService.log(request, actor, "FILE_UPLOAD", "FILE_TRANSFER", "FAILED", "I/O error during file write: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", "Failed to save file: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            auditService.log(request, actor, "FILE_UPLOAD", "FILE_TRANSFER", "FAILED", "Upload rejected: " + e.getMessage());
            redirectAttributes.addFlashAttribute("error", "Invalid file name: " + e.getMessage());
        }

        return "redirect:/viewfile";
    }

    @RequestMapping(value = "/multipleuploadsubmit", method = RequestMethod.POST)
    public String multipleUploadSubmit(@ModelAttribute uploadFormBean uploadForm, 
                                       @RequestParam(value = "files", required = false) MultipartFile[] files,
                                       @RequestParam(value = "file", required = false) MultipartFile file,
                                       @RequestParam(value = "scheduleDelayMinutes", required = false, defaultValue = "0") long scheduleDelayMinutes,
                                       @RequestParam(value = "scheduleAt", required = false, defaultValue = "") String scheduleAt,
                                       RedirectAttributes redirectAttributes,
                                       HttpServletRequest request) throws MessagingException {
        return uploadFormSubmit(uploadForm, file, files, scheduleDelayMinutes, scheduleAt, redirectAttributes, request);
    }

    @RequestMapping("/viewfile")
    public String viewUploadFormDetails(Model model, HttpSession session, HttpServletRequest request) {  
        if (request.getHeader("X-Legacy-UI") == null) return "redirect:/dashboard#/transfers";
        String actor = (session != null && session.getAttribute("username") != null) 
            ? session.getAttribute("username").toString() 
            : (request.getUserPrincipal() != null ? request.getUserPrincipal().getName() : null);
        boolean isAdmin = false;
        if (actor != null) {
            userBean u = userdao.getUserByUsername(actor);
            if (u == null) u = userdao.getUserByEmail(actor);
            if (u != null && "admin".equalsIgnoreCase(u.getRoll_())) {
                isAdmin = true;
            }
        }
        if (request.isUserInRole("ROLE_admin") || request.isUserInRole("admin")) {
            isAdmin = true;
        }
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("currentUser", actor);

        java.util.Map<String, String> userEmailToUsername = new java.util.HashMap<>();
        try {
            List<userBean> allUsers = userdao.getAllUsers();
            if (allUsers != null) {
                for (userBean u : allUsers) {
                    if (u.getEmail() != null) userEmailToUsername.put(u.getEmail().toLowerCase().trim(), u.getUsername());
                    if (u.getUsername() != null) userEmailToUsername.put(u.getUsername().toLowerCase().trim(), u.getUsername());
                }
            }
        } catch (Exception ignored) {}
        model.addAttribute("userEmailToUsername", userEmailToUsername);

        model.addAttribute("uploadForms", uploadformdao.getAllUploadForms());
        return "viewfile";
    }

    @RequestMapping("/viewsinglefile/{id}")
    public String viewUploadFormDetails(@PathVariable("id") int id, Model model) {  
        if (model != null && id >= 0) return "redirect:/dashboard#/transfers/" + id;
        uploadFormBean form = uploadformdao.getUploadFormById(id);
        model.addAttribute("form", form);
        if (form != null && form.getFromEmail() != null && !form.getFromEmail().trim().isEmpty()) {
            String from = form.getFromEmail().trim();
            userBean user = userdao.getUserByEmail(from);
            if (user == null) {
                user = userdao.getUserByUsername(from);
            }
            if (user != null) {
                model.addAttribute("targetUser", user);
            }
        }
        return "viewsinglefile";
    }

    // Public Coss UI Recipient Share Portal endpoint: allows downloading payload via secure link
    @RequestMapping("/share/{token}")
    public String viewSharedTransfer(@PathVariable("token") String token, Model model, HttpServletRequest request) {
        uploadFormBean form = null;
        try {
            form = uploadformdao.getUploadFormByShareToken(token);
            if (form == null && token.matches("\\d+")) {
                form = uploadformdao.getUploadFormById(Integer.parseInt(token));
                if (form != null && form.getShareToken() != null) {
                    return "redirect:/share/" + form.getShareToken();
                }
            }
        } catch (Exception ex) {
            // Not found
        }

        if (form == null) {
            model.addAttribute("notFound", true);
            model.addAttribute("isExpired", false);
            return "sharefile";
        }

        if (!canAccessTransfer(form, request, true) && !canAccessPublicShare(form, token)) {
            return "redirect:/login?next=/share/" + token;
        }

        // Record receiver visit timestamp and details
        try {
            String ip = request.getHeader("X-Forwarded-For");
            if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
                ip = request.getRemoteAddr();
            } else if (ip.contains(",")) {
                ip = ip.split(",")[0].trim();
            }
            String userAgent = request.getHeader("User-Agent");
            uploadformdao.recordFileShareView(form.getId(), ip, userAgent);
            auditService.logFromSession(null, request, "Recipient (" + form.getEmailto() + ")", 
                    "FILE_SHARE_VIEW", "PUBLIC_SHARE", "SUCCESS", 
                    "Receiver opened shared file transfer #" + form.getId() + " (" + form.getSubjectto() + ") from IP " + ip);
        } catch (Exception ex) {
            System.err.println("[VIEW TRACKING ERROR] " + ex.getMessage());
        }

        boolean isExpired = form.getExpiretime() != null && java.time.LocalDateTime.now().isAfter(form.getExpiretime());
        model.addAttribute("notFound", false);
        model.addAttribute("form", form);
        model.addAttribute("isExpired", isExpired);

        // Extract and resolve files
        List<Map<String, Object>> filesList = new ArrayList<>();
        Set<String> displayedFileNames = new HashSet<>();
        if (form.getUploadFilePath() != null && !form.getUploadFilePath().isBlank()) {
            for (String single : form.getUploadFilePath().split(",")) {
                String fn = single.trim();
                if (!fn.isEmpty() && displayedFileNames.add(fn)) {
                    Map<String, Object> fileMap = new HashMap<>();
                    fileMap.put("name", fn);
                    File f = storageService.resolveStoredFile(fn).toFile();
                    boolean exists = f.exists();
                    fileMap.put("exists", exists);
                    long bytes = exists ? f.length() : 0;
                    double mb = Math.round((bytes / (1024.0 * 1024.0)) * 100.0) / 100.0;
                    if (mb <= 0.0 && bytes > 0) mb = 0.01;
                    fileMap.put("sizeFormatted", (mb > 0) ? mb + " MB" : form.getFormattedFileSize());
                    String ext = fn.contains(".") ? fn.substring(fn.lastIndexOf(".") + 1).toUpperCase() : "FILE";
                    fileMap.put("type", ext);
                    filesList.add(fileMap);
                }
            }
        }
        model.addAttribute("filesList", filesList);
        model.addAttribute("filesCount", filesList.size());

        return "sharefile";
    }

    @RequestMapping(value = "/share/{token}/unlock", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> unlockSharedTransfer(@PathVariable("token") String token,
                                                     @RequestParam("password") String password,
                                                     HttpServletRequest request,
                                                     HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        try {
            uploadFormBean form = uploadformdao.getUploadFormByShareToken(token);
            if (form == null && token.matches("\\d+")) form = uploadformdao.getUploadFormById(Integer.parseInt(token));
            if (form == null || (!canAccessTransfer(form, request, true) && !canAccessPublicShare(form, token))) {
                response.put("ok", false);
                response.put("message", "You are not authorized to access this transfer.");
                return response;
            }
            boolean valid = form.isPasswordprotection() && form.getPasswordvalue() != null
                    && password != null && passwordEncoder.matches(password, form.getPasswordvalue());
            if (valid) {
                session.setAttribute("share-unlocked-" + form.getId(), Boolean.TRUE);
            }
            response.put("ok", valid);
            response.put("message", valid ? "Unlocked" : "Incorrect passphrase.");
            return response;
        } catch (Exception ex) {
            response.put("ok", false);
            response.put("message", "Unable to unlock this transfer.");
            return response;
        }
    }

    @RequestMapping(value = "/deletefile/{id}", method = {RequestMethod.GET, RequestMethod.POST})
    public String deleteUploadForm(@PathVariable("id") int id,
                                   RedirectAttributes redirectAttributes,
                                   HttpSession session,
                                   HttpServletRequest request) {
        try {
            uploadFormBean form = uploadformdao.getUploadFormById(id);
            if (form != null) {
                String actor = "Portal User";
                if (session != null && session.getAttribute("username") != null) {
                    actor = session.getAttribute("username").toString();
                } else if (request.getUserPrincipal() != null) {
                    actor = request.getUserPrincipal().getName();
                }

                boolean isAdmin = false;
                userBean currentUser = userdao.getUserByUsername(actor);
                if (currentUser == null) {
                    currentUser = userdao.getUserByEmail(actor);
                }
                if (currentUser != null && "admin".equalsIgnoreCase(currentUser.getRoll_())) {
                    isAdmin = true;
                }
                if (request.isUserInRole("ROLE_admin") || request.isUserInRole("admin")) {
                    isAdmin = true;
                }

                boolean owner = false;
                if (request.getUserPrincipal() != null) {
                    userBean ownerUser = userdao.getUserByUsername(request.getUserPrincipal().getName());
                    if (ownerUser == null) ownerUser = userdao.getUserByEmail(request.getUserPrincipal().getName());
                    if (ownerUser != null) {
                        owner = storageQuotaService.isOwner(form, ownerUser.getUsername(), ownerUser.getEmail());
                    }
                }
                if (!isAdmin && !owner) {
                    redirectAttributes.addFlashAttribute("error", "Only the sender or an administrator can delete this transfer.");
                    return "redirect:/dashboard#/transfers";
                }

                String storedName = form.getUploadFilePath();
                if (storedName != null && !storedName.trim().isEmpty()) {
                    for (String single : storedName.split(",")) {
                        String trimmed = single.trim();
                        if (!trimmed.isEmpty()) {
                            try {
                                storageService.deleteStoredFile(trimmed);
                            } catch (Exception ex) {
                                // ignore if file already missing from disk
                            }
                        }
                    }
                }
                uploadformdao.deleteUploadFormById(id);
                String auditNote = (isAdmin ? "Admin (" + actor + ")" : "User (" + actor + ")") 
                        + " deleted file transfer #" + id + " sent by " + form.getFromEmail() 
                        + " (" + (storedName != null ? storedName : "") + ")";
                auditService.logFromSession(session, request, actor, "FILE_DELETE", "FILE_TRANSFER", "SUCCESS", auditNote);
                redirectAttributes.addFlashAttribute("message", "File transfer #" + id + " sent by " + form.getFromEmail() + " was successfully deleted.");
            } else {
                redirectAttributes.addFlashAttribute("error", "Transfer record #" + id + " not found.");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Could not delete transfer record #" + id + ": " + e.getMessage());
        }
        String referer = request.getHeader("Referer");
        if (referer != null && (referer.contains("/useroverview") || referer.contains("/userdetails") || referer.contains("/viewdetails"))) {
            return "redirect:" + referer;
        }
        return "redirect:/viewfile";
    }

    // Endpoint to stream/view or download files directly
    @RequestMapping("/download")
    public ResponseEntity<Resource> downloadFile(@RequestParam("file") String fileName,
                                                 @RequestParam(value = "share", required = false) String shareToken,
                                                 HttpSession session,
                                                 HttpServletRequest request) {
        try {
            List<uploadFormBean> matchingForms = uploadformdao.getUploadFormsByFileName(fileName);
            boolean authorized = false;
            for (uploadFormBean form : matchingForms) {
                if ((canAccessTransfer(form, request, true) || canAccessPublicShare(form, shareToken))
                        && (!form.isPasswordprotection() || Boolean.TRUE.equals(session.getAttribute("share-unlocked-" + form.getId())))) {
                    authorized = true;
                    break;
                }
            }
            if (!authorized) {
                auditService.logFromSession(session, request, "Portal User", "FILE_DOWNLOAD", "FILE_TRANSFER", "FAILED",
                        "Download rejected for unauthorized or locked file: " + fileName);
                return ResponseEntity.status(403).build();
            }
            File targetFile = storageService.resolveStoredFile(fileName).toFile();
            if (!targetFile.exists()) {
                auditService.logFromSession(session, request, "Portal User", "FILE_DOWNLOAD", "FILE_TRANSFER", "FAILED",
                        "Download requested for missing file: " + fileName);
                return ResponseEntity.notFound().build();
            }

            Resource resource = new UrlResource(targetFile.toURI());
            if (!resource.exists() || !resource.isReadable()) {
                auditService.logFromSession(session, request, "Portal User", "FILE_DOWNLOAD", "FILE_TRANSFER", "FAILED",
                        "Download rejected for unreadable file: " + fileName);
                return ResponseEntity.notFound().build();
            }

            String contentType = null;
            try {
                contentType = Files.probeContentType(targetFile.toPath());
            } catch (IOException e) {
                // Ignore probe error
            }

            if (contentType == null) {
                contentType = "application/octet-stream";
            }

            auditService.logFromSession(session, request, "Portal User", "FILE_DOWNLOAD", "FILE_TRANSFER", "SUCCESS",
                    "Downloaded file: " + targetFile.getName());

            // Send asynchronous download alert to file uploader
            try {
                List<uploadFormBean> forms = uploadformdao.getUploadFormsByFileName(targetFile.getName());
                if (forms != null && !forms.isEmpty()) {
                    uploadFormBean f = forms.get(0);
                    String uploader = f.getFromEmail();
                    if (uploader != null && !uploader.isBlank() && uploader.contains("@")) {
                        String dlUser = (session != null && session.getAttribute("username") != null)
                                ? session.getAttribute("username").toString()
                                : "Authorized Recipient";
                        String dlIp = request.getRemoteAddr();
                        String dlAgent = request.getHeader("User-Agent");
                        emailService.sendDownloadAlert(uploader, f.getSubjectto(), targetFile.getName(), dlUser, dlIp, dlAgent, f.getExpiretime());
                    }
                }
            } catch (Exception dlEx) {
                System.err.println("[DOWNLOAD ALERT ERROR] Failed to send download alert: " + dlEx.getMessage());
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + targetFile.getName() + "\"")
                    .body(resource);

        } catch (IllegalArgumentException e) {
            auditService.logFromSession(session, request, "Portal User", "FILE_DOWNLOAD", "FILE_TRANSFER", "FAILED",
                    "Download rejected for invalid file name '" + fileName + "': " + e.getMessage());
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            e.printStackTrace();
            auditService.logFromSession(session, request, "Portal User", "FILE_DOWNLOAD", "FILE_TRANSFER", "FAILED",
                    "Download failed for file '" + fileName + "': " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    private boolean canAccessTransfer(uploadFormBean form, HttpServletRequest request, boolean allowSender) {
        if (form == null || request == null || request.getUserPrincipal() == null) return false;
        if (request.isUserInRole("ROLE_ADMIN") || request.isUserInRole("admin")) return true;
        String principalName = request.getUserPrincipal().getName();
        userBean current = userdao.getUserByUsername(principalName);
        if (current == null) current = userdao.getUserByEmail(principalName);
        if (current != null && "admin".equalsIgnoreCase(current.getRoll_())) return true;
        String currentEmail = current != null ? current.getEmail() : principalName;
        String currentUsername = current != null ? current.getUsername() : principalName;
        boolean recipient = containsAddress(form.getEmailto(), currentEmail) || containsAddress(form.getEmailto(), currentUsername);
        boolean sender = allowSender && (containsAddress(form.getFromEmail(), currentEmail) || containsAddress(form.getFromEmail(), currentUsername));
        return recipient || sender;
    }

    private boolean canAccessPublicShare(uploadFormBean form, String shareToken) {
        return form != null && shareToken != null && !shareToken.isBlank()
                && shareToken.equals(form.getShareToken());
    }

    private boolean containsAddress(String raw, String value) {
        if (raw == null || value == null) return false;
        for (String item : raw.split("[,;]+")) {
            if (item.trim().equalsIgnoreCase(value.trim())) return true;
        }
        return false;
    }

    // Endpoint to package multiple or all selected files into a single ZIP archive
    @RequestMapping(value = "/download-zip", method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<byte[]> downloadFilesAsZip(@RequestParam(value = "files", required = false) List<String> fileNames,
                                                     @RequestParam(value = "all", required = false, defaultValue = "false") boolean all,
                                                     @RequestParam(value = "share", required = false) String shareToken,
                                                     HttpSession session,
                                                     HttpServletRequest request) {
        try {
            List<String> targets = new ArrayList<>();

            if (all) {
                if (!isAdminRequest(request)) return ResponseEntity.status(403).build();
                List<uploadFormBean> allForms = uploadformdao.getAllUploadForms();
                if (allForms != null) {
                    for (uploadFormBean f : allForms) {
                        if (f.getUploadFilePath() != null && !f.getUploadFilePath().isBlank()) {
                            for (String p : f.getUploadFilePath().split(",")) {
                                String clean = p.trim();
                                if (!clean.isEmpty() && canDownloadFile(clean, session, request, shareToken) && !targets.contains(clean)) {
                                    targets.add(clean);
                                }
                            }
                        }
                    }
                }
            } else if (fileNames != null) {
                for (String fName : fileNames) {
                    if (fName != null && !fName.isBlank()) {
                        for (String p : fName.split(",")) {
                            String clean = p.trim();
                            if (!clean.isEmpty() && canDownloadFile(clean, session, request, shareToken) && !targets.contains(clean)) {
                                targets.add(clean);
                            }
                        }
                    }
                }
            }

            if (targets.isEmpty()) {
                auditService.logFromSession(session, request, "Portal User", "BATCH_DOWNLOAD_ZIP", "FILE_TRANSFER", "FAILED",
                        "Zip download rejected: no files selected");
                return ResponseEntity.badRequest().build();
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ZipOutputStream zos = new ZipOutputStream(baos);
            Set<String> addedNames = new HashSet<>();
            int count = 0;

            for (String fileName : targets) {
                try {
                    File file = storageService.resolveStoredFile(fileName).toFile();
                    if (file.exists() && file.isFile()) {
                        String entryName = file.getName();
                        if (!addedNames.add(entryName)) {
                            entryName = count + "_" + entryName;
                        }
                        ZipEntry zipEntry = new ZipEntry(entryName);
                        zos.putNextEntry(zipEntry);
                        Files.copy(file.toPath(), zos);
                        zos.closeEntry();
                        count++;
                    }
                } catch (Exception ex) {
                    System.err.println("[ZIP DOWNLOAD] Skipping missing file: " + fileName + " (" + ex.getMessage() + ")");
                }
            }

            zos.finish();
            zos.close();

            if (count == 0) {
                auditService.logFromSession(session, request, "Portal User", "BATCH_DOWNLOAD_ZIP", "FILE_TRANSFER", "FAILED",
                        "Zip download failed: none of the requested files exist on disk");
                return ResponseEntity.notFound().build();
            }

            auditService.logFromSession(session, request, "Portal User", "BATCH_DOWNLOAD_ZIP", "FILE_TRANSFER", "SUCCESS",
                    "Generated ZIP archive containing " + count + " file(s)");

            // Send asynchronous batch download alerts to respective file owners
            try {
                Map<String, List<String>> uploaderToFiles = new HashMap<>();
                Map<String, uploadFormBean> uploaderToForm = new HashMap<>();
                for (String tName : targets) {
                    List<uploadFormBean> forms = uploadformdao.getUploadFormsByFileName(tName);
                    if (forms != null && !forms.isEmpty()) {
                        uploadFormBean f = forms.get(0);
                        String upEmail = f.getFromEmail();
                        if (upEmail != null && !upEmail.isBlank() && upEmail.contains("@")) {
                            uploaderToFiles.computeIfAbsent(upEmail, k -> new ArrayList<>()).add(tName);
                            uploaderToForm.putIfAbsent(upEmail, f);
                        }
                    }
                }
                String dlUser = (session != null && session.getAttribute("username") != null)
                        ? session.getAttribute("username").toString()
                        : "Authorized Recipient";
                String dlIp = request.getRemoteAddr();
                String dlAgent = request.getHeader("User-Agent");
                for (Map.Entry<String, List<String>> entry : uploaderToFiles.entrySet()) {
                    String upEmail = entry.getKey();
                    List<String> files = entry.getValue();
                    uploadFormBean f = uploaderToForm.get(upEmail);
                    emailService.sendBatchDownloadAlert(upEmail, f != null ? f.getSubjectto() : "File Transfer", files, dlUser, dlIp, dlAgent, f != null ? f.getExpiretime() : null);
                }
            } catch (Exception zipAlertEx) {
                System.err.println("[ZIP DOWNLOAD ALERT ERROR] Failed to send zip download alerts: " + zipAlertEx.getMessage());
            }

            String zipFileName = "NCSCM-Payloads-Archive.zip";

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/zip"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + zipFileName + "\"")
                    .body(baos.toByteArray());

        } catch (Exception e) {
            e.printStackTrace();
            auditService.logFromSession(session, request, "Portal User", "BATCH_DOWNLOAD_ZIP", "FILE_TRANSFER", "FAILED",
                    "Zip generation error: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    private boolean isAdminRequest(HttpServletRequest request) {
        if (request == null || request.getUserPrincipal() == null) return false;
        if (request.isUserInRole("ROLE_ADMIN") || request.isUserInRole("admin")) return true;
        userBean user = userdao.getUserByUsername(request.getUserPrincipal().getName());
        if (user == null) user = userdao.getUserByEmail(request.getUserPrincipal().getName());
        return user != null && "admin".equalsIgnoreCase(user.getRoll_());
    }

    private boolean canDownloadFile(String fileName, HttpSession session, HttpServletRequest request) {
        return canDownloadFile(fileName, session, request, null);
    }

    private boolean canDownloadFile(String fileName, HttpSession session, HttpServletRequest request, String shareToken) {
        for (uploadFormBean form : uploadformdao.getUploadFormsByFileName(fileName)) {
            if ((canAccessTransfer(form, request, true) || canAccessPublicShare(form, shareToken))
                    && (!form.isPasswordprotection() || Boolean.TRUE.equals(session.getAttribute("share-unlocked-" + form.getId())))) return true;
        }
        return false;
    }
}
