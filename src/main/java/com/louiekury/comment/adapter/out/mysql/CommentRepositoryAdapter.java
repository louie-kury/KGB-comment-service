package com.louiekury.comment.adapter.out.mysql;

import com.louiekury.comment.adapter.out.mysql.mapper.CommentEntityMapper;
import com.louiekury.comment.adapter.out.mysql.repository.CommentRepository;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.CreateCommentResponseDto;
import com.louiekury.comment.application.port.out.CommentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommentRepositoryAdapter implements CommentRepositoryPort {

    private final CommentRepository commentRepository;
    private final CommentEntityMapper commentEntityMapper;

    @Override
    public CreateCommentResponseDto createComment(CreateCommentRequestDto createCommentRequestDto) {



        return null;
    }

}
