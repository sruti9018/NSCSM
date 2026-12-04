package in.res.ncscm.filetransfer.mapping;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import org.springframework.jdbc.core.RowMapper;

import in.res.ncscm.filetransfer.bean.auditLogBean;

public class auditLogMapping implements RowMapper<auditLogBean> {

    @Override
    public auditLogBean mapRow(ResultSet rs, int rowNum) throws SQLException {
        auditLogBean log = new auditLogBean();
        log.setId(rs.getInt("id"));
        
        Timestamp ts = rs.getTimestamp("timestamp");
        if (ts != null) {
            log.setTimestamp(ts.toLocalDateTime());
        }
        
        log.setActor(rs.getString("actor"));
        log.setAction(rs.getString("action"));
        log.setModule(rs.getString("module"));
        log.setStatus(rs.getString("status"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setDetails(rs.getString("details"));
        return log;
    }
}

