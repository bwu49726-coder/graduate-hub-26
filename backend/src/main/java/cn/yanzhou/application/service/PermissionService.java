package cn.yanzhou.application.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.springframework.stereotype.Service;

@Service
public class PermissionService {
  private final RecordRepository records;
  private final CatalogRepository catalog;
  private final AccountRepository accounts;

  public PermissionService(
      RecordRepository records, CatalogRepository catalog, AccountRepository accounts) {
    this.records = records;
    this.catalog = catalog;
    this.accounts = accounts;
  }

  public RecordAccess forAccount(Account account) {
    return new RecordAccess(records, catalog, accounts, account);
  }
}
