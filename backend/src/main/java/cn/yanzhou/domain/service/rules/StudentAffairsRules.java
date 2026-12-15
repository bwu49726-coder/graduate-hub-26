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

public class StudentAffairsRules implements BusinessRule {
  private final RecordReferences references;

  public StudentAffairsRules(RecordReferences references) {
    this.references = references;
  }

  public Set<String> kinds() {
    return Set.of("scholarship", "honor", "assistant");
  }

  public void validate(
      RecordAccess access, String kind, String owner, Map<String, String> data, long id) {
    switch (kind) {
      case "scholarship", "honor", "assistant" -> {
        String key = kind.equals("assistant") ? "岗位" : kind.equals("honor") ? "评优项目" : "奖学金";
        references.unique(kind, owner, key, data.get(key), id);
      }
      default -> throw new IllegalArgumentException("业务规则不匹配");
    }
  }
}
