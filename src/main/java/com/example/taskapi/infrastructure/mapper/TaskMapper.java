package com.example.taskapi.infrastructure.mapper;

import com.example.taskapi.domain.model.Task;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface TaskMapper {

    // 基本的なCRUD操作
    Optional<Task> findById(@Param("id") Long id);

    List<Task> findAll();

    void insert(Task task);

    void update(Task task);

    void deleteById(@Param("id") Long id);

    // カスタムメソッド
    List<Task> findByCompleted(@Param("completed") Boolean completed);

    List<Task> findByTitleContaining(@Param("title") String title);

    List<Task> findAllOrderByCreatedAt(@Param("order") String order);
}
