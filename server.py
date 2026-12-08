# Сервер синхронизации для приложения «Мои финансы».
# Только стандартная библиотека Python, ничего устанавливать не нужно.
# Запуск:  python3 server.py

import html
import json
import sqlite3
import time
import traceback
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

DB_FILE = "server.db"
PORT = 8000

# Стандартные категории есть в каждом приложении, на сервере хранятся только их id.
# Названия нужны лишь для страницы /data.
DEFAULT_CATEGORIES = {
    "exp_food": "Продукты", "exp_transport": "Транспорт", "exp_fun": "Развлечения",
    "exp_utilities": "ЖКУ", "exp_cafe": "Кафе", "exp_other": "Другое (расход)",
    "inc_salary": "Зарплата", "inc_side": "Подработка", "inc_gift": "Подарки",
    "inc_other": "Другое (доход)",
}

# Таблицы, которые синхронизируются, и их поля.
# Во всех есть id, updated_at и deleted, поэтому правила для них одинаковые.
TABLES = {
    "operations": ["id", "type", "amount", "category_id", "comment", "date_time", "updated_at", "deleted"],
    "categories": ["id", "name", "color", "type", "updated_at", "deleted"],
    "budgets": ["id", "category_id", "amount", "updated_at", "deleted"],
    "goals": ["id", "name", "target", "color", "updated_at", "deleted"],
    "goal_deposits": ["id", "goal_id", "amount", "date_time", "comment", "updated_at", "deleted"],
}


def connect():
    conn = sqlite3.connect(DB_FILE)
    conn.row_factory = sqlite3.Row
    return conn


def init_db():
    conn = connect()
    conn.execute("CREATE TABLE IF NOT EXISTS operations ("
                 "id TEXT PRIMARY KEY, type INTEGER, amount REAL, category_id TEXT, "
                 "comment TEXT, date_time INTEGER, updated_at INTEGER, "
                 "deleted INTEGER, server_time INTEGER)")
    conn.execute("CREATE TABLE IF NOT EXISTS categories ("
                 "id TEXT PRIMARY KEY, name TEXT, color INTEGER, type INTEGER, "
                 "updated_at INTEGER, deleted INTEGER, server_time INTEGER)")
    conn.execute("CREATE TABLE IF NOT EXISTS budgets ("
                 "id TEXT PRIMARY KEY, category_id TEXT, amount REAL, "
                 "updated_at INTEGER, deleted INTEGER, server_time INTEGER)")
    conn.execute("CREATE TABLE IF NOT EXISTS goals ("
                 "id TEXT PRIMARY KEY, name TEXT, target REAL, color INTEGER, "
                 "updated_at INTEGER, deleted INTEGER, server_time INTEGER)")
    conn.execute("CREATE TABLE IF NOT EXISTS goal_deposits ("
                 "id TEXT PRIMARY KEY, goal_id TEXT, amount REAL, date_time INTEGER, "
                 "comment TEXT, updated_at INTEGER, deleted INTEGER, server_time INTEGER)")

    # база прошлой версии: добавляем колонку комментария, данные сохраняются
    columns = [r["name"] for r in conn.execute("PRAGMA table_info(goal_deposits)")]
    if "comment" not in columns:
        conn.execute("ALTER TABLE goal_deposits ADD COLUMN comment TEXT")
    conn.commit()
    conn.close()


def do_sync(data):
    now = int(time.time() * 1000)
    since = data.get("since", 0)

    # в консоль выводим, сколько записей каждого вида прислало приложение
    received = ", ".join("%s=%d" % (name, len(data.get(name, []))) for name in TABLES)
    print(time.strftime("%H:%M:%S"), "получено:", received)

    conn = connect()
    rejected = {}
    accepted = {}

    # 1. Принимаем изменения от приложения.
    # Конфликт: если на сервере версия записи новее, побеждает сервер
    # (правило «последнее изменение выигрывает», last-write-wins).
    for table, columns in TABLES.items():
        rejected[table] = []
        accepted[table] = []
        for row in data.get(table, []):
            old = conn.execute("SELECT updated_at FROM %s WHERE id = ?" % table, (row["id"],)).fetchone()
            if old is not None and old["updated_at"] > row["updated_at"]:
                rejected[table].append(row["id"])
                continue

            names = ", ".join(columns + ["server_time"])
            marks = ", ".join(["?"] * (len(columns) + 1))
            values = [row.get(c) for c in columns] + [now]
            conn.execute("INSERT OR REPLACE INTO %s (%s) VALUES (%s)" % (table, names, marks), values)
            accepted[table].append(row["id"])

    conn.commit()

    # 2. Отдаём приложению всё, что изменилось на сервере с прошлой синхронизации,
    # плюс серверные версии записей, которые выиграли конфликт.
    result = {}
    for table in TABLES:
        rows = []
        for r in conn.execute("SELECT * FROM %s WHERE server_time > ?" % table, (since,)):
            rows.append(dict(r))
        for row_id in rejected[table]:
            r = conn.execute("SELECT * FROM %s WHERE id = ?" % table, (row_id,)).fetchone()
            if r is not None:
                rows.append(dict(r))
        result[table] = rows

    conn.close()
    result["accepted"] = accepted
    result["server_time"] = now
    return result


def data_page():
    conn = connect()
    names = dict(DEFAULT_CATEGORIES)
    for r in conn.execute("SELECT id, name FROM categories"):
        names[r["id"]] = r["name"]

    ops = conn.execute("SELECT * FROM operations ORDER BY date_time DESC").fetchall()
    budgets = conn.execute("SELECT * FROM budgets ORDER BY updated_at DESC").fetchall()
    goals = conn.execute("SELECT g.*, COALESCE((SELECT SUM(d.amount) FROM goal_deposits d "
                         "WHERE d.goal_id = g.id AND d.deleted = 0), 0) AS saved "
                         "FROM goals g ORDER BY g.updated_at DESC").fetchall()
    conn.close()

    def fmt(ms):
        return datetime.fromtimestamp(ms / 1000).strftime("%d.%m.%Y %H:%M:%S")

    def cat(category_id):
        return html.escape(names.get(category_id, category_id or ""))

    op_lines = []
    for r in ops:
        kind = "доход" if r["type"] == 1 else "расход"
        status = "удалена" if r["deleted"] == 1 else "активна"
        style = ' style="color:#999"' if r["deleted"] == 1 else ""
        op_lines.append("<tr%s><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td></tr>" % (
            style, fmt(r["date_time"]), kind, cat(r["category_id"]), r["amount"],
            html.escape(r["comment"] or ""), status, fmt(r["updated_at"])))

    budget_lines = []
    for r in budgets:
        status = "удалён" if r["deleted"] == 1 else "активен"
        style = ' style="color:#999"' if r["deleted"] == 1 else ""
        budget_lines.append("<tr%s><td>%s</td><td>%s</td><td>%s</td><td>%s</td></tr>" % (
            style, cat(r["category_id"]), r["amount"], status, fmt(r["updated_at"])))

    goal_lines = []
    for r in goals:
        status = "удалена" if r["deleted"] == 1 else "активна"
        style = ' style="color:#999"' if r["deleted"] == 1 else ""
        goal_lines.append("<tr%s><td>%s</td><td>%s</td><td>%s</td><td>%s</td><td>%s</td></tr>" % (
            style, html.escape(r["name"] or ""), r["saved"], r["target"], status, fmt(r["updated_at"])))

    return ("<!DOCTYPE html><html><head><meta charset='utf-8'><title>Данные сервера</title>"
            "<style>body{font-family:sans-serif;margin:24px}table{border-collapse:collapse}"
            "td,th{border:1px solid #ccc;padding:6px 12px;text-align:left}</style></head><body>"
            "<h2>Операции на сервере (%d)</h2><table>"
            "<tr><th>Дата операции</th><th>Тип</th><th>Категория</th><th>Сумма</th>"
            "<th>Комментарий</th><th>Статус</th><th>Изменена</th></tr>%s</table>"
            "<h2>Лимиты бюджета (%d)</h2><table>"
            "<tr><th>Категория</th><th>Лимит в месяц</th><th>Статус</th><th>Изменён</th></tr>%s</table>"
            "<h2>Цели (%d)</h2><table>"
            "<tr><th>Цель</th><th>Накоплено</th><th>Нужно</th><th>Статус</th><th>Изменена</th></tr>%s</table>"
            "<p>Обновить: F5</p></body></html>"
            % (len(ops), "".join(op_lines), len(budgets), "".join(budget_lines),
               len(goals), "".join(goal_lines)))


class Handler(BaseHTTPRequestHandler):

    def send_page(self, text, content_type):
        body = text.encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", content_type + "; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path == "/data":
            self.send_page(data_page(), "text/html")
            return

        # Страница для проверки в браузере: http://localhost:8000
        conn = connect()
        n_ops = conn.execute("SELECT COUNT(*) FROM operations WHERE deleted = 0").fetchone()[0]
        n_deleted = conn.execute("SELECT COUNT(*) FROM operations WHERE deleted = 1").fetchone()[0]
        n_cats = conn.execute("SELECT COUNT(*) FROM categories WHERE deleted = 0").fetchone()[0]
        n_budgets = conn.execute("SELECT COUNT(*) FROM budgets WHERE deleted = 0").fetchone()[0]
        n_goals = conn.execute("SELECT COUNT(*) FROM goals WHERE deleted = 0").fetchone()[0]
        conn.close()
        text = ("Сервер работает.\nОпераций: %d\nУдалённых (помечены, не стёрты): %d\n"
                "Своих категорий: %d\nЛимитов бюджета: %d\nЦелей: %d\n\nВсе данные таблицей: http://localhost:%d/data\n"
                % (n_ops, n_deleted, n_cats, n_budgets, n_goals, PORT))
        self.send_page(text, "text/plain")

    def do_POST(self):
        if self.path != "/sync":
            self.send_error(404)
            return
        try:
            length = int(self.headers.get("Content-Length", 0))
            data = json.loads(self.rfile.read(length).decode("utf-8"))
            result = do_sync(data)
        except Exception as e:
            print("Ошибка при синхронизации:")
            traceback.print_exc()
            self.send_error(400)
            return

        body = json.dumps(result).encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format, *args):
        print(time.strftime("%H:%M:%S"), self.command, self.path)


if __name__ == "__main__":
    init_db()
    server = ThreadingHTTPServer(("0.0.0.0", PORT), Handler)
    print("Сервер запущен: http://localhost:%d  (остановить: Ctrl+C)" % PORT)
    server.serve_forever()
