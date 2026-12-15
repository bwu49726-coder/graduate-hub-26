package cn.yanzhou.infrastructure.persistence;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcNotificationRepository implements NotificationRepository {
  private final JdbcTemplate jdbc;

  public JdbcNotificationRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void notify(String recipient, long id, String title) {
    jdbc.update("INSERT INTO messages(recipient,rid,title) VALUES(?,?,?)", recipient, id, title);
  }

  public List<Notification> messages(String recipient) {
    return jdbc.query(
        "SELECT id,rid,title,seen,DATE_FORMAT(created,'%Y-%m-%d %H:%i') created FROM messages WHERE"
            + " recipient=? ORDER BY id DESC LIMIT 150",
        (row, index) ->
            new Notification(
                row.getLong("id"),
                row.getObject("rid", Long.class),
                row.getString("title"),
                row.getBoolean("seen"),
                row.getString("created")),
        recipient);
  }

  public void markRead(String recipient, long id, boolean seen) {
    jdbc.update(
        "UPDATE messages SET seen=? WHERE recipient=? AND (id=? OR ?=0)", seen, recipient, id, id);
  }
}
