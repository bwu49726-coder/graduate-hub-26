package cn.yanzhou.infrastructure.catalog;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.CatalogRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class ResourceCatalogRepository implements CatalogRepository {
  private final Map<String, ModuleDefinition> modules = new LinkedHashMap<>();

  public ResourceCatalogRepository() throws IOException {
    for (String line :
        new ClassPathResource("catalog.txt")
            .getContentAsString(StandardCharsets.UTF_8)
            .lines()
            .toList()) {
      if (line.isBlank() || line.startsWith("#")) continue;
      String[] parts = line.split("\\|", -1);
      if (parts.length != 7 || modules.containsKey(parts[1]))
        throw new IllegalStateException("业务目录格式错误：" + line);
      modules.put(
          parts[1],
          new ModuleDefinition(
              parts[0],
              parts[1],
              parts[2],
              parts[3],
              parts[4],
              parts[5],
              Arrays.stream(parts[6].split(" ")).map(FieldDefinition::parse).toList()));
    }
  }

  public ModuleDefinition module(String key) {
    check(modules.containsKey(key), "未知业务");
    return modules.get(key);
  }

  public Collection<ModuleDefinition> modules() {
    return Collections.unmodifiableCollection(modules.values());
  }
}
