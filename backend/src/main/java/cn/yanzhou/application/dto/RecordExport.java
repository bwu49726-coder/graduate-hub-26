package cn.yanzhou.application.dto;

import java.util.List;
import java.util.Map;

public record RecordExport(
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
    String updated) {}
