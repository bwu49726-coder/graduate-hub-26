package cn.yanzhou.infrastructure.persistence;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.domain.exception.BusinessException;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAttachmentRepository implements AttachmentRepository {
  private final JdbcTemplate jdbc;

  public JdbcAttachmentRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void save(Attachment attachment) {
    jdbc.update(
        "INSERT INTO attachments VALUES(?,?,?,?,NOW())",
        attachment.id(),
        attachment.uploader(),
        attachment.filename(),
        attachment.bytes());
  }

  public Attachment get(String id) {
    return jdbc
        .query(
            "SELECT id,uploader,filename,bytes FROM attachments WHERE id=?",
            (row, index) ->
                new Attachment(
                    row.getString(1), row.getString(2), row.getString(3), row.getBytes(4)),
            id)
        .stream()
        .findFirst()
        .orElseThrow(() -> new BusinessException("附件不存在"));
  }

  public boolean canReference(String id, String uploader, boolean existingReference) {
    return jdbc.queryForObject(
            "SELECT count(*) FROM attachments WHERE id=? AND (uploader=? OR ?)",
            Integer.class,
            id,
            uploader,
            existingReference)
        > 0;
  }
}
