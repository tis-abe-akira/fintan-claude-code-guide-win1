package com.example.taskapi.application.service;

import com.example.taskapi.domain.exception.TaskNotFoundException;
import com.example.taskapi.domain.model.Task;
import com.example.taskapi.infrastructure.mapper.TaskMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskMapper taskMapper;

    @InjectMocks
    private TaskService taskService;

    // ===== 正常系テスト =====

    @Test
    void testGetAllTasks() {
        // Given: 複数のタスクが存在
        Task task1 = createTask(1L, "Task 1", "Description 1", false);
        Task task2 = createTask(2L, "Task 2", "Description 2", true);
        List<Task> expectedTasks = Arrays.asList(task1, task2);

        when(taskMapper.findAll()).thenReturn(expectedTasks);

        // When: 全タスクを取得
        List<Task> actualTasks = taskService.getAllTasks();

        // Then: 全タスクが取得できること
        assertThat(actualTasks).hasSize(2);
        assertThat(actualTasks).containsExactly(task1, task2);
        verify(taskMapper, times(1)).findAll();
    }

    @Test
    void testGetTaskById() {
        // Given: 特定のIDのタスクが存在
        Long taskId = 1L;
        Task expectedTask = createTask(taskId, "Task 1", "Description 1", false);

        when(taskMapper.findById(taskId)).thenReturn(Optional.of(expectedTask));

        // When: IDでタスクを取得
        Task actualTask = taskService.getTaskById(taskId);

        // Then: 正しいタスクが取得できること
        assertThat(actualTask).isNotNull();
        assertThat(actualTask.getId()).isEqualTo(taskId);
        assertThat(actualTask.getTitle()).isEqualTo("Task 1");
        verify(taskMapper, times(1)).findById(taskId);
    }

    @Test
    void testCreateTask() {
        // Given: completedがnullのタスクを作成
        Task newTask = new Task();
        newTask.setTitle("New Task");
        newTask.setDescription("New Description");
        newTask.setCompleted(null); // nullを設定

        // insert後にIDが設定されるシミュレーション
        doAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(100L);
            return null;
        }).when(taskMapper).insert(any(Task.class));

        // When: タスクを作成
        Task createdTask = taskService.createTask(newTask);

        // Then: completedがfalseに設定され、タスクが作成されること
        assertThat(createdTask.getId()).isEqualTo(100L);
        assertThat(createdTask.getTitle()).isEqualTo("New Task");
        assertThat(createdTask.getCompleted()).isFalse(); // nullがfalseに変換される
        verify(taskMapper, times(1)).insert(newTask);
    }

    @Test
    void testCreateTask_WithCompletedTrue() {
        // Given: completed=trueのタスクを作成
        Task newTask = new Task();
        newTask.setTitle("Completed Task");
        newTask.setDescription("Already completed");
        newTask.setCompleted(true);

        doAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(101L);
            return null;
        }).when(taskMapper).insert(any(Task.class));

        // When: タスクを作成
        Task createdTask = taskService.createTask(newTask);

        // Then: completed=trueが維持されること
        assertThat(createdTask.getId()).isEqualTo(101L);
        assertThat(createdTask.getCompleted()).isTrue();
        verify(taskMapper, times(1)).insert(newTask);
    }

    @Test
    void testUpdateTask() {
        // Given: 既存のタスクと更新内容
        Long taskId = 1L;
        Task existingTask = createTask(taskId, "Old Title", "Old Description", false);
        Task updateData = new Task();
        updateData.setTitle("Updated Title");
        updateData.setDescription("Updated Description");
        updateData.setCompleted(true);

        Task updatedTask = createTask(taskId, "Updated Title", "Updated Description", true);

        when(taskMapper.findById(taskId))
                .thenReturn(Optional.of(existingTask))  // 存在確認
                .thenReturn(Optional.of(updatedTask));  // 更新後の取得

        // When: タスクを更新
        Task result = taskService.updateTask(taskId, updateData);

        // Then: 更新されたタスクが返されること
        assertThat(result.getId()).isEqualTo(taskId);
        assertThat(result.getTitle()).isEqualTo("Updated Title");
        assertThat(result.getDescription()).isEqualTo("Updated Description");
        assertThat(result.getCompleted()).isTrue();
        verify(taskMapper, times(1)).update(updateData);
        verify(taskMapper, times(2)).findById(taskId);
    }

    @Test
    void testUpdateTask_WithNullCompleted() {
        // Given: completedがnullの更新データ
        Long taskId = 1L;
        Task existingTask = createTask(taskId, "Task", "Description", true);
        Task updateData = new Task();
        updateData.setTitle("Updated Title");
        updateData.setDescription("Updated Description");
        updateData.setCompleted(null); // nullを設定

        Task updatedTask = createTask(taskId, "Updated Title", "Updated Description", true);

        when(taskMapper.findById(taskId))
                .thenReturn(Optional.of(existingTask))
                .thenReturn(Optional.of(updatedTask));

        // When: タスクを更新
        Task result = taskService.updateTask(taskId, updateData);

        // Then: completedは既存の値(true)が維持されること
        assertThat(updateData.getCompleted()).isTrue(); // 既存値が設定される
        assertThat(result.getCompleted()).isTrue();
        verify(taskMapper, times(1)).update(updateData);
    }

    @Test
    void testDeleteTask() {
        // Given: 削除対象のタスクが存在
        Long taskId = 1L;
        Task existingTask = createTask(taskId, "Task to Delete", "Description", false);

        when(taskMapper.findById(taskId)).thenReturn(Optional.of(existingTask));

        // When: タスクを削除
        taskService.deleteTask(taskId);

        // Then: 削除処理が実行されること
        verify(taskMapper, times(1)).findById(taskId); // 存在確認
        verify(taskMapper, times(1)).deleteById(taskId); // 削除実行
    }

    @Test
    void testToggleTaskCompletion_FalseToTrue() {
        // Given: 未完了のタスクが存在
        Long taskId = 1L;
        Task task = createTask(taskId, "Task", "Description", false);
        Task toggledTask = createTask(taskId, "Task", "Description", true);

        when(taskMapper.findById(taskId))
                .thenReturn(Optional.of(task))
                .thenReturn(Optional.of(toggledTask));

        // When: 完了状態を切り替え
        Task result = taskService.toggleTaskCompletion(taskId);

        // Then: 未完了→完了に切り替わること
        assertThat(result.getCompleted()).isTrue();
        verify(taskMapper, times(1)).update(task);
        assertThat(task.getCompleted()).isTrue(); // taskオブジェクト自体が更新される
    }

    @Test
    void testToggleTaskCompletion_TrueToFalse() {
        // Given: 完了済みのタスクが存在
        Long taskId = 1L;
        Task task = createTask(taskId, "Task", "Description", true);
        Task toggledTask = createTask(taskId, "Task", "Description", false);

        when(taskMapper.findById(taskId))
                .thenReturn(Optional.of(task))
                .thenReturn(Optional.of(toggledTask));

        // When: 完了状態を切り替え
        Task result = taskService.toggleTaskCompletion(taskId);

        // Then: 完了→未完了に切り替わること
        assertThat(result.getCompleted()).isFalse();
        verify(taskMapper, times(1)).update(task);
        assertThat(task.getCompleted()).isFalse();
    }

    // ===== 異常系テスト =====

    @Test
    void testGetTaskById_NotFound() {
        // Given: 存在しないIDを指定
        Long nonExistentId = 999L;

        when(taskMapper.findById(nonExistentId)).thenReturn(Optional.empty());

        // When & Then: TaskNotFoundExceptionがスローされること
        assertThatThrownBy(() -> taskService.getTaskById(nonExistentId))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("Task not found with id: " + nonExistentId);

        verify(taskMapper, times(1)).findById(nonExistentId);
    }

    @Test
    void testUpdateTask_NotFound() {
        // Given: 存在しないIDで更新を試みる
        Long nonExistentId = 999L;
        Task updateData = new Task();
        updateData.setTitle("Updated Title");
        updateData.setCompleted(false);

        when(taskMapper.findById(nonExistentId)).thenReturn(Optional.empty());

        // When & Then: TaskNotFoundExceptionがスローされること
        assertThatThrownBy(() -> taskService.updateTask(nonExistentId, updateData))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("Task not found with id: " + nonExistentId);

        verify(taskMapper, times(1)).findById(nonExistentId);
        verify(taskMapper, never()).update(any(Task.class)); // updateは実行されない
    }

    @Test
    void testDeleteTask_NotFound() {
        // Given: 存在しないIDで削除を試みる
        Long nonExistentId = 999L;

        when(taskMapper.findById(nonExistentId)).thenReturn(Optional.empty());

        // When & Then: TaskNotFoundExceptionがスローされること
        assertThatThrownBy(() -> taskService.deleteTask(nonExistentId))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("Task not found with id: " + nonExistentId);

        verify(taskMapper, times(1)).findById(nonExistentId);
        verify(taskMapper, never()).deleteById(anyLong()); // deleteは実行されない
    }

    @Test
    void testToggleTaskCompletion_NotFound() {
        // Given: 存在しないIDで完了状態切り替えを試みる
        Long nonExistentId = 999L;

        when(taskMapper.findById(nonExistentId)).thenReturn(Optional.empty());

        // When & Then: TaskNotFoundExceptionがスローされること
        assertThatThrownBy(() -> taskService.toggleTaskCompletion(nonExistentId))
                .isInstanceOf(TaskNotFoundException.class)
                .hasMessageContaining("Task not found with id: " + nonExistentId);

        verify(taskMapper, times(1)).findById(nonExistentId);
        verify(taskMapper, never()).update(any(Task.class)); // updateは実行されない
    }

    // ===== ヘルパーメソッド =====

    /**
     * テスト用のTaskオブジェクトを作成
     * バリデーション要件に準拠：title必須100文字以内、description500文字以内、completed必須
     */
    private Task createTask(Long id, String title, String description, Boolean completed) {
        Task task = new Task();
        task.setId(id);
        task.setTitle(title);
        task.setDescription(description);
        task.setCompleted(completed);
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
        return task;
    }
}
