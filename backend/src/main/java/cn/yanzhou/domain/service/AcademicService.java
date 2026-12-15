package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class AcademicService {
  private final RecordOperations records;
  private final RecordReferences references;

  public AcademicService(RecordOperations records, RecordReferences references) {
    this.records = records;
    this.references = references;
  }

  public int schedule(String actor) {
    var rooms =
        records.records("room").stream()
            .filter(record -> record.val("可排课").equals("是"))
            .sorted(Comparator.comparingDouble(record -> num(record.val("容量"))))
            .toList();
    var courses = records.records("course");
    int count = 0;
    for (var course : courses) {
      if (!course.val("教室").isBlank() && !course.val("星期").isBlank() && !course.val("节次").isBlank())
        continue;
      var data = new HashMap<>(course.data());
      search:
      for (String slot : List.of("1-2", "3-4", "5-6", "7-8", "9-10"))
        for (String day : List.of("周一", "周二", "周三", "周四", "周五"))
          for (var room : rooms) {
            if (num(course.val("容量")) > num(room.val("容量"))) continue;
            data.put("星期", day);
            data.put("节次", slot);
            data.put("教室", room.val("教室"));
            if (courses.stream()
                .anyMatch(
                    rule ->
                        rule.id() != course.id()
                            && overlap(rule.data(), data)
                            && (rule.val("教师").equals(course.val("教师"))
                                || rule.val("教室").equals(room.val("教室"))))) continue;
            records.patch(course, data, actor);
            count++;
            break search;
          }
    }
    return count;
  }

  public int batch(String op, BusinessRecord rule, List<Long> ids, String actor) {
    if (op.equals("schedule")) return schedule(actor);
    int count = 0;
    if (op.equals("archive")) {
      for (var student : records.records("student"))
        if (ids.contains(student.id())) {
          var data = new LinkedHashMap<>(student.data());
          data.put("类别", student.val("状态").equals("毕业") ? "学历档案" : "学籍表");
          data.put(
              "档案内容",
              records.write(
                  references.own("mark", student.owner()).stream()
                      .map(BusinessRecord::data)
                      .toList()));
          records.insert("archive", student.owner(), data, List.of(), actor);
          count++;
        }
      return count;
    }
    if (op.equals("snapshot")) {
      var data = records.records("student").stream().map(BusinessRecord::data).toList();
      String date = LocalDate.now().toString();
      records.insert(
          "snapshot",
          actor,
          Map.of(
              "快照名称",
              date + " 学籍快照 · " + data.size() + " 人",
              "统计日期",
              date,
              "数据",
              records.write(data)),
          List.of(),
          actor);
      return 1;
    }
    check(rule != null && rule.kind().equals("certRule") && rule.valid(), "请先选择编号规则");
    String type = rule.val("类别"), batch = rule.val("批次");
    var certificates =
        records.records("certificate").stream()
            .filter(record -> type.equals(record.val("类别")) && batch.equals(record.val("批次")))
            .toList();
    if (op.equals("sync")) {
      String year = "" + Year.now().getValue();
      for (var student : records.records("student")) {
        if (certificates.stream().anyMatch(course -> course.owner().equals(student.owner())))
          continue;
        boolean qualifies =
            switch (rule.val("数据来源")) {
              case "毕业资格通过" ->
                  references.own("graduate", student.owner()).stream()
                      .anyMatch(record -> record.val("毕业年份").equals(year));
              case "学位授予成功" ->
                  references.own("degree", student.owner()).stream()
                      .anyMatch(
                          record ->
                              record.val("申请年度").equals(year) && record.val("授予状态").equals("已授予"));
              case "学位申请学生" ->
                  records.records("degree").stream()
                      .anyMatch(
                          record ->
                              record.owner().equals(student.owner())
                                  && active(record)
                                  && record.val("申请年度").equals(year));
              case "评阅通过" ->
                  references.own("review", student.owner()).stream()
                      .anyMatch(record -> record.val("结果").equals("通过"));
              default -> year.equals(student.val("预计毕业年份")) && student.val("状态").equals("在读");
            };
        if (!qualifies) continue;
        var data = new LinkedHashMap<String, String>();
        for (String field : List.of("姓名", "账号", "学号", "专业", "学院"))
          data.put(field, student.val(field));
        data.put("类别", type);
        data.put("批次", batch);
        data.put("状态", "预发放");
        records.insert("certificate", student.owner(), data, List.of(), actor);
        count++;
      }
    } else if (op.equals("number")) {
      Comparator<BusinessRecord> order =
          Comparator.comparing(
                  (BusinessRecord record) -> record.val(rule.val("排序字段")),
                  java.text.Collator.getInstance(Locale.CHINA))
              .thenComparing(record -> record.val(rule.val("次排序字段")))
              .thenComparing(BusinessRecord::id);
      if (rule.val("顺序").equals("降序")) order = order.reversed();
      for (var course : certificates.stream().sorted(order).toList())
        if (course.val("证书编号").isBlank() && (ids.isEmpty() || ids.contains(course.id()))) {
          String prefix = rule.val("编号前缀").replace("{年}", "" + Year.now().getValue());
          String no =
              records.number(
                  "cert-" + prefix,
                  prefix,
                  Integer.parseInt(rule.val("起始值")),
                  Integer.parseInt(rule.val("流水位数")));
          references.unique("certificate", null, "证书编号", no, course.id());
          records.patch(
              course,
              Map.of("证书编号", no, "核对编号", rule.val("核对编号前缀") + no.substring(prefix.length())),
              actor);
          count++;
        }
    } else throw new IllegalArgumentException();
    return count;
  }

  public List<Map<String, Object>> evaluations(Account actor) {
    if (!actor.is("AT")) return List.of();
    var list = new ArrayList<Map<String, Object>>();
    var all = records.records("evaluation");
    for (var course : records.records("course"))
      if (actor.admin() || actor.login().equals(course.val("教师"))) {
        var scores =
            all.stream()
                .filter(rule -> rule.val("课程").equals(course.val("课程代码")))
                .mapToDouble(rule -> num(rule.val("评分")))
                .summaryStatistics();
        list.add(
            Map.of(
                "课程",
                course.val("课程名称"),
                "学期",
                course.val("学期"),
                "教师",
                course.val("教师"),
                "评价人数",
                scores.getCount(),
                "平均评分",
                scores.getCount() > 0 ? String.format("%.2f", scores.getAverage()) : "暂无评价"));
      }
    return list;
  }
}
