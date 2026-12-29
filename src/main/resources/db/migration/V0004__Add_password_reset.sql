-- UC-006: only the hash of the token is stored, so that nobody can use the content
-- of the database to reset a password
alter table security_user
    add column password_reset_hash varchar(64),
    add column password_reset_expires_at timestamp with time zone;

alter table security_user
    add constraint uk_security_user_password_reset_hash unique (password_reset_hash);
