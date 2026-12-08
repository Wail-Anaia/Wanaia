package com.wanaia.domain.passport.dto;

import java.util.List;

public record PassportFullHistoryDto(
    PassportPublicSummaryDto summary,
    List<PassportEventDto> events,
    List<PassportDocumentDto> documents,
    String accessScopeGranted,
    PassportTrustReportDto trustReport
) {}
