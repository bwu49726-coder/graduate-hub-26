package cn.yanzhou.application.command;

import java.util.*;

public record ReadMessageCommand(long id, long seen) {}
