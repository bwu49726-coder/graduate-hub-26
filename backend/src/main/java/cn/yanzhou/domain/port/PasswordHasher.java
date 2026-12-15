package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface PasswordHasher {
  String hash(String password);

  boolean matches(String password, String hash);
}
