package com.louiekury.comment.adapter.out.mysql.repository;

import com.louiekury.comment.adapter.out.mysql.entity.CommentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {
}