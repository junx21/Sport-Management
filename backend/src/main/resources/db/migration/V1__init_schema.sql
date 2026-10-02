CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    role VARCHAR(50) NOT NULL
);

INSERT INTO users (email, password, first_name, last_name, role) VALUES 
('manager@sportivo.com', '$2a$10$W2neF9.6Agi6kAKVq8q3fec5dHW8KUA.b0VSIGdIZyUravWu.c2T2', 'Manager', 'User', 'MANAGER'),
('player@sportivo.com', '$2a$10$W2neF9.6Agi6kAKVq8q3fec5dHW8KUA.b0VSIGdIZyUravWu.c2T2', 'Player', 'User', 'PLAYER'),
('parent@sportivo.com', '$2a$10$W2neF9.6Agi6kAKVq8q3fec5dHW8KUA.b0VSIGdIZyUravWu.c2T2', 'Parent', 'User', 'PARENT');
-- Password for all is 'password'
