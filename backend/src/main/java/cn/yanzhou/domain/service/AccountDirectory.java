package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.exception.BusinessException;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class AccountDirectory {
  private final AccountRepository repository;

  public AccountDirectory(AccountRepository repository) {
    this.repository = repository;
  }

  public List<Account> users() {
    return repository.users();
  }

  public Account account(String login) {
    return repository
        .find(login)
        .filter(Account::active)
        .orElseThrow(() -> new BusinessException("账号不存在或已停用：" + login));
  }
}
