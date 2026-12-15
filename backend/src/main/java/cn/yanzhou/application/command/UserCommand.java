package cn.yanzhou.application.command;

import java.util.*;

public record UserCommand(
    String login, String name, String role, String department, String password, Boolean active) {}
