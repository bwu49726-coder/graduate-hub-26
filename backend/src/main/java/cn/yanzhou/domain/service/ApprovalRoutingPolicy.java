package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class ApprovalRoutingPolicy {
  private final RecordOperations records;
  private final RecordReferences references;
  private final AccountDirectory accounts;
  private final DegreeEligibility degreeEligibility;

  public ApprovalRoutingPolicy(
      RecordOperations records,
      RecordReferences references,
      AccountDirectory accounts,
      DegreeEligibility degreeEligibility) {
    this.records = records;
    this.references = references;
    this.accounts = accounts;
    this.degreeEligibility = degreeEligibility;
  }

  public List<String> flow(
      RecordAccess access, ModuleDefinition module, String owner, Map<String, String> data) {
    String kind = module.key(), route = module.flow();
    BusinessRecord student = access.students().get(owner);
    if (kind.equals("degree")) {
      BusinessRecord rule = degreeEligibility.validate(owner);
      route = rule.val("流程").equals("管理员") ? "A" : "T>A";
    }
    for (var rule : access.config("route", kind)) {
      if (!inRange(rule, data)) continue;
      window(rule);
      route = rule.val("流程");
      check(!rule.val("要求签名").equals("是") || !data.getOrDefault("签名", "").isBlank(), "需要电子签名");
      check(!rule.val("要求附件").equals("是") || !data.getOrDefault("附件", "").isBlank(), "需要上传附件");
      break;
    }
    if (kind.equals("clearance")) {
      var list =
          records.records("clearRule").stream()
              .sorted(Comparator.comparingDouble(record -> num(record.val("顺序"))))
              .map(rule -> "@" + rule.val("审核人员"))
              .toList();
      check(!list.isEmpty(), "请先为各离校部门指定审核人员");
      return list;
    }
    if (route.isBlank()) return List.of();
    List<String> steps = new ArrayList<>();
    for (String step : route.split(">")) {
      if (step.equals("T")) {
        if (accounts.account(owner).is("T")) continue;
        if (kind.equals("match")) step = "@" + data.get("导师");
        else check(student != null && !student.val("导师").isBlank(), "尚未分配导师，请联系学院");
      }
      if (step.startsWith("@")) {
        var reviewer = accounts.account(step.substring(1));
        check(reviewer.is("PAT") && !reviewer.login().equals(owner), "请指定有效审核人员");
      } else check(step.equals("T") || step.equals("A"), "审核流程格式错误");
      steps.add(step);
    }
    check(!steps.isEmpty(), "未配置可用的审核环节");
    return steps;
  }
}
