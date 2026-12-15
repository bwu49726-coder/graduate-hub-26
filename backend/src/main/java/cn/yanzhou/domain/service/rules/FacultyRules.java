package cn.yanzhou.domain.service.rules;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class FacultyRules implements BusinessRule {
  private final RecordOperations records;

  public FacultyRules(RecordOperations records) {
    this.records = records;
  }

  public Set<String> kinds() {
    return Set.of("qualification");
  }

  public void validate(
      RecordAccess access, String kind, String owner, Map<String, String> data, long id) {
    switch (kind) {
      case "qualification" -> {
        var rule =
            records.records("tutorRule").stream()
                .filter(x -> x.val("类别").equals(data.get("类别")))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("该导师资格类别尚未开放申请"));
        String today = LocalDate.now().toString();
        check(
            today.compareTo(rule.val("起始日期")) >= 0
                && (rule.val("截止日期").isBlank() || today.compareTo(rule.val("截止日期")) <= 0),
            "当前不在该类别的申请时间内");
      }
      default -> throw new IllegalArgumentException("业务规则不匹配");
    }
  }
}
