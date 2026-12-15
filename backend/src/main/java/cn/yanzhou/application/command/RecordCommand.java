package cn.yanzhou.application.command;

import java.util.*;

public record RecordCommand(
    String op, String kind, Long id, int version, Map<String, String> data, String note) {}
