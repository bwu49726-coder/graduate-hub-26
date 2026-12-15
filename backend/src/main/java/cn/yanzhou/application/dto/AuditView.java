package cn.yanzhou.application.dto;

public record AuditView(String actor, String action, String note, String happened) {}
