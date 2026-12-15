package cn.yanzhou.application.command;

import java.util.*;

public record BatchCommand(String op, Long rule, List<Long> ids) {}
