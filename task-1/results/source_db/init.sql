CREATE TABLE users_extended (
    user_id INTEGER PRIMARY KEY,
    full_name TEXT NOT NULL,
    segment TEXT NOT NULL,
    registration_date DATE NOT NULL
);

CREATE TABLE orders (
    order_id INTEGER PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users_extended(user_id),
    order_status TEXT NOT NULL,
    order_amount NUMERIC(12, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE payments (
    payment_id INTEGER PRIMARY KEY,
    order_id INTEGER NOT NULL REFERENCES orders(order_id),
    payment_status TEXT NOT NULL,
    paid_amount NUMERIC(12, 2) NOT NULL,
    paid_at TIMESTAMP
);

INSERT INTO users_extended (user_id, full_name, segment, registration_date) VALUES
(101, 'Anna Petrova', 'premium', '2024-01-15'),
(102, 'Ivan Sokolov', 'mass', '2024-03-21'),
(103, 'Maria Ivanova', 'premium', '2024-05-10'),
(104, 'Pavel Smirnov', 'mass', '2024-07-02'),
(105, 'Elena Volkova', 'new', '2025-01-11');

INSERT INTO orders (order_id, user_id, order_status, order_amount, created_at) VALUES
(1, 101, 'completed', 12000.00, '2026-05-01 09:00:00'),
(2, 102, 'completed', 4500.00, '2026-05-01 09:10:00'),
(3, 103, 'processing', 7800.00, '2026-05-01 09:20:00'),
(4, 104, 'completed', 2100.00, '2026-05-01 09:30:00'),
(5, 105, 'cancelled', 9900.00, '2026-05-01 09:40:00'),
(6, 101, 'completed', 15600.00, '2026-05-01 09:50:00'),
(7, 102, 'completed', 3200.00, '2026-05-01 10:00:00'),
(8, 103, 'completed', 8800.00, '2026-05-01 10:10:00');

INSERT INTO payments (payment_id, order_id, payment_status, paid_amount, paid_at) VALUES
(1001, 1, 'paid', 12000.00, '2026-05-01 09:02:00'),
(1002, 2, 'paid', 4500.00, '2026-05-01 09:12:00'),
(1003, 3, 'pending', 0.00, NULL),
(1004, 4, 'paid', 2100.00, '2026-05-01 09:33:00'),
(1005, 5, 'cancelled', 0.00, NULL),
(1006, 6, 'paid', 15600.00, '2026-05-01 09:51:00'),
(1007, 7, 'paid', 3200.00, '2026-05-01 10:01:00'),
(1008, 8, 'paid', 8800.00, '2026-05-01 10:11:00');