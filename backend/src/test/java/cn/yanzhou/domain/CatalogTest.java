package cn.yanzhou.domain;

import static org.junit.jupiter.api.Assertions.*;

import cn.yanzhou.infrastructure.catalog.ResourceCatalogRepository;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CatalogTest {
  @Test
  void admissionsResultsAreOnlyMaintainedByAdministrators() throws Exception {
    var catalog = new ResourceCatalogRepository();
    for (String kind : Set.of("interview", "result", "offer", "notice")) {
      var module = catalog.module(kind);
      assertTrue(module.writers().isEmpty(), kind + " must not permit candidate writes");
      assertTrue(module.flow().isEmpty(), kind + " is an administrator-managed record");
    }
    assertEquals("C", catalog.module("recheck").writers());
    assertEquals("C", catalog.module("interviewFile").writers());
    assertEquals("C", catalog.module("offerFile").writers());
  }
}
