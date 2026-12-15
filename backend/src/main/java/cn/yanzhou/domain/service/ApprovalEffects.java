package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class ApprovalEffects {
  private final RecordOperations records;
  private final RecordReferences references;
  private final ScheduleConstraints rules;
  private final DegreeEligibility degreeEligibility;

  public ApprovalEffects(
      RecordOperations records,
      RecordReferences references,
      ScheduleConstraints rules,
      DegreeEligibility degreeEligibility) {
    this.records = records;
    this.references = references;
    this.rules = rules;
    this.degreeEligibility = degreeEligibility;
  }

  public void apply(BusinessRecord record, String actor, String note) {
    String owner = record.owner();
    var data = record.data();
    switch (record.kind()) {
      case "recheck" -> {
        if (!record.val("复核后成绩").isBlank()) {
          var exam = references.own("exam", owner).getFirst();
          String field =
              switch (record.val("科目")) {
                case "政治" -> "政治";
                case "外语" -> "外语";
                case "业务课一" -> "业务课一";
                case "业务课二" -> "业务课二";
                case "总分" -> "总分";
                default -> throw new IllegalArgumentException("未知复核科目");
              };
          exam.data().put(field, data.get("复核后成绩"));
          if (!field.equals("总分"))
            exam.data()
                .put(
                    "总分",
                    ""
                        + java.util.stream.Stream.of("政治", "外语", "业务课一", "业务课二")
                            .mapToInt(subject -> (int) num(exam.val(subject)))
                            .sum());
          records.patch(exam, exam.data(), actor);
        }
      }
      case "result" -> {
        var offer =
            records.records("offer").stream()
                .filter(x -> x.owner().equals(owner))
                .findFirst()
                .orElse(null);
        if (record.val("结果").equals("未通过")) {
          if (offer != null) records.patch(offer, Map.of("状态", "未录取"), actor);
        } else if (offer == null)
          records.insert(
              "offer",
              owner,
              Map.of(
                  "姓名",
                  data.get("姓名"),
                  "账号",
                  owner,
                  "录取专业",
                  data.get("报考专业"),
                  "学院",
                  data.getOrDefault("学院", ""),
                  "年度",
                  data.getOrDefault("年度", ""),
                  "状态",
                  "复试通过",
                  "报考类别",
                  data.getOrDefault("报考类别", ""),
                  "省份",
                  data.getOrDefault("省份", "")),
              List.of(),
              actor);
        else if (offer.val("状态").equals("未录取")) records.patch(offer, Map.of("状态", "复试通过"), actor);
      }
      case "match", "change", "transfer", "delay", "rename" -> {
        if (record.kind().equals("rename")) {
          for (var rule : references.own("thesis", owner))
            if (rule.val("论文题目").equals(record.val("原题目")))
              records.patch(rule, Map.of("论文题目", record.val("新题目")), actor);
          break;
        }
        var student = references.own("student", owner).getFirst();
        Map<String, String> delta =
            switch (record.kind()) {
              case "change" -> Map.of(record.val("变更字段"), record.val("新内容"));
              case "delay" -> Map.of("预计毕业年份", record.val("延期至").substring(0, 4));
              case "match" ->
                  Map.of(
                      "导师",
                      record.steps().getFirst().startsWith("@")
                          ? record.steps().getFirst().substring(1)
                          : record.val("导师"));
              default ->
                  record.val("异动类型").equals("转专业")
                      ? Map.of("专业", record.val("目标专业"))
                      : Map.of("状态", record.val("异动类型").equals("复学") ? "在读" : record.val("异动类型"));
            };
        records.patch(student, delta, actor);
      }
      case "degree" -> {
        degreeEligibility.validate(owner);
        data.put("授予状态", "已授予");
        var student = references.own("student", owner).getFirst();
        records.patch(student, Map.of("学位状态", "已授予"), actor);
      }
      case "graduate" -> {
        var student = references.own("student", owner).getFirst();
        records.patch(student, Map.of("状态", "毕业", "毕业日期", LocalDate.now().toString()), actor);
      }
      case "move" -> {
        var list = references.own("dorm", owner);
        check(!list.isEmpty(), "请先分配宿舍");
        var dorm = list.getFirst();
        if (record.val("类型").equals("调宿")) {
          rules.checkBed(dorm.id(), record.val("目标宿舍"), record.val("目标床位"));
          records.patch(
              dorm, Map.of("宿舍", record.val("目标宿舍"), "床位", record.val("目标床位"), "状态", "入住"), actor);
        } else records.patch(dorm, Map.of("状态", "退宿"), actor);
      }
      case "open" -> {
        references.unique("course", null, "课程代码", record.val("课程代码"), 0);
        var course = new HashMap<>(data);
        course.remove("开课理由");
        course.put("教师", owner);
        records.insert("course", actor, course, List.of(), actor);
      }
      case "adjust" -> {
        var course = references.find("course", "课程代码", record.val("课程"));
        var delta = Map.of("星期", record.val("星期"), "节次", record.val("节次"), "教室", record.val("教室"));
        course.data().putAll(delta);
        rules.checkSlot(course.data(), course.id());
        records.patch(course, delta, actor);
      }
      case "scholarship", "honor", "assistant" -> {
        boolean job = record.kind().equals("assistant");
        String field = job ? "岗位" : record.kind().equals("honor") ? "评优项目" : "奖学金";
        BusinessRecord rule =
            references.find(job ? "job" : "awardRule", job ? "岗位名称" : "名称", record.val(field));
        check(
            records.records(record.kind()).stream()
                    .filter(
                        application ->
                            application.valid() && application.val(field).equals(record.val(field)))
                    .count()
                < num(rule.val(job ? "人数" : "名额")),
            "已达到名额上限");
      }
    }
  }
}
