package com.example.taskapi.infrastructure.mapper;

import com.example.taskapi.domain.model.Task;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.jdbc.Sql;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Sql(scripts = "/test-data.sql")
class TaskMapperTest {

    @Autowired
    private TaskMapper taskMapper;

    // ===== 基本的なCRUD操作のテスト =====

    @Test
    void testInsert() {
        // Given: バリデーション要件に準拠したタスクを作成
        Task task = new Task();
        task.setTitle("New Task"); // 必須、100文字以内
        task.setDescription("New Description"); // 500文字以内
        task.setCompleted(false); // 必須

        // When: タスクを挿入
        taskMapper.insert(task);

        // Then: IDが自動生成されること
        assertThat(task.getId()).isNotNull();
        assertThat(task.getId()).isGreaterThan(0L);

        // データベースから取得して確認
        Optional<Task> found = taskMapper.findById(task.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getTitle()).isEqualTo("New Task");
        assertThat(found.get().getDescription()).isEqualTo("New Description");
        assertThat(found.get().getCompleted()).isFalse();
        assertThat(found.get().getCreatedAt()).isNotNull();
        assertThat(found.get().getUpdatedAt()).isNotNull();
    }

    @Test
    void testFindById() {
        // When: 存在するIDで検索
        Optional<Task> result = taskMapper.findById(1L);

        // Then: タスクが取得できること
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(1L);
        assertThat(result.get().getTitle()).isEqualTo("Task 1");
        assertThat(result.get().getDescription()).isEqualTo("Description for task 1");
        assertThat(result.get().getCompleted()).isFalse();
    }

    @Test
    void testFindById_NotFound() {
        // When: 存在しないIDで検索
        Optional<Task> result = taskMapper.findById(999L);

        // Then: Optional.emptyが返されること
        assertThat(result).isEmpty();
    }

    @Test
    void testFindAll() {
        // When: 全件取得
        List<Task> tasks = taskMapper.findAll();

        // Then: 4件のタスクが取得できること
        assertThat(tasks).hasSize(4);
        assertThat(tasks).extracting(Task::getTitle)
                .containsExactly("Task 1", "Task 2", "Find Me", "Another Task");
    }

    @Test
    void testUpdate() {
        // Given: 既存のタスクを取得
        Task task = taskMapper.findById(1L).orElseThrow();
        String originalTitle = task.getTitle();

        // When: タスクを更新
        task.setTitle("Updated Task");
        task.setDescription("Updated Description");
        task.setCompleted(true);
        taskMapper.update(task);

        // Then: 更新が反映されること
        Task updated = taskMapper.findById(1L).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("Updated Task");
        assertThat(updated.getDescription()).isEqualTo("Updated Description");
        assertThat(updated.getCompleted()).isTrue();
        // updated_atは自動更新される
        assertThat(updated.getUpdatedAt()).isNotNull();
    }

    @Test
    void testDeleteById() {
        // Given: 削除対象のIDが存在することを確認
        assertThat(taskMapper.findById(1L)).isPresent();

        // When: タスクを削除
        taskMapper.deleteById(1L);

        // Then: タスクが削除されること
        assertThat(taskMapper.findById(1L)).isEmpty();
    }

    // ===== カスタムメソッドのテスト =====

    @Test
    void testFindByCompleted_True() {
        // When: 完了タスクを検索
        List<Task> completedTasks = taskMapper.findByCompleted(true);

        // Then: 完了済みタスクのみが取得されること
        assertThat(completedTasks).hasSize(2);
        assertThat(completedTasks).allMatch(Task::getCompleted);
        assertThat(completedTasks).extracting(Task::getTitle)
                .containsExactlyInAnyOrder("Task 2", "Another Task");
    }

    @Test
    void testFindByCompleted_False() {
        // When: 未完了タスクを検索
        List<Task> incompleteTasks = taskMapper.findByCompleted(false);

        // Then: 未完了タスクのみが取得されること
        assertThat(incompleteTasks).hasSize(2);
        assertThat(incompleteTasks).allMatch(task -> !task.getCompleted());
        assertThat(incompleteTasks).extracting(Task::getTitle)
                .containsExactlyInAnyOrder("Task 1", "Find Me");
    }

    @Test
    void testFindByTitleContaining() {
        // When: タイトルで部分一致検索
        List<Task> tasks = taskMapper.findByTitleContaining("Find");

        // Then: 該当するタスクが取得されること
        assertThat(tasks).hasSize(1);
        assertThat(tasks.get(0).getTitle()).isEqualTo("Find Me");
    }

    @Test
    void testFindByTitleContaining_NoMatch() {
        // When: 該当しないキーワードで検索
        List<Task> tasks = taskMapper.findByTitleContaining("NonExistent");

        // Then: 空のリストが返されること
        assertThat(tasks).isEmpty();
    }

    @Test
    void testFindByTitleContaining_CaseSensitive() {
        // When: 大文字で検索（H2は大文字小文字を区別する）
        List<Task> tasks = taskMapper.findByTitleContaining("Task");

        // Then: "Task"を含む3件のタスクが取得されること
        assertThat(tasks).hasSize(3);
        assertThat(tasks).extracting(Task::getTitle)
                .containsExactlyInAnyOrder("Task 1", "Task 2", "Another Task");
    }

    @Test
    void testFindAllOrderByCreatedAt_ASC() {
        // When: 作成日時昇順で取得
        List<Task> tasks = taskMapper.findAllOrderByCreatedAt("ASC");

        // Then: 作成日時の昇順で取得されること
        assertThat(tasks).hasSize(4);
        assertThat(tasks).extracting(Task::getTitle)
                .containsExactly("Task 1", "Task 2", "Find Me", "Another Task");
    }

    @Test
    void testFindAllOrderByCreatedAt_DESC() {
        // When: 作成日時降順で取得
        List<Task> tasks = taskMapper.findAllOrderByCreatedAt("DESC");

        // Then: 作成日時の降順で取得されること
        assertThat(tasks).hasSize(4);
        assertThat(tasks).extracting(Task::getTitle)
                .containsExactly("Another Task", "Find Me", "Task 2", "Task 1");
    }

    @Test
    void testFindAllOrderByCreatedAt_DefaultASC() {
        // When: 不正な並び順を指定（デフォルトでASCになる）
        List<Task> tasks = taskMapper.findAllOrderByCreatedAt("INVALID");

        // Then: デフォルトでASCになること
        assertThat(tasks).hasSize(4);
        assertThat(tasks).extracting(Task::getTitle)
                .containsExactly("Task 1", "Task 2", "Find Me", "Another Task");
    }

    // ===== バリデーション境界値テスト =====

    @Test
    void testInsert_WithMaxLengthTitle() {
        // Given: 最大長（100文字）のタイトル
        String maxTitle = "a".repeat(100);
        Task task = new Task();
        task.setTitle(maxTitle);
        task.setDescription("Description");
        task.setCompleted(false);

        // When: タスクを挿入
        taskMapper.insert(task);

        // Then: 正常に挿入されること
        assertThat(task.getId()).isNotNull();
        Task found = taskMapper.findById(task.getId()).orElseThrow();
        assertThat(found.getTitle()).hasSize(100);
    }

    @Test
    void testInsert_WithMaxLengthDescription() {
        // Given: 最大長（500文字）の説明
        String maxDescription = "b".repeat(500);
        Task task = new Task();
        task.setTitle("Test Task");
        task.setDescription(maxDescription);
        task.setCompleted(false);

        // When: タスクを挿入
        taskMapper.insert(task);

        // Then: 正常に挿入されること
        assertThat(task.getId()).isNotNull();
        Task found = taskMapper.findById(task.getId()).orElseThrow();
        assertThat(found.getDescription()).hasSize(500);
    }

    @Test
    void testInsert_WithNullDescription() {
        // Given: descriptionがnull（任意項目）
        Task task = new Task();
        task.setTitle("Task without description");
        task.setDescription(null);
        task.setCompleted(false);

        // When: タスクを挿入
        taskMapper.insert(task);

        // Then: 正常に挿入されること
        assertThat(task.getId()).isNotNull();
        Task found = taskMapper.findById(task.getId()).orElseThrow();
        assertThat(found.getDescription()).isNull();
    }
}
