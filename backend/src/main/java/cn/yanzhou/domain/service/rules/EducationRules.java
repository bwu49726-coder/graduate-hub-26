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

public class EducationRules implements BusinessRule {
  private final RecordOperations records;
  private final RecordReferences references;
  private final ScheduleConstraints schedule;

  public EducationRules(
      RecordOperations records, RecordReferences references, ScheduleConstraints schedule) {
    this.records = records;
    this.references = references;
    this.schedule = schedule;
  }

  public Set<String> kinds() {
    return Set.of("course", "selection", "mark", "evaluation", "match", "duplicate");
  }

  public void validate(
      RecordAccess access, String kind, String owner, Map<String, String> data, long id) {
    String code = data.get("课程");
    BusinessRecord student = access.students().get(owner);
    switch (kind) {
      case "course" -> {
        if (id > 0) {
          var old = records.get(id, true);
          if (!old.val("课程代码").equals(data.get("课程代码")))
            check(
                records.records("selection").stream()
                    .noneMatch(rule -> rule.val("课程").equals(old.val("课程代码"))),
                "已有选课，不能修改课程代码");
          check(
              records.records("selection").stream()
                      .filter(rule -> active(rule) && rule.val("课程").equals(old.val("课程代码")))
                      .count()
                  <= num(data.get("容量")),
              "课程容量低于已选人数");
        }
        references.unique(kind, null, "课程代码", data.get("课程代码"), id);
        check(num(data.get("容量")) > 0, "容量应为正数");
        if (!data.get("教室").isBlank()) schedule.checkSlot(data, id);
      }
      case "selection" -> {
        references.unique(kind, owner, "课程", code, id);
        BusinessRecord course = references.find("course", "课程代码", code);
        window(course);
        check(student != null && student.val("状态").equals("在读"), "仅限在读学生选课");
        for (String field : List.of("专业", "年级"))
          check(
              course.val("限定" + field).isBlank()
                  || course.val("限定" + field).equals(student.val(field)),
              "不符合" + field + "限制");
        var existing =
            records.records(kind).stream()
                .filter(record -> active(record) && record.id() != id)
                .toList();
        check(
            existing.stream().filter(record -> record.val("课程").equals(code)).count()
                < num(course.val("容量")),
            "名额已满");
        for (var record : existing)
          if (record.owner().equals(owner))
            check(
                !overlap(course.data(), references.find("course", "课程代码", record.val("课程")).data()),
                "上课时间冲突");
      }
      case "mark", "evaluation" -> {
        references.unique(kind, owner, "课程", code, id);
        check(
            records.records("selection").stream()
                .anyMatch(
                    record ->
                        record.owner().equals(owner)
                            && record.val("课程").equals(code)
                            && (record.valid() || record.pending() && access.actor().admin())),
            "选课尚未确认");
        if (kind.equals("mark")) check(num(data.get("成绩")) <= 100, "成绩应在 0–100 之间");
      }
      case "match" -> {
        references.unique(kind, owner, "账号", "", id);
        if (data.get("模式").equals("按志愿互选"))
          check(
              !data.get("第二志愿").isEmpty() && !data.get("导师").equals(data.get("第二志愿")),
              "请填写不同的第二志愿");
      }
      case "duplicate" -> check(num(data.get("重复率")) <= 100, "重复率不得超过 100%");
      default -> throw new IllegalArgumentException("业务规则不匹配");
    }
  }
}
