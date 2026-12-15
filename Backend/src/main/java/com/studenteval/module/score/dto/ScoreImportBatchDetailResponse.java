package com.studenteval.module.score.dto;

import java.util.List;

public record ScoreImportBatchDetailResponse(
        ScoreImportBatchListItemResponse batch,
        List<ScoreImportItemResponse> items,
        List<String> errors
) {
}
