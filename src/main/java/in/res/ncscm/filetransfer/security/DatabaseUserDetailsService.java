package in.res.ncscm.filetransfer.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import in.res.ncscm.filetransfer.bean.userBean;
import in.res.ncscm.filetransfer.dao.userDao;

/**
 * Loads the local username/email and password account for Spring Security's form login.
 */
@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final userDao userdao;

    public DatabaseUserDetailsService(userDao userdao) {
        this.userdao = userdao;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        userBean user = userdao.getUserByUsername(username);
        if (user == null) {
            user = userdao.getUserByEmail(username);
        }
        if (user == null) {
            throw new UsernameNotFoundException("No user found with username or email '" + username + "'");
        }

        return User.withUsername(user.getUsername())
                .password(user.getPassword() == null ? "" : user.getPassword())
                .roles(RoleUtils.normalize(user.getRoll_()))
                .build();
    }
}
