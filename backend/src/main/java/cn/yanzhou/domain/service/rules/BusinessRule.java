package cn.yanzhou.domain.service.rules;

import cn.yanzhou.domain.policy.RecordAccess;
import java.util.Map;
import java.util.Set;

public interface BusinessRule {
  Set<String> kinds();

  void validate(RecordAccess access, String kind, String owner, Map<String, String> data, long id);
}
