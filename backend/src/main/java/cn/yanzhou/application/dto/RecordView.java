package cn.yanzhou.application.dto;

import java.util.*;

public record RecordView(
    long id,
    String kind,
    String owner,
    Map<String, String> data,
    int version,
    String state,
    int stage,
    List<String> steps,
    String reasons,
    String updated,
    String created,
    boolean edit,
    boolean review,
    String submitter,
    boolean withdraw) {}
