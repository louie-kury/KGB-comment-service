package com.louiekury.comment.adapter.in.web.vo;

import java.util.List;

public class CommentPageResponseVo {
    private final List<GetCommentResponseVo> content;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;
    private final boolean hasNext;

    public CommentPageResponseVo(List<GetCommentResponseVo> content, int page, int size, long totalElements,
                                 int totalPages, boolean hasNext) {
        this.content = content;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.hasNext = hasNext;
    }

    public List<GetCommentResponseVo> getContent() {
        return content;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public boolean isHasNext() {
        return hasNext;
    }
}
