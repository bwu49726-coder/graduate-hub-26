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

public class ConfigurationRules implements BusinessRule {
  private final RecordOperations records;

  public ConfigurationRules(RecordOperations records) {
    this.records = records;
  }

  public Set<String> kinds() {
    return Set.of("fields", "route");
  }

  public void validate(
      RecordAccess access, String kind, String owner, Map<String, String> data, long id) {
    switch (kind) {
      case "fields" -> {
        String key = data.get("业务"), name = data.get("字段名");
        check(
            name.matches("[\\p{L}0-9_（）-]{1,32}")
                && !Set.of("__proto__", "constructor", "prototype", "账号").contains(name),
            "字段名格式不支持");
        check(
            records.module(key).fields().stream().noneMatch(field -> field.name().equals(name))
                && access.config("fields", key).stream()
                    .noneMatch(record -> record.id() != id && record.val("字段名").equals(name)),
            "字段已存在");
        if (data.get("类型").equals("选项")) check(data.get("选项值").contains("/"), "请用 / 分隔多个选项");
      }
      case "route" ->
          check(data.get("流程").matches("(A|T|@[\\w.-]+)(>(A|T|@[\\w.-]+))*"), "请使用 T>A 或 @账号>A 格式");
      default -> throw new IllegalArgumentException("业务规则不匹配");
    }
  }
}
