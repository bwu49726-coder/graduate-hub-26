package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.rules.BusinessRule;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class RecordBusinessPolicy {
  private final RecordOperations records;
  private final RecordReferences references;
  private final Map<String, BusinessRule> rules = new HashMap<>();

  public RecordBusinessPolicy(
      RecordOperations records, RecordReferences references, List<BusinessRule> policies) {
    this.records = records;
    this.references = references;
    for (var policy : policies)
      for (String kind : policy.kinds()) {
        if (rules.put(kind, policy) != null) throw new IllegalStateException("重复业务规则：" + kind);
      }
  }

  public void validateBusiness(
      RecordAccess access, String kind, String owner, Map<String, String> data, long id) {
    var user = access.actor();
    String code = data.get("课程");
    if (code != null) {
      BusinessRecord course = references.find("course", "课程代码", code);
      records.get(course.id(), true);
      if (user.is("T") && Set.of("mark", "attendance", "adjust").contains(kind))
        permit(course.val("教师").equals(user.login()));
    }
    if (Set.of("exam", "candidate", "interview", "offer", "result", "student", "dorm", "tutor")
        .contains(kind)) references.unique(kind, owner, "账号", data.getOrDefault("账号", ""), id);
    if (kind.equals("recheck")) references.unique(kind, owner, "科目", data.get("科目"), id);
    BusinessRule rule = rules.get(kind);
    if (rule != null) rule.validate(access, kind, owner, data, id);
  }
}
