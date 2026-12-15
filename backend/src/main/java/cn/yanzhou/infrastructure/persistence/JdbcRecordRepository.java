package cn.yanzhou.infrastructure.persistence;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.infrastructure.serialization.JacksonDocumentCodec;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcRecordRepository implements RecordRepository {
  private final JdbcTemplate jdbc;
  private final JacksonDocumentCodec codec;
  private final RowMapper<BusinessRecord> mapper;

  public JdbcRecordRepository(JdbcTemplate jdbc, JacksonDocumentCodec codec) {
    this.jdbc = jdbc;
    this.codec = codec;
    mapper =
        (row, index) ->
            new BusinessRecord(
                row.getLong("id"),
                row.getString("kind"),
                row.getString("owner"),
                codec.read(row.getString("content"), new TypeReference<Map<String, String>>() {}),
                row.getString("state"),
                codec.read(row.getString("steps"), new TypeReference<List<String>>() {}),
                row.getInt("stage"),
                row.getInt("version"),
                row.getBoolean("removed"),
                row.getString("created"),
                row.getString("updated"));
  }

  public List<BusinessRecord> records(String kind) {
    return jdbc.query(
        "SELECT * FROM records WHERE kind=? AND removed=0 ORDER BY id DESC", mapper, kind);
  }

  public List<BusinessRecord> all() {
    return jdbc.query(
        "SELECT * FROM records WHERE removed=0 ORDER BY updated DESC,id DESC", mapper);
  }

  public List<BusinessRecord> configurations() {
    return jdbc.query(
        "SELECT * FROM records WHERE removed=0 AND kind IN"
            + " ('access','fields','route','student','clearRule','degreeRule') ORDER BY id DESC",
        mapper);
  }

  public BusinessRecord get(long id, boolean lock) {
    var records =
        jdbc.query("SELECT * FROM records WHERE id=?" + (lock ? " FOR UPDATE" : ""), mapper, id);
    check(!records.isEmpty(), "记录不存在，请刷新");
    return records.getFirst();
  }

  public long insert(String kind, String owner, Map<String, String> data, List<String> flow) {
    var key = new GeneratedKeyHolder();
    jdbc.update(
        connection -> {
          var statement =
              connection.prepareStatement(
                  "INSERT INTO records(kind,owner,content,state,steps) VALUES(?,?,?,?,?)",
                  java.sql.Statement.RETURN_GENERATED_KEYS);
          statement.setString(1, kind);
          statement.setString(2, owner);
          statement.setString(3, codec.write(data));
          statement.setString(4, flow.isEmpty() ? "已生效" : "待审核");
          statement.setString(5, codec.write(flow));
          return statement;
        },
        key);
    return Objects.requireNonNull(key.getKey()).longValue();
  }

  public void update(
      BusinessRecord record, Map<String, String> data, String state, int stage, boolean removed) {
    check(
        jdbc.update(
                "UPDATE records SET content=?,state=?,stage=?,removed=?,version=version+1 WHERE"
                    + " id=? AND version=?",
                codec.write(data),
                state,
                stage,
                removed,
                record.id(),
                record.version())
            == 1,
        "记录已变化，请刷新后重试");
  }

  public void replaceSteps(long id, List<String> steps) {
    jdbc.update("UPDATE records SET steps=? WHERE id=?", codec.write(steps), id);
  }

  public void lockWrites() {
    jdbc.queryForObject("SELECT login FROM accounts WHERE login='admin' FOR UPDATE", String.class);
  }

  public List<BusinessRecord> exchange(String kind, long after, int limit) {
    return jdbc.query(
        "SELECT * FROM records WHERE kind=? AND id>? ORDER BY id LIMIT ?",
        mapper,
        kind,
        after,
        limit);
  }

  public void arrangeDemoDates() {
    jdbc.update(
        "UPDATE records SET created=DATE_SUB(NOW(), INTERVAL (MOD(id*37,155)) HOUR),updated=created"
            + " WHERE state<>'待审核'");
    jdbc.update(
        "UPDATE records SET created=DATE_SUB(NOW(), INTERVAL ((200-id)*9) MINUTE),updated=created"
            + " WHERE state='待审核'");
  }
}
