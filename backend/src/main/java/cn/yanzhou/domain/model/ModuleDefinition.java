package cn.yanzhou.domain.model;

import java.util.List;

public record ModuleDefinition(
    String group,
    String key,
    String name,
    String shared,
    String writers,
    String flow,
    List<FieldDefinition> fields) {}
