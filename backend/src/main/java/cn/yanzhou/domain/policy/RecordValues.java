package cn.yanzhou.domain.policy;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.*;

public final class RecordValues {
  private RecordValues() {}

  public static double num(String x) {
    return x == null || x.isBlank() ? 0 : Double.parseDouble(x);
  }

  public static boolean active(BusinessRecord e) {
    return e.valid() || e.pending();
  }

  public static long days(String from, String to) {
    long days = ChronoUnit.DAYS.between(LocalDate.parse(from), LocalDate.parse(to)) + 1;
    check(days > 0, "结束日期不能早于开始日期");
    return days;
  }

  public static boolean inRange(BusinessRecord r, Map<String, String> d) {
    double n = num(d.get("天数"));
    return n >= num(r.val("最少天数")) && (r.val("最多天数").isBlank() || n <= num(r.val("最多天数")));
  }

  public static boolean overlap(Map<String, String> a, Map<String, String> b) {
    return !a.getOrDefault("星期", "").isEmpty()
        && !a.getOrDefault("节次", "").isEmpty()
        && List.of("星期", "节次", "学期").stream().allMatch(k -> Objects.equals(a.get(k), b.get(k)));
  }

  public static void window(BusinessRecord r) {
    window(r.data());
  }

  public static void window(Map<String, String> data) {
    String now = LocalDate.now().toString();
    check(
        (data.getOrDefault("开始日期", "").isBlank() || now.compareTo(data.get("开始日期")) >= 0)
            && (data.getOrDefault("结束日期", "").isBlank() || now.compareTo(data.get("结束日期")) <= 0),
        "不在开放时间内");
  }
}
