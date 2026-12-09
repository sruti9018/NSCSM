-- Demo-only accounts used by the local judge presentation profile.
-- Passwords are intentionally plain text here because MigratingPasswordEncoder
-- upgrades them to BCrypt immediately after the first successful login.
INSERT INTO users (username, password, fullname, mobile, gender, email, roll_)
VALUES ('test', '@123', 'NCSCM Administrator', '', '', 'gmg31514@gmail.com', 'admin');

INSERT INTO users (username, password, fullname, mobile, gender, email, roll_)
VALUES ('gmg31514', '@123', 'NCSCM User', '', '', 'gmg31514@gmail.com', 'users');
