PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
                                     id INTEGER PRIMARY KEY AUTOINCREMENT,
                                     username TEXT NOT NULL UNIQUE,
                                     password_hash TEXT NOT NULL,
                                     role TEXT NOT NULL CHECK (role IN ('ADMIN', 'WAITER')),
                                     active INTEGER NOT NULL DEFAULT 1,
                                     created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))
);

CREATE TABLE IF NOT EXISTS categories (
                                          id INTEGER PRIMARY KEY AUTOINCREMENT,
                                          name TEXT NOT NULL UNIQUE,
                                          active INTEGER NOT NULL DEFAULT 1,
                                          created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))
);

CREATE TABLE IF NOT EXISTS articles (
                                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                                        category_id INTEGER NOT NULL,
                                        name TEXT NOT NULL,
                                        price REAL NOT NULL CHECK (price >= 0),
                                        stock_qty INTEGER NOT NULL DEFAULT 0 CHECK (stock_qty >= 0),
                                        low_stock_threshold INTEGER NOT NULL DEFAULT 5 CHECK (low_stock_threshold >= 0),
                                        image_path TEXT,
                                        active INTEGER NOT NULL DEFAULT 1,
                                        created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
                                        FOREIGN KEY (category_id) REFERENCES categories(id)
                                            ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS sales (
                                     id INTEGER PRIMARY KEY AUTOINCREMENT,
                                     waiter_id INTEGER NOT NULL,
                                     total_amount REAL NOT NULL CHECK (total_amount >= 0),
                                     created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
                                     FOREIGN KEY (waiter_id) REFERENCES users(id)
                                         ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS sale_items (
                                          id INTEGER PRIMARY KEY AUTOINCREMENT,
                                          sale_id INTEGER NOT NULL,
                                          article_id INTEGER NOT NULL,
                                          quantity INTEGER NOT NULL CHECK (quantity > 0),
                                          unit_price REAL NOT NULL CHECK (unit_price >= 0),
                                          FOREIGN KEY (sale_id) REFERENCES sales(id)
                                              ON DELETE CASCADE,
                                          FOREIGN KEY (article_id) REFERENCES articles(id)
                                              ON UPDATE CASCADE ON DELETE RESTRICT
);

CREATE TABLE IF NOT EXISTS members (
                                       id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       name TEXT NOT NULL,
                                       role_label TEXT NOT NULL DEFAULT 'Member',
                                       active INTEGER NOT NULL DEFAULT 1
);
