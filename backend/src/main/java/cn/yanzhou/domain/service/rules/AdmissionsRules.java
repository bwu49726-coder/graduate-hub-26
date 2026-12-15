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

public class AdmissionsRules implements BusinessRule {
  private final RecordOperations records;
  private final RecordReferences references;

  public AdmissionsRules(RecordOperations records, RecordReferences references) {
    this.records = records;
    this.references = references;
  }

  public Set<String> kinds() {
    return Set.of(
        "exam",
        "result",
        "offer",
        "recheck",
        "interviewFile",
        "quitInterview",
        "offerFile",
        "quitOffer");
  }

  public void validate(
      RecordAccess access, String kind, String owner, Map<String, String> data, long id) {
    if (Set.of("exam", "interview", "result", "offer", "mail", "notice").contains(kind)
        && !access.canMaintainAdmissionsCatalog())
      throw new cn.yanzhou.domain.exception.BusinessException(403, "招生名单、成绩和寄发记录由招生管理员维护");
    if (kind.equals("recheck")
        && !data.getOrDefault("复核后成绩", "").isBlank()
        && !access.canMaintainAdmissionsCatalog())
      throw new cn.yanzhou.domain.exception.BusinessException(403, "复核后成绩只能由招生管理员录入");
    switch (kind) {
      case "exam" -> {
        check(
            num(data.get("总分")) <= 750
                && num(data.get("政治")) <= 100
                && num(data.get("外语")) <= 100
                && num(data.get("业务课一")) <= 300
                && num(data.get("业务课二")) <= 300,
            "初试分项或总分超出有效范围");
        check(
            Math.abs(
                    num(data.get("总分"))
                        - num(data.get("政治"))
                        - num(data.get("外语"))
                        - num(data.get("业务课一"))
                        - num(data.get("业务课二")))
                < 0.001,
            "初试总分应与各科成绩之和一致");
      }
      case "result" ->
          check(num(data.get("复试成绩")) <= 100 && num(data.get("复试成绩")) >= 0, "复试成绩应在 0–100 之间");
      case "offer" -> {
        if (Set.of("拟录取", "已录取").contains(data.get("状态")))
          check(
              records.records("result").stream()
                  .anyMatch(
                      record ->
                          record.owner().equals(owner)
                              && record.val("结果").equals("通过")
                              && record.valid()),
              "复试成绩尚未审核通过");
        if (data.get("状态").equals("已录取")) {
          Set<String> required = new HashSet<>(List.of("体检", "政审", "思想品德考核"));
          if (data.getOrDefault("报考类别", "").equals("定向")) required.add("MPA定向协议");
          for (String type : required)
            check(
                records.records("offerFile").stream()
                    .anyMatch(
                        record ->
                            record.owner().equals(owner)
                                && record.val("材料类别").equals(type)
                                && record.valid()),
                "录取材料尚未审核通过：" + type);
        }
      }
      case "recheck" -> check(!references.own("exam", owner).isEmpty(), "暂无初试成绩");
      case "interviewFile", "quitInterview" ->
          check(
              references.own("interview", owner).stream()
                      .anyMatch(rule -> !rule.val("结果").equals("取消"))
                  && references.own("quitInterview", owner).isEmpty(),
              "不在有效复试名单中");
      case "offerFile", "quitOffer" ->
          check(
              references.own("offer", owner).stream()
                      .anyMatch(rule -> Set.of("拟录取", "已录取").contains(rule.val("状态")))
                  && references.own("quitOffer", owner).isEmpty(),
              "不在拟录取或已录取名单中");
      default -> throw new IllegalArgumentException("业务规则不匹配");
    }
  }
}
