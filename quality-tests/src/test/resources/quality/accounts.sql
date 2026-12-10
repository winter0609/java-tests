-- Synthetic users for the disposable, in-memory QA database only.
INSERT INTO users (username, password, enabled) VALUES ('qaowner', '{noop}qatest', true);
INSERT INTO users (username, password, enabled) VALUES ('qavet', '{noop}qatest', true);
INSERT INTO users (username, password, enabled) VALUES ('qaadmin', '{noop}qatest', true);
INSERT INTO users (username, password, enabled) VALUES ('qadisabled', '{noop}qatest', false);
INSERT INTO roles (username, role) VALUES ('qaowner', 'ROLE_OWNER_ADMIN');
INSERT INTO roles (username, role) VALUES ('qavet', 'ROLE_VET_ADMIN');
INSERT INTO roles (username, role) VALUES ('qaadmin', 'ROLE_ADMIN');
INSERT INTO roles (username, role) VALUES ('qadisabled', 'ROLE_OWNER_ADMIN');
