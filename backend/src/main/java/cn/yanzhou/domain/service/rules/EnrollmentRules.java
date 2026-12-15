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

public class EnrollmentRules implements BusinessRule {
  private final RecordOperations records;
  private final RecordReferences references;
  private final AccountDirectory accounts;
  private final ScheduleConstraints schedule;

  public EnrollmentRules(
      RecordOperations records,
      RecordReferences references,
      AccountDirectory accounts,
      ScheduleConstraints schedule) {
    this.records = records;
    this.references = references;
    this.accounts = accounts;
    this.schedule = schedule;
  }

  public Set<String> kinds() {
    return Set.of("student", "transfer", "move", "room", "dorm");
  }

  public void validate(
      RecordAccess access, String kind, String owner, Map<String, String> data, long id) {
    switch (kind) {
      case "student" -> {
        check(accounts.account(owner).is("S"), "请指定学生账号");
        if (data.get("学号").isBlank())
          data.put("学号", records.number("student-" + data.get("年级"), data.get("年级"), 1, 5));
        references.unique(kind, null, "学号", data.get("学号"), id);
      }
      case "transfer" -> {
        if (data.get("异动类型").equals("转专业")) check(!data.get("目标专业").isBlank(), "请填写目标专业");
      }
      case "move" -> {
        if (data.get("类型").equals("调宿"))
          check(!data.get("目标宿舍").isBlank() && !data.get("目标床位").isBlank(), "请指定目标宿舍和床位");
      }
      case "room" -> references.unique(kind, null, "教室", data.get("教室"), id);
      case "dorm" -> schedule.checkBed(id, data.get("宿舍"), data.get("床位"));
      default -> throw new IllegalArgumentException("业务规则不匹配");
    }
  }
}
