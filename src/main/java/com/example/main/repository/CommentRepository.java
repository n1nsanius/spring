package com.example.main.repository;

import com.example.main.model.Comment;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends CrudRepository<Comment, Long> {
    Comment save(Comment comment);
    List<Comment> findByMovieId(Long movieId);
    List<Comment> findByParentCommentId(Long parentCommentId);
}
