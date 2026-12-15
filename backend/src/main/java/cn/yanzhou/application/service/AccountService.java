package cn.yanzhou.application.service;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.application.command.*;
import cn.yanzhou.domain.exception.BusinessException;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class AccountService {
  private final AccountRepository repository;
  private final PasswordHasher passwords;

  public AccountService(AccountRepository repository, PasswordHasher passwords) {
    this.repository = repository;
    this.passwords = passwords;
  }

  public Account current(String login) {
    if (login == null) throw new BusinessException(401, "请先登录");
    return repository
        .find(login)
        .filter(Account::active)
        .orElseThrow(() -> new BusinessException(401, "账号已停用，请联系管理员"));
  }

  public Account login(LoginCommand command) {
    check(command != null && command.login() != null && command.password() != null, "请输入账号和密码");
    var user = repository.find(command.login());
    check(
        user.isPresent()
            && user.get().active()
            && passwords.matches(
                command.password(), repository.passwordHash(command.login()).orElse(null)),
        "账号或密码错误，或账号已停用");
    return user.get();
  }

  @Transactional
  public void changePassword(Account actor, PasswordCommand command) {
    validatePassword(command.password());
    check(
        passwords.matches(command.old(), repository.passwordHash(actor.login()).orElse(null)),
        "原密码不正确");
    repository.changePassword(actor.login(), passwords.hash(command.password()));
  }

  @Transactional
  public void manage(Account actor, List<UserCommand> commands) {
    permit(actor.admin());
    check(commands != null && !commands.isEmpty() && commands.size() <= 1000, "每批可处理 1–1000 个账号");
    for (UserCommand command : commands) {
      if (command.active() != null) {
        permit(!Objects.equals(command.login(), actor.login()));
        check(Set.of("true", "false").contains(command.active()), "账号启用状态无效");
        repository.setActive(command.login(), Boolean.parseBoolean(command.active()));
      } else
        create(
            command.login(),
            command.name(),
            command.role(),
            Objects.toString(command.department(), ""),
            command.password());
    }
  }

  public void create(String login, String name, String role, String department, String password) {
    check(login != null && role != null && name != null, "账号信息格式不正确");
    check(
        login.matches("[a-zA-Z0-9_.-]{2,60}")
            && !name.isBlank()
            && name.length() <= 64
            && Set.of("A", "P", "S", "C", "T").contains(role)
            && department.length() <= 100,
        "请核对账号、姓名、角色和部门");
    validatePassword(password);
    repository.insert(new Account(login, name, role, department, true), passwords.hash(password));
  }

  private void validatePassword(String password) {
    check(
        password != null
            && password.length() >= 8
            && password.getBytes(StandardCharsets.UTF_8).length <= 72,
        "密码至少 8 位且不超过 72 字节");
  }
}
