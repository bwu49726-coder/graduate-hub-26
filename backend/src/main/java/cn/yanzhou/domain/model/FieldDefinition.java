package cn.yanzhou.domain.model;

public record FieldDefinition(String name, String type, boolean required) {
  public static FieldDefinition parse(String source) {
    String[] parts = source.replaceFirst("^\\*", "").split(":", 2);
    return new FieldDefinition(
        parts[0], parts.length > 1 ? parts[1] : "textline", source.startsWith("*"));
  }
}
