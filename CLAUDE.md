# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## プロジェクト概要

Spring Boot 3.4とMyBatis 3を使用したタスク管理REST API。

**技術スタック:**
- Java 21
- Spring Boot 3.4.0
- MyBatis 3.0.3
- Flyway（データベースマイグレーション）
- H2 Database（インメモリ）
- JUnit 5、AssertJ、Mockito（テスト）
- JaCoCo（コードカバレッジ）
- Maven 3.9

## ビルドとテスト

```bash
# プロジェクトビルド
mvn clean install

# 全テスト実行
mvn test

# 特定のテストクラスのみ実行
mvn test -Dtest=TaskServiceTest

# 特定のテストメソッドのみ実行
mvn test -Dtest=TaskServiceTest#testGetAllTasks

# アプリケーション起動
mvn spring-boot:run
# → http://localhost:8080

# JaCoCoカバレッジレポート生成（テスト実行時に自動生成）
mvn clean test
# レポート: target/site/jacoco/index.html
# 要件: 80%以上の行カバレッジ
```

## アーキテクチャ

### レイヤー構造

4層のレイヤードアーキテクチャを採用:

```
Presentation層 (controller, dto, exception)
    ↓
Application層 (service)
    ↓
Infrastructure層 (mapper - MyBatis)
    ↓
Domain層 (model, exception)
```

**依存関係のルール:**
- 上位レイヤーから下位レイヤーへの依存のみ許可
- Infrastructure層はDomain層のインターフェースを実装
- Presentation層はApplication層のServiceを呼び出す

### MyBatisの構成

**重要: SQLは必ずXMLファイルに記述する**

- Mapperインターフェース: `src/main/java/com/example/taskapi/infrastructure/mapper/`
- Mapper XML: `src/main/resources/mapper/`
- アノテーション（@Select、@Insert等）の使用は禁止

**XMLとインターフェースの対応:**
```java
// TaskMapper.java
@Mapper
public interface TaskMapper {
    Optional<Task> findById(@Param("id") Long id);
}
```

```xml
<!-- TaskMapper.xml -->
<mapper namespace="com.example.taskapi.infrastructure.mapper.TaskMapper">
    <select id="findById" resultMap="taskResultMap">
        SELECT id, title, description, completed, created_at, updated_at
        FROM tasks
        WHERE id = #{id}
    </select>
</mapper>
```

**ResultMapの設定:**
- データベースのsnake_case（`created_at`）とJavaのcamelCase（`createdAt`）を`<resultMap>`で明示的にマッピング
- `mybatis.configuration.map-underscore-to-camel-case=true`も有効だが、ResultMapで明示的に定義

### トランザクション管理

- Serviceクラスに`@Transactional`を付与
- 読み取り専用操作には`@Transactional(readOnly = true)`を使用
- 更新・削除操作では存在確認後に処理を実行

### 例外処理

`GlobalExceptionHandler`で一元管理:
- `TaskNotFoundException` → 404 Not Found
- `MethodArgumentNotValidException` → 400 Bad Request（バリデーションエラー）
- `Exception` → 500 Internal Server Error

エラーレスポンスは`ErrorResponse` DTOで統一。

## データベース

### H2データベース

**重要: H2は大文字小文字を区別する**

- テーブル名: `tasks`
- 検索時の大文字小文字に注意（`LIKE '%Task%'`と`LIKE '%task%'`は異なる結果）

**H2 Consoleアクセス:**
```
URL: http://localhost:8080/h2-console
JDBC URL: jdbc:h2:mem:taskdb
Username: sa
Password: (空欄)
```

### Flywayマイグレーション

- マイグレーションファイル: `src/main/resources/db/migration/`
- 命名規則: `V{バージョン}__{説明}.sql` (例: `V1__create_tasks_table.sql`)
- アプリケーション起動時に自動実行

## テスト戦略

### Mapperテスト（統合テスト）

```java
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Sql(scripts = "/test-data.sql")
class TaskMapperTest {
    @Autowired
    private TaskMapper taskMapper;
    // 実際のデータベース操作をテスト
}
```

- `src/test/resources/test-data.sql`でテストデータを投入
- 実際のSQLとデータベースの動作を検証

### Serviceテスト（ユニットテスト）

```java
@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    @Mock
    private TaskMapper taskMapper;

    @InjectMocks
    private TaskService taskService;
    // Mapperをモック化してビジネスロジックのみテスト
}
```

### テストカバレッジ

- JaCoCoで80%以上の行カバレッジを要求
- `mvn test`でカバレッジチェックが自動実行
- カバレッジ不足時はビルドが失敗

## API手動テスト

`API_TEST.md`にcurlコマンド集を記載。

**日本語を含むJSONの送信:**
Windowsのコマンドライン環境では文字エンコーディング問題が発生するため、JSONファイルを使用:

```bash
# 1. UTF-8でJSONファイルを作成
cat > task1.json << 'EOF'
{
  "title": "日本語タイトル",
  "description": "説明",
  "completed": false
}
EOF

# 2. --data-binaryフラグでファイルを送信
curl -i --noproxy localhost -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json; charset=UTF-8" \
  --data-binary @task1.json
```

## バリデーション

Domainモデル（`Task.java`）でJakarta Bean Validationを使用:

```java
@NotBlank(message = "Title is required")
@Size(max = 100, message = "Title must be 100 characters or less")
private String title;

@Size(max = 500, message = "Description must be 500 characters or less")
private String description;

@NotNull(message = "Completed status is required")
private Boolean completed;
```

- ControllerでリクエストボディにvalidationError
- バリデーションエラーは`GlobalExceptionHandler`で捕捉し400エラーを返す

## 重要な設定ファイル

**application.properties:**
- MyBatisマッパーの場所: `mybatis.mapper-locations=classpath*:mapper/**/*.xml`
- Flywayマイグレーション: `spring.flyway.locations=classpath:db/migration`

**pom.xml:**
- JaCoCoプラグイン設定（80%カバレッジチェック）
- Java 21のコンパイラ設定
