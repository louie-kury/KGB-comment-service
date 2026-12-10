package com.louiekury.comment.application.port.in.dto;

import java.util.UUID;

public class GetCommentRequestDto {
    private final int page;
    private final int size;
    private final String sort;
    private final UUID viewerUuid;

    public GetCommentRequestDto(int page, int size, String sort, UUID viewerUuid) {
        this.page = page;
        this.size = size;
        this.sort = sort;
        this.viewerUuid = viewerUuid;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public String getSort() {
        return sort;
    }

    public UUID getViewerUuid() {
        return viewerUuid;
    }
}
