package in.res.ncscm.filetransfer.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import in.res.ncscm.filetransfer.bean.userBean;
import in.res.ncscm.filetransfer.dao.userDao;

class DatabaseUserDetailsServiceTest {

    @Test
    void loadsAccountByEmailWhenUsernameDoesNotMatch() {
        userBean account = new userBean();
        account.setUsername("alice");
        account.setPassword("$2a$encoded-password");
        account.setRoll_("users");

        userDao dao = new userDao(null) {
            @Override
            public userBean getUserByUsername(String username) {
                return null;
            }

            @Override
            public userBean getUserByEmail(String email) {
                return "alice@example.com".equals(email) ? account : null;
            }
        };

        UserDetails details = new DatabaseUserDetailsService(dao).loadUserByUsername("alice@example.com");

        assertEquals("alice", details.getUsername());
        assertEquals("$2a$encoded-password", details.getPassword());
    }
}
