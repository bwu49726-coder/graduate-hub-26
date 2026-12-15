package cn.yanzhou.domain.model;

import java.util.List;
import java.util.Map;

public record BusinessRecord(
    long id,
    String kind,
    String owner,
    Map<String, String> data,
    String state,
    List<String> steps,
    int stage,
    int version,
    boolean removed,
    String created,
    String updated) {
  public String val(String field) {
    return data.getOrDefault(field, "");
  }

  public boolean pending() {
    return state.equals("待审核");
  }

  public boolean valid() {
    return !removed && (state.equals("已通过") || state.equals("已生效"));
  }

  public String current() {
    return pending() && stage < steps.size() ? steps.get(stage) : "";
  }
}
