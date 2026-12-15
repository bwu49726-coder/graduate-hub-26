package cn.yanzhou.domain.policy;

import cn.yanzhou.domain.exception.BusinessException;

public final class Checks {
  private Checks() {}

  public static void check(boolean condition, String message) {
    if (!condition) throw new BusinessException(message);
  }

  public static void permit(boolean condition) {
    if (!condition) throw new BusinessException(403, "当前账号无此操作权限");
  }
}
