package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class ScheduleConstraints {
  private final RecordOperations records;
  private final RecordReferences references;

  public ScheduleConstraints(RecordOperations records, RecordReferences references) {
    this.records = records;
    this.references = references;
  }

  public void checkBed(long id, String room, String bed) {
    check(
        records.records("dorm").stream()
            .noneMatch(
                record ->
                    record.id() != id
                        && !record.val("状态").equals("退宿")
                        && room.equals(record.val("宿舍"))
                        && bed.equals(record.val("床位"))),
        "该床位已被分配");
  }

  public void checkSlot(Map<String, String> data, long id) {
    var room = references.find("room", "教室", data.get("教室"));
    check(room.val("可排课").equals("是") && num(room.val("容量")) >= num(data.get("容量")), "教室不可排课或容量不足");
    for (var course : records.records("course"))
      if (course.id() != id && overlap(data, course.data()))
        check(
            !course.val("教师").equals(data.get("教师")) && !course.val("教室").equals(data.get("教室")),
            "教室或教师时间冲突");
  }
}
