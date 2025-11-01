package com.example.taskapi.presentation.controller;

import com.example.taskapi.application.service.TaskService;
import com.example.taskapi.domain.exception.TaskNotFoundException;
import com.example.taskapi.domain.model.Task;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TaskService taskService;

    // ===== GET /api/tasks =====

    @Test
    void testGetAllTasks_Success() throws Exception {
        // Given: 複数のタスクが存在
        Task task1 = createTask(1L, "Task 1", "Description 1", false);
        Task task2 = createTask(2L, "Task 2", "Description 2", true);
        List<Task> tasks = Arrays.asList(task1, task2);

        when(taskService.getAllTasks()).thenReturn(tasks);

        // When & Then: 200 OKと全タスクが返されること
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id", is(1)))
                .andExpect(jsonPath("$[0].title", is("Task 1")))
                .andExpect(jsonPath("$[0].description", is("Description 1")))
                .andExpect(jsonPath("$[0].completed", is(false)))
                .andExpect(jsonPath("$[1].id", is(2)))
                .andExpect(jsonPath("$[1].title", is("Task 2")))
                .andExpect(jsonPath("$[1].completed", is(true)));

        verify(taskService, times(1)).getAllTasks();
    }

    @Test
    void testGetAllTasks_EmptyList() throws Exception {
        // Given: タスクが存在しない
        when(taskService.getAllTasks()).thenReturn(Collections.emptyList());

        // When & Then: 200 OKと空配列が返されること
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(0)));

        verify(taskService, times(1)).getAllTasks();
    }

    // ===== GET /api/tasks/{id} =====

    @Test
    void testGetTaskById_Success() throws Exception {
        // Given: 特定のIDのタスクが存在
        Long taskId = 1L;
        Task task = createTask(taskId, "Task 1", "Description 1", false);

        when(taskService.getTaskById(taskId)).thenReturn(task);

        // When & Then: 200 OKとタスクが返されること
        mockMvc.perform(get("/api/tasks/{id}", taskId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.title", is("Task 1")))
                .andExpect(jsonPath("$.description", is("Description 1")))
                .andExpect(jsonPath("$.completed", is(false)));

        verify(taskService, times(1)).getTaskById(taskId);
    }

    @Test
    void testGetTaskById_NotFound() throws Exception {
        // Given: 存在しないIDを指定
        Long nonExistentId = 999L;

        when(taskService.getTaskById(nonExistentId))
                .thenThrow(new TaskNotFoundException("Task not found with id: " + nonExistentId));

        // When & Then: 404 Not Foundが返されること
        mockMvc.perform(get("/api/tasks/{id}", nonExistentId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message", containsString("Task not found")));

        verify(taskService, times(1)).getTaskById(nonExistentId);
    }

    // ===== POST /api/tasks =====

    @Test
    void testCreateTask_Success() throws Exception {
        // Given: 有効なタスク作成リクエスト
        Task newTask = new Task();
        newTask.setTitle("New Task");
        newTask.setDescription("New Description");
        newTask.setCompleted(false);

        Task createdTask = createTask(1L, "New Task", "New Description", false);

        when(taskService.createTask(any(Task.class))).thenReturn(createdTask);

        // When & Then: 201 Createdとタスクが返されること
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.title", is("New Task")))
                .andExpect(jsonPath("$.description", is("New Description")))
                .andExpect(jsonPath("$.completed", is(false)));

        verify(taskService, times(1)).createTask(any(Task.class));
    }

    @Test
    void testCreateTask_WithoutDescription() throws Exception {
        // Given: description無しのタスク作成リクエスト（descriptionは任意項目）
        Task newTask = new Task();
        newTask.setTitle("Task without description");
        newTask.setCompleted(false);

        Task createdTask = createTask(1L, "Task without description", null, false);

        when(taskService.createTask(any(Task.class))).thenReturn(createdTask);

        // When & Then: 201 Createdが返されること
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.title", is("Task without description")))
                .andExpect(jsonPath("$.description", nullValue()))
                .andExpect(jsonPath("$.completed", is(false)));

        verify(taskService, times(1)).createTask(any(Task.class));
    }

    @Test
    void testCreateTask_TitleIsBlank() throws Exception {
        // Given: titleが空文字のリクエスト（@NotBlankバリデーション）
        Task newTask = new Task();
        newTask.setTitle("");
        newTask.setDescription("Description");
        newTask.setCompleted(false);

        // When & Then: 400 Bad Requestとバリデーションエラーが返されること
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message", containsString("Title is required")));

        verify(taskService, never()).createTask(any(Task.class));
    }

    @Test
    void testCreateTask_TitleIsNull() throws Exception {
        // Given: titleがnullのリクエスト
        Task newTask = new Task();
        newTask.setTitle(null);
        newTask.setDescription("Description");
        newTask.setCompleted(false);

        // When & Then: 400 Bad Requestが返されること
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Title is required")));

        verify(taskService, never()).createTask(any(Task.class));
    }

    @Test
    void testCreateTask_TitleTooLong() throws Exception {
        // Given: titleが101文字（@Size(max=100)バリデーション）
        String longTitle = "a".repeat(101);
        Task newTask = new Task();
        newTask.setTitle(longTitle);
        newTask.setDescription("Description");
        newTask.setCompleted(false);

        // When & Then: 400 Bad Requestが返されること
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Title must be 100 characters or less")));

        verify(taskService, never()).createTask(any(Task.class));
    }

    @Test
    void testCreateTask_DescriptionTooLong() throws Exception {
        // Given: descriptionが501文字（@Size(max=500)バリデーション）
        String longDescription = "a".repeat(501);
        Task newTask = new Task();
        newTask.setTitle("Valid Title");
        newTask.setDescription(longDescription);
        newTask.setCompleted(false);

        // When & Then: 400 Bad Requestが返されること
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Description must be 500 characters or less")));

        verify(taskService, never()).createTask(any(Task.class));
    }

    @Test
    void testCreateTask_CompletedIsNull() throws Exception {
        // Given: completedがnullのリクエスト（@NotNullバリデーション）
        Task newTask = new Task();
        newTask.setTitle("Task Title");
        newTask.setDescription("Description");
        newTask.setCompleted(null);

        // When & Then: 400 Bad Requestが返されること
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newTask)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Completed status is required")));

        verify(taskService, never()).createTask(any(Task.class));
    }

    // ===== PUT /api/tasks/{id} =====

    @Test
    void testUpdateTask_Success() throws Exception {
        // Given: 有効な更新リクエスト
        Long taskId = 1L;
        Task updateData = new Task();
        updateData.setTitle("Updated Title");
        updateData.setDescription("Updated Description");
        updateData.setCompleted(true);

        Task updatedTask = createTask(taskId, "Updated Title", "Updated Description", true);

        when(taskService.updateTask(eq(taskId), any(Task.class))).thenReturn(updatedTask);

        // When & Then: 200 OKと更新後のタスクが返されること
        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateData)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.title", is("Updated Title")))
                .andExpect(jsonPath("$.description", is("Updated Description")))
                .andExpect(jsonPath("$.completed", is(true)));

        verify(taskService, times(1)).updateTask(eq(taskId), any(Task.class));
    }

    @Test
    void testUpdateTask_NotFound() throws Exception {
        // Given: 存在しないIDで更新
        Long nonExistentId = 999L;
        Task updateData = new Task();
        updateData.setTitle("Updated Title");
        updateData.setCompleted(false);

        when(taskService.updateTask(eq(nonExistentId), any(Task.class)))
                .thenThrow(new TaskNotFoundException("Task not found with id: " + nonExistentId));

        // When & Then: 404 Not Foundが返されること
        mockMvc.perform(put("/api/tasks/{id}", nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateData)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Task not found")));

        verify(taskService, times(1)).updateTask(eq(nonExistentId), any(Task.class));
    }

    @Test
    void testUpdateTask_TitleIsBlank() throws Exception {
        // Given: titleが空文字の更新リクエスト
        Long taskId = 1L;
        Task updateData = new Task();
        updateData.setTitle("");
        updateData.setDescription("Updated Description");
        updateData.setCompleted(true);

        // When & Then: 400 Bad Requestが返されること
        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateData)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Title is required")));

        verify(taskService, never()).updateTask(eq(taskId), any(Task.class));
    }

    @Test
    void testUpdateTask_TitleTooLong() throws Exception {
        // Given: titleが101文字の更新リクエスト
        Long taskId = 1L;
        String longTitle = "a".repeat(101);
        Task updateData = new Task();
        updateData.setTitle(longTitle);
        updateData.setCompleted(true);

        // When & Then: 400 Bad Requestが返されること
        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateData)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Title must be 100 characters or less")));

        verify(taskService, never()).updateTask(eq(taskId), any(Task.class));
    }

    // ===== DELETE /api/tasks/{id} =====

    @Test
    void testDeleteTask_Success() throws Exception {
        // Given: 削除対象のタスクが存在
        Long taskId = 1L;

        doNothing().when(taskService).deleteTask(taskId);

        // When & Then: 204 No Contentが返されること
        mockMvc.perform(delete("/api/tasks/{id}", taskId))
                .andExpect(status().isNoContent())
                .andExpect(content().string("")); // ボディは空

        verify(taskService, times(1)).deleteTask(taskId);
    }

    @Test
    void testDeleteTask_NotFound() throws Exception {
        // Given: 存在しないIDで削除
        Long nonExistentId = 999L;

        doThrow(new TaskNotFoundException("Task not found with id: " + nonExistentId))
                .when(taskService).deleteTask(nonExistentId);

        // When & Then: 404 Not Foundが返されること
        mockMvc.perform(delete("/api/tasks/{id}", nonExistentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Task not found")));

        verify(taskService, times(1)).deleteTask(nonExistentId);
    }

    // ===== PATCH /api/tasks/{id}/toggle =====

    @Test
    void testToggleTaskCompletion_Success() throws Exception {
        // Given: 完了状態を切り替えるタスクが存在
        Long taskId = 1L;
        Task toggledTask = createTask(taskId, "Task", "Description", true);

        when(taskService.toggleTaskCompletion(taskId)).thenReturn(toggledTask);

        // When & Then: 200 OKと切り替え後のタスクが返されること
        mockMvc.perform(patch("/api/tasks/{id}/toggle", taskId))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.completed", is(true)));

        verify(taskService, times(1)).toggleTaskCompletion(taskId);
    }

    @Test
    void testToggleTaskCompletion_NotFound() throws Exception {
        // Given: 存在しないIDで完了状態切り替え
        Long nonExistentId = 999L;

        when(taskService.toggleTaskCompletion(nonExistentId))
                .thenThrow(new TaskNotFoundException("Task not found with id: " + nonExistentId));

        // When & Then: 404 Not Foundが返されること
        mockMvc.perform(patch("/api/tasks/{id}/toggle", nonExistentId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("Task not found")));

        verify(taskService, times(1)).toggleTaskCompletion(nonExistentId);
    }

    // ===== ヘルパーメソッド =====

    /**
     * テスト用のTaskオブジェクトを作成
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
