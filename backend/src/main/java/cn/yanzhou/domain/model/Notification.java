package cn.yanzhou.domain.model;

public record Notification(long id, Long rid, String title, boolean seen, String created) {}
