# Task Management API - cURLテストコマンド集

## アプリケーション起動

```bash
mvn spring-boot:run
```

アプリケーションは `http://localhost:8080` で起動します。

---

## エンドポイント一覧

| メソッド | エンドポイント | 説明 | ステータスコード |
|---------|---------------|------|----------------|
| GET | /api/tasks | 全タスク取得 | 200 OK |
| GET | /api/tasks/{id} | 特定タスク取得 | 200 OK / 404 Not Found |
| POST | /api/tasks | タスク作成 | 201 Created |
| PUT | /api/tasks/{id} | タスク更新 | 200 OK / 404 Not Found |
| DELETE | /api/tasks/{id} | タスク削除 | 204 No Content / 404 Not Found |
| PATCH | /api/tasks/{id}/toggle | 完了状態切り替え | 200 OK / 404 Not Found |

---

## 重要: 日本語文字エンコーディングについて

**問題:**
Windows環境（コマンドプロンプト、PowerShell、Git Bash）で日本語を含むJSONを直接curlコマンドに渡すと、文字エンコーディングの問題でエラーが発生します。

**エラー例:**
```
JSON parse error: Invalid UTF-8 start byte 0x82
```

**推奨される解決方法:**
日本語を含む場合は、**UTF-8で保存したJSONファイル**を使用してください。

---

## 1. タスク作成 (POST)

### 方法A: JSONファイルを使用（日本語対応・推奨）

**1. JSONファイルを作成（UTF-8で保存）:**
```bash
cat > task1.json << 'EOF'
{
  "title": "Spring Bootを学ぶ",
  "description": "REST APIの実装方法を理解する",
  "completed": false
}
EOF
```

**2. curlで送信:**
```bash
curl -i --noproxy localhost -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json; charset=UTF-8" \
  --data-binary @task1.json
```

### 方法B: コマンドラインから直接（英語のみ）

英語のみの場合は、直接コマンドラインから送信できます：

```bash
curl -i --noproxy localhost -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Study Spring Boot",
    "description": "Understanding implementation of REST API",
    "completed": false
  }'
```

### 期待されるレスポンス
```
HTTP/1.1 201 Created
Content-Type: application/json

{
  "id": 1,
  "title": "Spring Bootを学ぶ",
  "description": "REST APIの実装方法を理解する",
  "completed": false,
  "createdAt": "2025-11-01T10:00:00",
  "updatedAt": "2025-11-01T10:00:00"
}
```

### 追加でタスクを作成

**task2.json:**
```bash
cat > task2.json << 'EOF'
{
  "title": "MyBatisを学ぶ",
  "description": "SQLマッパーの使い方をマスターする",
  "completed": false
}
EOF

curl -i --noproxy localhost -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json; charset=UTF-8" \
  --data-binary @task2.json
```

**task3.json:**
```bash
cat > task3.json << 'EOF'
{
  "title": "テストを書く",
  "description": "JUnit5とAssertJでテストコードを作成",
  "completed": true
}
EOF

curl -i --noproxy localhost -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json; charset=UTF-8" \
  --data-binary @task3.json
```

---

## 2. 全タスク取得 (GET)

### リクエスト
```bash
curl -i --noproxy localhost http://localhost:8080/api/tasks
```

### 期待されるレスポンス
```
HTTP/1.1 200 OK
Content-Type: application/json

[
  {
    "id": 1,
    "title": "Spring Bootを学ぶ",
    "description": "REST APIの実装方法を理解する",
    "completed": false,
    "createdAt": "2025-11-01T10:00:00",
    "updatedAt": "2025-11-01T10:00:00"
  },
  {
    "id": 2,
    "title": "MyBatisを学ぶ",
    "description": "SQLマッパーの使い方をマスターする",
    "completed": false,
    "createdAt": "2025-11-01T10:01:00",
    "updatedAt": "2025-11-01T10:01:00"
  },
  {
    "id": 3,
    "title": "テストを書く",
    "description": "JUnit5とAssertJでテストコードを作成",
    "completed": true,
    "createdAt": "2025-11-01T10:02:00",
    "updatedAt": "2025-11-01T10:02:00"
  }
]
```

---

## 3. 特定タスク取得 (GET)

### リクエスト
```bash
curl -i --noproxy localhost http://localhost:8080/api/tasks/1
```

### 期待されるレスポンス
```
HTTP/1.1 200 OK
Content-Type: application/json

{
  "id": 1,
  "title": "Spring Bootを学ぶ",
  "description": "REST APIの実装方法を理解する",
  "completed": false,
  "createdAt": "2025-11-01T10:00:00",
  "updatedAt": "2025-11-01T10:00:00"
}
```

---

## 4. タスク更新 (PUT)

### リクエスト（JSONファイル使用）

**task-update.json:**
```bash
cat > task-update.json << 'EOF'
{
  "title": "Spring Boot完全マスター",
  "description": "REST API、MyBatis、テストまで完璧に",
  "completed": true
}
EOF

curl -i --noproxy localhost -X PUT http://localhost:8080/api/tasks/1 \
  -H "Content-Type: application/json; charset=UTF-8" \
  --data-binary @task-update.json
```

### 期待されるレスポンス
```
HTTP/1.1 200 OK
Content-Type: application/json

{
  "id": 1,
  "title": "Spring Boot完全マスター",
  "description": "REST API、MyBatis、テストまで完璧に",
  "completed": true,
  "createdAt": "2025-11-01T10:00:00",
  "updatedAt": "2025-11-01T10:05:00"
}
```

---

## 5. 完了状態切り替え (PATCH)

### 未完了→完了
```bash
curl -i --noproxy localhost -X PATCH http://localhost:8080/api/tasks/2/toggle
```

### 期待されるレスポンス
```
HTTP/1.1 200 OK
Content-Type: application/json

{
  "id": 2,
  "title": "MyBatisを学ぶ",
  "description": "SQLマッパーの使い方をマスターする",
  "completed": true,
  "createdAt": "2025-11-01T10:01:00",
  "updatedAt": "2025-11-01T10:06:00"
}
```

### 完了→未完了
```bash
curl -i --noproxy localhost -X PATCH http://localhost:8080/api/tasks/2/toggle
```

---

## 6. タスク削除 (DELETE)

### リクエスト
```bash
curl -i --noproxy localhost -X DELETE http://localhost:8080/api/tasks/3
```

### 期待されるレスポンス
```
HTTP/1.1 204 No Content
```

### 削除確認
```bash
curl -i --noproxy localhost http://localhost:8080/api/tasks/3
```

レスポンス: `404 Not Found`（削除されたため見つからない）

---

## 7. エラーケース

### 存在しないタスク取得 (404)
```bash
curl -i --noproxy localhost http://localhost:8080/api/tasks/999
```

**期待されるレスポンス:**
```
HTTP/1.1 404 Not Found
Content-Type: application/json

{
  "timestamp": "2025-11-01T10:10:00",
  "status": 404,
  "error": "Not Found",
  "message": "Task not found with id: 999",
  "path": "/api/tasks/999"
}
```

### バリデーションエラー (400)

**task-invalid.json:**
```bash
cat > task-invalid.json << 'EOF'
{
  "title": "",
  "description": "タイトルが空",
  "completed": false
}
EOF

curl -i --noproxy localhost -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json; charset=UTF-8" \
  --data-binary @task-invalid.json
```

**期待されるレスポンス:**
```
HTTP/1.1 400 Bad Request
Content-Type: application/json

{
  "timestamp": "2025-11-01T10:11:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Title is required",
  "path": "/api/tasks"
}
```

### タイトル文字数超過 (400)
```bash
curl -i -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d "{
    \"title\": \"$(printf 'a%.0s' {1..101})\",
    \"description\": \"101文字のタイトル\",
    \"completed\": false
  }"
```

---

## 一括テストスクリプト

すべてのエンドポイントを順番にテストするシェルスクリプト:

```bash
#!/bin/bash

echo "=== 1. タスク作成 ==="
curl -i -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"タスク1","description":"説明1","completed":false}'
echo -e "\n"

echo "=== 2. タスク作成 (2件目) ==="
curl -i -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"タスク2","description":"説明2","completed":false}'
echo -e "\n"

echo "=== 3. 全タスク取得 ==="
curl -i http://localhost:8080/api/tasks
echo -e "\n"

echo "=== 4. 特定タスク取得 (ID=1) ==="
curl -i http://localhost:8080/api/tasks/1
echo -e "\n"

echo "=== 5. タスク更新 (ID=1) ==="
curl -i -X PUT http://localhost:8080/api/tasks/1 \
  -H "Content-Type: application/json" \
  -d '{"title":"更新されたタスク","description":"更新された説明","completed":true}'
echo -e "\n"

echo "=== 6. 完了状態切り替え (ID=2) ==="
curl -i -X PATCH http://localhost:8080/api/tasks/2/toggle
echo -e "\n"

echo "=== 7. タスク削除 (ID=2) ==="
curl -i -X DELETE http://localhost:8080/api/tasks/2
echo -e "\n"

echo "=== 8. エラーケース: 存在しないタスク ==="
curl -i http://localhost:8080/api/tasks/999
echo -e "\n"

echo "=== テスト完了 ==="
```

---

## H2 Consoleアクセス

データベースの内容を確認したい場合:

```
URL: http://localhost:8080/h2-console
JDBC URL: jdbc:h2:mem:taskdb
Username: sa
Password: (空欄)
```
