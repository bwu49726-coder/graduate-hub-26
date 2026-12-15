package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface CatalogRepository {
  ModuleDefinition module(String key);

  Collection<ModuleDefinition> modules();
}
