package cn.yanzhou.infrastructure.persistence;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcSequenceRepository implements SequenceRepository {
  private final JdbcTemplate jdbc;

  public JdbcSequenceRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public String number(String key, String prefix, int first, int width) {
    check(width > 0 && width <= 16 && first >= 0, "请核对流水位数和起始值");
    jdbc.update(
        "INSERT INTO counters(prefix,n) VALUES(?,?) ON DUPLICATE KEY UPDATE n=n+1", key, first);
    int n = jdbc.queryForObject("SELECT n FROM counters WHERE prefix=?", Integer.class, key);
    return prefix + String.format("%0" + width + "d", n);
  }
}
