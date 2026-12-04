package in.res.ncscm.filetransfer.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsPasswordService;
import org.springframework.stereotype.Service;

import in.res.ncscm.filetransfer.dao.userDao;

/**
 * Called by Spring Security right after a successful password login when the
 * stored password still needs upgrading (for example, plain text to BCrypt).
 */
@Service
public class DatabaseUserPasswordService implements UserDetailsPasswordService {

    private final userDao userdao;

    public DatabaseUserPasswordService(userDao userdao) {
        this.userdao = userdao;
    }

    @Override
    public UserDetails updatePassword(UserDetails user, String newPassword) {
        userdao.updatePasswordByUsername(user.getUsername(), newPassword);

        return new User(
                user.getUsername(),
                newPassword,
                user.isEnabled(),
                true,
                true,
                true,
                user.getAuthorities());
    }
}
