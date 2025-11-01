package com.example.taskapi.application.service;

import com.example.taskapi.domain.exception.TaskNotFoundException;
import com.example.taskapi.domain.model.Task;
import com.example.taskapi.infrastructure.mapper.TaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TaskService {

    private final TaskMapper taskMapper;

    public TaskService(TaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    /**
     * 全タスク取得
     */
    @Transactional(readOnly = true)
    public List<Task> getAllTasks() {
        return taskMapper.findAll();
    }

    /**
     * ID指定でタスク取得
     */
    @Transactional(readOnly = true)
    public Task getTaskById(Long id) {
        return taskMapper.findById(id)
                .orElseThrow(() -> new TaskNotFoundException(id));
    }

    /**
     * タスク作成
     */
    public Task createTask(Task task) {
        // completedがnullの場合はfalseを設定
        if (task.getCompleted() == null) {
            task.setCompleted(false);
        }

        taskMapper.insert(task);
        return task;
    }

    /**
     * タスク更新
     */
    public Task updateTask(Long id, Task task) {
        // 存在確認
        Task existingTask = getTaskById(id);

        // IDを設定して更新
        task.setId(id);

        // completedがnullの場合は既存の値を維持
        if (task.getCompleted() == null) {
            task.setCompleted(existingTask.getCompleted());
        }

        taskMapper.update(task);
        return getTaskById(id);
    }

    /**
     * タスク削除
     */
    public void deleteTask(Long id) {
        // 存在確認
        getTaskById(id);

        taskMapper.deleteById(id);
    }

    /**
     * 完了状態の切り替え
     */
    public Task toggleTaskCompletion(Long id) {
        Task task = getTaskById(id);

        // 完了状態を反転
        task.setCompleted(!task.getCompleted());

        taskMapper.update(task);
        return getTaskById(id);
    }
}
