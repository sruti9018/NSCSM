package in.res.ncscm.filetransfer.mapping;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import org.springframework.jdbc.core.RowMapper;
import in.res.ncscm.filetransfer.bean.userLoginLogBean;

public class userLoginLogMapping implements RowMapper<userLoginLogBean> {

    @Override
    public userLoginLogBean mapRow(ResultSet rs, int rowNum) throws SQLException {
        userLoginLogBean bean = new userLoginLogBean();
        bean.setId(rs.getInt("id"));
        bean.setUsername(rs.getString("username"));
        bean.setFullname(rs.getString("fullname"));
        bean.setEmail(rs.getString("email"));
        bean.setIpAddress(rs.getString("ip_address"));
        bean.setSessionId(rs.getString("session_id"));

        Timestamp loginTs = rs.getTimestamp("login_time");
        if (loginTs != null) {
            bean.setLoginTime(loginTs.toLocalDateTime());
        }

        Timestamp logoutTs = rs.getTimestamp("logout_time");
        if (logoutTs != null) {
            bean.setLogoutTime(logoutTs.toLocalDateTime());
        }

        bean.setStatus(rs.getString("status"));
        bean.setLoginMethod(rs.getString("login_method"));
        bean.setUserAgent(rs.getString("user_agent"));

        return bean;
    }
}
