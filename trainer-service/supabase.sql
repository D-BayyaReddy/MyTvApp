-- Run with psql against a new installation. The core tables stay outside the exposed API schemas.
\set ON_ERROR_STOP on
begin;
create schema trainer;
revoke all on schema trainer from public, anon, authenticated;
set local search_path=trainer,pg_catalog;
\ir schema.sql
create role trainer_gateway nologin nosuperuser nobypassrls;
grant usage on schema trainer to trainer_gateway;
grant select,insert,update on all tables in schema trainer to trainer_gateway;
alter table gym_memberships add foreign key(user_id) references auth.users(id);

-- Identity settings are set transaction-locally by the gateway after Auth verification.
create function trainer.staff_gym() returns uuid language sql stable security definer
set search_path=pg_catalog,trainer as $$
 select gym_id from trainer.gym_memberships where user_id=nullif(current_setting('trainer.user_id',true),'')::uuid
$$;
create function trainer.device_gym() returns uuid language sql stable security definer
set search_path=pg_catalog,trainer as $$
 select gym_id from trainer.tv_devices where token_hash=nullif(current_setting('trainer.token_hash',true),'')
$$;
revoke all on function trainer.staff_gym(),trainer.device_gym() from public;
grant execute on function trainer.staff_gym(),trainer.device_gym() to trainer_gateway;
do $$
declare item record; tenant text;
begin
 for item in select tablename from pg_tables where schemaname='trainer' loop
   tenant:=case when item.tablename='gyms' then 'id' else 'gym_id' end;
   execute format('alter table trainer.%I enable row level security',item.tablename);
   execute format('create policy staff_tenant on trainer.%I to trainer_gateway using (%I=(select trainer.staff_gym())) with check (%I=(select trainer.staff_gym()))',item.tablename,tenant,tenant);
   if item.tablename in ('gyms','trainers','trainer_profiles','trainer_status','trainer_shifts','trainer_attendance',
      'personal_training_sessions','client_display_preferences','trainer_leave','overlay_settings','tv_devices') then
      execute format('create policy projection_reader on trainer.%I for select to trainer_gateway using (%I=(select trainer.device_gym()))',item.tablename,tenant);
   end if;
 end loop;
end $$;
-- A one-time high-entropy code is consumed atomically. The browser and TV have no database login.
create function trainer.redeem(code_hash text, new_hash text) returns boolean
language plpgsql security definer set search_path=pg_catalog,trainer as $$
begin
 update trainer.tv_devices set token_hash=new_hash,pairing_hash=null where pairing_hash=code_hash and expires>now();
 return found;
end $$;
revoke all on function trainer.redeem(text,text) from public;
grant execute on function trainer.redeem(text,text) to trainer_gateway;

-- Only the service-side Realtime listener subscribes. Payloads contain no member records.
create table public.trainer_revisions(gym_id uuid primary key references trainer.gyms, revision bigint not null);
alter table public.trainer_revisions enable row level security;
revoke all on public.trainer_revisions from public,anon,authenticated;
grant select on public.trainer_revisions to service_role;
create function trainer.invalidate() returns trigger language plpgsql security definer
set search_path=pg_catalog,trainer as $$
begin
 insert into public.trainer_revisions values(new.id,new.revision)
 on conflict(gym_id) do update set revision=excluded.revision;
 return new;
end $$;
revoke all on function trainer.invalidate() from public;
create trigger gym_revision after update of revision on trainer.gyms for each row execute function trainer.invalidate();
alter publication supabase_realtime add table public.trainer_revisions;
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('trainer-photos','trainer-photos',false,1500000,array['image/jpeg']);
commit;

