package in.res.ncscm.filetransfer.service;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import in.res.ncscm.filetransfer.bean.uploadFormBean;
import in.res.ncscm.filetransfer.bean.userBean;
import in.res.ncscm.filetransfer.bean.userStorageAllocationBean;
import in.res.ncscm.filetransfer.dao.uploadFormDao;
import in.res.ncscm.filetransfer.dao.userDao;

@Service
public class StorageQuotaService {

    public static final long QUOTA_PER_USER_BYTES = userStorageAllocationBean.QUOTA_10GB_BYTES;

    @Value("${filetransfer.storage.quota-gb:10}")
    private long configuredQuotaGb;

    private long quotaBytes() {
        return Math.max(1, configuredQuotaGb) * 1024L * 1024L * 1024L;
    }

    @Autowired
    private StorageService storageService;

    @Autowired
    private uploadFormDao uploadformdao;

    @Autowired
    private userDao userdao;

    /**
     * Calculates storage consumption on the file system for a specific user.
     * Checks all uploaded files matching the user's username or email.
     */
    public userStorageAllocationBean getUserStorageAllocation(String usernameOrEmail) {
        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            userStorageAllocationBean guest = new userStorageAllocationBean("Guest", "Guest User", "", 0, 0);
            guest.setQuotaBytes(quotaBytes());
            return guest;
        }

        userBean user = userdao.getUserByUsername(usernameOrEmail);
        if (user == null) {
            user = userdao.getUserByEmail(usernameOrEmail);
        }

        String username = (user != null) ? user.getUsername() : usernameOrEmail;
        String fullname = (user != null && user.getFullname() != null) ? user.getFullname() : username;
        String email = (user != null && user.getEmail() != null) ? user.getEmail() : usernameOrEmail;

        long usedBytes = 0;
        int fileCount = 0;

        try {
            List<uploadFormBean> allForms = uploadformdao.getAllUploadForms();
            if (allForms != null) {
                for (uploadFormBean form : allForms) {
                    if (isOwner(form, username, email)) {
                        String paths = form.getUploadFilePath();
                        if (paths != null && !paths.isBlank()) {
                            for (String rawName : paths.split(",")) {
                                String cleanName = rawName.trim();
                                if (!cleanName.isEmpty()) {
                                    long singleFileSize = 0;
                                    try {
                                        File diskFile = storageService.resolveStoredFile(cleanName).toFile();
                                        if (diskFile.exists() && diskFile.isFile()) {
                                            singleFileSize = diskFile.length();
                                        }
                                    } catch (Exception ex) {
                                        // Ignore missing/unresolvable file
                                    }
                                    if (singleFileSize <= 0 && form.getFileSizeMb() > 0) {
                                        singleFileSize = (long) (form.getFileSizeMb() * 1024.0 * 1024.0);
                                    }
                                    usedBytes += singleFileSize;
                                    fileCount++;
                                }
                            }
                        } else if (form.getFileSizeMb() > 0) {
                            usedBytes += (long) (form.getFileSizeMb() * 1024.0 * 1024.0);
                            fileCount++;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[STORAGE QUOTA] Error calculating storage for " + username + ": " + e.getMessage());
        }

        userStorageAllocationBean allocation = new userStorageAllocationBean(username, fullname, email, usedBytes, fileCount);
        allocation.setQuotaBytes(quotaBytes());
        return allocation;
    }

    /**
     * Calculates storage allocation and usage across all registered users in the directory.
     */
    public List<userStorageAllocationBean> getAllUsersStorageAllocations() {
        List<userStorageAllocationBean> list = new ArrayList<>();
        List<userBean> allUsers = null;

        try {
            allUsers = userdao.getAllUsers();
        } catch (Exception e) {
            allUsers = new ArrayList<>();
        }

        if (allUsers == null || allUsers.isEmpty()) {
            // Fallback for default test user if directory query is empty
            list.add(getUserStorageAllocation("test"));
            return list;
        }

        for (userBean u : allUsers) {
            list.add(getUserStorageAllocation(u.getUsername()));
        }

        return list;
    }

    /**
     * Map of username -> storage allocation bean for fast lookup in user directory tables.
     */
    public java.util.Map<String, userStorageAllocationBean> getAllUsersStorageAllocationsMap() {
        java.util.Map<String, userStorageAllocationBean> map = new java.util.HashMap<>();
        for (userStorageAllocationBean b : getAllUsersStorageAllocations()) {
            map.put(b.getUsername(), b);
        }
        return map;
    }

    /**
     * Verifies whether adding the given bytes would remain within the user's 10 GB allocation.
     */
    public boolean hasSufficientQuota(String usernameOrEmail, long incomingBytes) {
        userStorageAllocationBean alloc = getUserStorageAllocation(usernameOrEmail);
        return (alloc.getUsedBytes() + incomingBytes) <= quotaBytes();
    }

    /**
     * Returns remaining available bytes in the user's 10 GB quota.
     */
    public long getRemainingQuotaBytes(String usernameOrEmail) {
        userStorageAllocationBean alloc = getUserStorageAllocation(usernameOrEmail);
        return alloc.getFreeBytes();
    }

    public List<uploadFormBean> getUserUploadedFiles(String usernameOrEmail) {
        List<uploadFormBean> userFiles = new ArrayList<>();
        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            return userFiles;
        }

        userBean user = userdao.getUserByUsername(usernameOrEmail);
        if (user == null) {
            user = userdao.getUserByEmail(usernameOrEmail);
        }

        String username = (user != null) ? user.getUsername() : usernameOrEmail;
        String email = (user != null && user.getEmail() != null) ? user.getEmail() : usernameOrEmail;

        try {
            List<uploadFormBean> allForms = uploadformdao.getAllUploadForms();
            if (allForms != null) {
                for (uploadFormBean form : allForms) {
                    if (isOwner(form, username, email)) {
                        userFiles.add(form);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[STORAGE QUOTA] Error fetching files for " + username + ": " + e.getMessage());
        }

        return userFiles;
    }

    public boolean isOwner(uploadFormBean form, String username, String email) {
        String from = form.getFromEmail();
        if (from == null || from.isBlank()) return false;
        from = from.trim();
        if (username != null && !username.isBlank()) {
            String u = username.trim();
            if (from.equalsIgnoreCase(u) || from.startsWith(u + "@")) {
                return true;
            }
        }
        if (email != null && !email.isBlank()) {
            String em = email.trim();
            if (from.equalsIgnoreCase(em)) {
                return true;
            }
        }
        return false;
    }
}
