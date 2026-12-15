package cn.yanzhou.infrastructure.persistence;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAuditRepository implements AuditRepository {
  private final JdbcTemplate jdbc;

  public JdbcAuditRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void event(long id, String actor, String action, String note) {
    jdbc.update(
        "INSERT INTO events(rid,actor,action,note) VALUES (?,?,?,?)", id, actor, action, note);
  }

  public List<AuditEvent> history(long id) {
    return jdbc.query(
        "SELECT actor,action,note,DATE_FORMAT(happened,'%Y-%m-%d %H:%i') happened FROM events WHERE"
            + " rid=? ORDER BY id",
        (row, index) ->
            new AuditEvent(row.getString(1), row.getString(2), row.getString(3), row.getString(4)),
        id);
  }

  public void alignDemoDates() {
    jdbc.update("UPDATE events ev JOIN records r ON ev.rid=r.id SET ev.happened=r.created");
  }
}
