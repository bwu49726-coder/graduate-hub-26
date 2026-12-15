package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.check;
import static cn.yanzhou.domain.policy.RecordValues.num;
import static cn.yanzhou.domain.policy.RecordValues.window;

import cn.yanzhou.domain.exception.BusinessException;
import cn.yanzhou.domain.model.BusinessRecord;

/** Domain policy for degree application and award eligibility. */
public class DegreeEligibility {
  private final RecordOperations records;
  private final RecordReferences references;

  public DegreeEligibility(RecordOperations records, RecordReferences references) {
    this.records = records;
    this.references = references;
  }

  public BusinessRecord validate(String owner) {
    BusinessRecord student =
        references.byOwner("student", owner).stream()
            .findFirst()
            .orElseThrow(() -> new BusinessException("请先完善学生学籍"));
    BusinessRecord rule =
        records.records("degreeRule").stream()
            .filter(item -> item.valid() && item.val("学生类型").equals(student.val("学生类型")))
            .findFirst()
            .orElseThrow(() -> new BusinessException("尚未配置该类学生的学位申请条件"));
    window(rule);
    double credits =
        references.own("mark", owner).stream()
            .filter(mark -> num(mark.val("成绩")) >= 60)
            .map(mark -> mark.val("课程"))
            .distinct()
            .mapToDouble(code -> num(references.find("course", "课程代码", code).val("学分")))
            .sum();
    check(credits >= num(rule.val("最低学分")), "已修学分不足，当前 " + credits + " 学分");
    if (rule.val("需答辩通过").equals("是"))
      check(
          references.own("defense", owner).stream()
              .anyMatch(defense -> defense.val("结果").equals("通过")),
          "论文答辩尚未通过");
    return rule;
  }
}
