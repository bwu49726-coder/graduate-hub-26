package cn.yanzhou.domain.model;

import java.util.Map;

public record Account(String login, String name, String role, String department, boolean active) {
  public boolean admin() {
    return role.equals("A");
  }

  public boolean is(String roles) {
    return roles.contains(role);
  }

  public String label() {
    return Map.of("A", "管理员", "T", "教师", "S", "学生", "C", "考生", "P", "专员").get(role);
  }
}
