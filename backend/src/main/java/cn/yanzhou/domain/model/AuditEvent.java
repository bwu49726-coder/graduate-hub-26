package cn.yanzhou.domain.model;

public record AuditEvent(String actor, String action, String note, String happened) {}
