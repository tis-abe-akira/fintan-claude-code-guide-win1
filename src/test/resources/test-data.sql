-- テストデータのクリーンアップ
DELETE FROM tasks;

-- テストデータの挿入（バリデーション要件に準拠）
-- title: 必須、100文字以内
-- description: 500文字以内
-- completed: 必須（Boolean）

INSERT INTO tasks (id, title, description, completed, created_at, updated_at)
VALUES (1, 'Task 1', 'Description for task 1', false, '2025-01-01 10:00:00', '2025-01-01 10:00:00');

INSERT INTO tasks (id, title, description, completed, created_at, updated_at)
VALUES (2, 'Task 2', 'Description for task 2', true, '2025-01-02 11:00:00', '2025-01-02 11:00:00');

INSERT INTO tasks (id, title, description, completed, created_at, updated_at)
VALUES (3, 'Find Me', 'This task should be found by title search', false, '2025-01-03 12:00:00', '2025-01-03 12:00:00');

INSERT INTO tasks (id, title, description, completed, created_at, updated_at)
VALUES (4, 'Another Task', 'Another description', true, '2025-01-04 13:00:00', '2025-01-04 13:00:00');

-- H2のシーケンスをリセット
ALTER TABLE tasks ALTER COLUMN id RESTART WITH 100;
