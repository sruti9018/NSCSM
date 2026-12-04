package in.res.ncscm.filetransfer.mapping;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.springframework.jdbc.core.RowMapper;

import in.res.ncscm.filetransfer.bean.userBean;

public class userMapping implements RowMapper<userBean>{

    @Override
    public userBean mapRow(ResultSet rs, int rowNum) throws SQLException {
        userBean user = new userBean();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        user.setPassword(rs.getString("password"));
        user.setFullname(rs.getString("fullname"));
        user.setMobile(rs.getString("mobile"));
        user.setGender(rs.getString("gender"));
        user.setEmail(rs.getString("email"));
        user.setRoll_(rs.getString("roll_"));
        return user;
    }

}
