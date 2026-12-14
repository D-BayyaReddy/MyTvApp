create table gyms (
 id uuid primary key, name text not null, timezone text not null, operating_hours text not null default '{}',
 revision bigint not null default 0
);
create table gym_memberships (
 id uuid primary key, gym_id uuid not null references gyms, user_id uuid not null unique,
 role text not null check(role in ('owner','admin','trainer')), unique(gym_id,id)
);
create table trainers (
 id uuid primary key, gym_id uuid not null references gyms, membership_id uuid,
 active boolean not null default true, visible boolean not null default true, unique(gym_id,id),
 unique(membership_id), foreign key(gym_id,membership_id) references gym_memberships(gym_id,id)
);
create table trainer_profiles (
 trainer_id uuid primary key, gym_id uuid not null, name text not null, designation text not null default 'Personal trainer',
 speciality text not null default '', zone text, certifications text, photo text,
 foreign key(gym_id,trainer_id) references trainers(gym_id,id)
);
create table trainer_shifts (
 id uuid primary key, gym_id uuid not null, trainer_id uuid not null, weekday integer not null check(weekday between 0 and 6),
 starts text not null, ends text not null, foreign key(gym_id,trainer_id) references trainers(gym_id,id)
);
create table trainer_attendance (
 id uuid primary key, gym_id uuid not null, trainer_id uuid not null, check_in timestamptz not null default current_timestamp,
 check_out timestamptz, check(check_out is null or check_out >= check_in), foreign key(gym_id,trainer_id) references trainers(gym_id,id)
);
create unique index open_attendance on trainer_attendance(trainer_id) where check_out is null;
create table trainer_status (
 trainer_id uuid primary key, gym_id uuid not null,
 status text not null check(status in ('AVAILABLE','IN_SESSION','ON_BREAK','BUSY','AWAY','ABSENT','OFF_DUTY','ON_LEAVE','UNKNOWN')),
 message text, expected timestamptz, updated timestamptz not null default current_timestamp,
 foreign key(gym_id,trainer_id) references trainers(gym_id,id)
);
create table trainer_status_history (
 id uuid primary key, gym_id uuid not null, trainer_id uuid not null, status text not null, updated timestamptz not null default current_timestamp,
 foreign key(gym_id,trainer_id) references trainers(gym_id,id)
);
create table trainer_breaks (
 id uuid primary key, gym_id uuid not null, trainer_id uuid not null, starts timestamptz not null, expected timestamptz, ends timestamptz,
 foreign key(gym_id,trainer_id) references trainers(gym_id,id)
);
create table trainer_leave (
 id uuid primary key, gym_id uuid not null, trainer_id uuid not null, starts date not null, ends date not null,
 approved boolean not null default false, check(ends >= starts), foreign key(gym_id,trainer_id) references trainers(gym_id,id)
);
create table clients (
 id uuid primary key, gym_id uuid not null references gyms, trainer_id uuid not null, name text not null,
 unique(gym_id,id), foreign key(gym_id,trainer_id) references trainers(gym_id,id)
);
create table client_display_preferences (
 client_id uuid primary key, gym_id uuid not null, consent boolean not null default false, alias text,
 foreign key(gym_id,client_id) references clients(gym_id,id)
);
create table personal_training_sessions (
 id uuid primary key, gym_id uuid not null, trainer_id uuid not null, client_id uuid not null,
 start_at timestamptz not null, end_at timestamptz not null, actual timestamptz, finished timestamptz, estimate timestamptz,
 duration integer not null check(duration > 0), paused_at timestamptz,
 state text not null check(state in ('SCHEDULED','IN_PROGRESS','PAUSED','COMPLETED','CANCELLED','NO_SHOW')),
 created timestamptz not null default current_timestamp, updated timestamptz not null default current_timestamp,
 check(end_at > start_at), check((state = 'COMPLETED') = (finished is not null)),
 check((state in ('IN_PROGRESS','PAUSED','COMPLETED')) = (actual is not null)),
 check((state='PAUSED') = (paused_at is not null)), check(finished is null or finished >= actual),
 foreign key(gym_id,trainer_id) references trainers(gym_id,id), foreign key(gym_id,client_id) references clients(gym_id,id)
);
create unique index one_active_session on personal_training_sessions(trainer_id) where state in ('IN_PROGRESS','PAUSED');
create index session_schedule on personal_training_sessions(gym_id,trainer_id,start_at);
create table tv_devices (
 id uuid primary key, gym_id uuid not null references gyms, name text not null, pairing_hash text unique,
 expires timestamptz, token_hash text unique, preferences text not null default '{}', unique(gym_id,id)
);
create table overlay_settings (
 device_id uuid primary key, gym_id uuid not null, config text not null default '{}',
 foreign key(gym_id,device_id) references tv_devices(gym_id,id)
);
create table administrative_audit_logs (
 id uuid primary key, gym_id uuid not null references gyms, actor uuid not null, action text not null,
 target text, created timestamptz not null default current_timestamp
);
create index status_history_by_trainer on trainer_status_history(gym_id,trainer_id,updated);
create index attendance_by_gym on trainer_attendance(gym_id,trainer_id,check_in);
create index shifts_by_day on trainer_shifts(gym_id,weekday,trainer_id);

