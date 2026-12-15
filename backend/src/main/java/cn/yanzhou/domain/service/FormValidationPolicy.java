package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class FormValidationPolicy {
  private final RecordOperations records;
  private final RecordReferences references;
  private final AccountDirectory accounts;
  private final AttachmentRepository attachments;

  public FormValidationPolicy(
      RecordOperations records,
      RecordReferences references,
      AccountDirectory accounts,
      AttachmentRepository attachments) {
    this.records = records;
    this.references = references;
    this.accounts = accounts;
    this.attachments = attachments;
  }

  public void validate(
      RecordAccess access, ModuleDefinition module, Map<String, String> data, BusinessRecord old) {
    String kind = module.key();
    check(!data.containsValue(null), "请检查空字段");
    Set<String> allowed = new HashSet<>();
    for (FieldDefinition field : access.fields(module)) {
      String name = field.name(), type = field.type();
      if (access.hidden(kind, name, true)) continue;
      allowed.add(name);
      String value = data.getOrDefault(name, "").trim();
      data.put(name, value);
      check(!field.required() || !value.isEmpty(), "请填写" + name);
      if (value.isBlank()) continue;
      check(
          value.length()
              <= (type.equals("sign") ? 200000 : type.equals("snapshot") ? 8000000 : 40000),
          name + "过长");
      if (type.contains("/"))
        check(Arrays.asList(type.split("/")).contains(value), "请选择有效的" + name);
      switch (type) {
        case "num" ->
            check(
                Double.isFinite(num(value)) && num(value) >= 0 && num(value) <= 1000000000,
                "请填写有效的" + name);
        case "confirm" -> check(value.equals("已确认"), "请先确认");
        case "date" -> LocalDate.parse(value);
        case "datetime-local" -> LocalDateTime.parse(value);
        case "url" -> check(value.matches("https?://[^\\s]+"), "链接应以 https:// 或 http:// 开头");
        case "sign" ->
            check(value.startsWith("data:image/png;base64,") && value.length() > 150, "请手写签名");
        case "file" -> {
          for (String file : value.split(",")) {
            String fid = file.split(":", 2)[0];
            permit(
                attachments.canReference(
                    fid,
                    access.actor().login(),
                    access.actor().admin()
                        || old != null && Arrays.asList(old.val(name).split(",")).contains(file)));
          }
        }
        case "kind" -> records.module(value);
        case "user", "teacher", "staff" -> {
          Account account = accounts.account(value);
          if (!type.equals("user"))
            check(type.equals("teacher") ? account.is("T") : account.is("PAT"), "人员角色不匹配");
        }
        case "course" -> references.find("course", "课程代码", value);
        case "room" -> references.find("room", "教室", value);
        case "job" -> references.find("job", "岗位名称", value);
        case "award", "honor" -> {
          BusinessRecord rule = references.find("awardRule", "名称", value);
          check(type.equals("honor") == rule.val("类型").equals("评优"), "项目类型不匹配");
          check(
              rule.val("截止日期").isEmpty()
                  || rule.val("截止日期").compareTo(LocalDate.now().toString()) >= 0,
              "已超过申请截止日期");
        }
      }
    }
    data.keySet().retainAll(allowed);
    if (old != null)
      old.data()
          .forEach(
              (name, value) -> {
                if (!allowed.contains(name) && access.hidden(kind, name, true))
                  data.put(name, value);
              });
    if (!data.getOrDefault("开始日期", "").isEmpty() && !data.getOrDefault("结束日期", "").isEmpty()) {
      long n = days(data.get("开始日期"), data.get("结束日期"));
      if (kind.equals("leave")) data.put("天数", "" + n);
    }
    if (kind.equals("travel")) data.put("天数", "" + days(data.get("离校日期"), data.get("返校日期")));
  }
}
