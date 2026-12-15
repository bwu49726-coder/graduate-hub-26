package cn.yanzhou.application.dto;

import java.util.List;

public record ModuleView(
    String key,
    String name,
    String group,
    List<FieldView> fields,
    boolean create,
    boolean manage,
    String flow) {}
