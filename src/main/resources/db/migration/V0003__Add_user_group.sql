-- UC-001 BR-003: every registered user gets the USER role, so the group must exist.
-- Existing databases may already contain manually created groups. Move the sequence
-- behind them first, so that the insert cannot hit a used id.
select setval('security_group_seq', coalesce(max(id), 1), max(id) is not null)
from security_group;

insert into security_group (name)
select 'USER'
where not exists (select 1 from security_group where name = 'USER');
