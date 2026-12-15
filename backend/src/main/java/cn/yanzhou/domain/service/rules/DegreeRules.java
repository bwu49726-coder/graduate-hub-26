package cn.yanzhou.domain.service.rules;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import cn.yanzhou.domain.service.DegreeEligibility;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class DegreeRules implements BusinessRule {
  private final RecordReferences references;
  private final DegreeEligibility eligibility;

  public DegreeRules(RecordReferences references, DegreeEligibility eligibility) {
    this.references = references;
    this.eligibility = eligibility;
  }

  public Set<String> kinds() {
    return Set.of("degree", "certificate");
  }

  public void validate(
      RecordAccess access, String kind, String owner, Map<String, String> data, long id) {
    var user = access.actor();
    switch (kind) {
      case "degree" -> {
        if (user.is("S")) {
          data.put("授予状态", "审核中");
          eligibility.validate(owner);
        }
        if (data.get("授予状态").equals("已授予")) eligibility.validate(owner);
        references.unique(kind, owner, "申请年度", data.get("申请年度"), id);
      }
      case "certificate" -> {
        if (!data.get("证书编号").isBlank())
          references.unique(kind, null, "证书编号", data.get("证书编号"), id);
        if (data.get("状态").equals("已发放")) check(!data.get("证书编号").isBlank(), "请先编制证书编号");
      }
      default -> throw new IllegalArgumentException("业务规则不匹配");
    }
  }
}
