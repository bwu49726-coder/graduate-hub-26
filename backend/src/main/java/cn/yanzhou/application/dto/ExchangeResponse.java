package cn.yanzhou.application.dto;

import java.util.List;

public record ExchangeResponse(String schema, String module, List<RecordExport> records) {}
