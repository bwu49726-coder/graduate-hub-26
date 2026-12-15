package cn.yanzhou.domain.model;

public record Attachment(String id, String uploader, String filename, byte[] bytes) {}
