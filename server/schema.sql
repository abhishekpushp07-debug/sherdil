-- Sher Choti: server database (Supabase Postgres). The game is fully playable without it.
-- It holds four things only: who you are, your cloud save, record-board scores, daily-reward claims.
-- Rules followed: bigint identity keys, timestamptz, lowercase names, every foreign key indexed,
-- row-level security on every table with (select auth.uid()), writes that need checking go through functions.

create schema if not exists private;

-- ---------- tables ----------
create table public.players (
  id uuid primary key,                       -- = auth.uid() of the anonymous sign-in
  name text not null default 'Fauji' check (char_length(name) between 3 and 16),
  birth_year smallint check (birth_year between 1900 and 2100),
  lang smallint not null default 0 check (lang between 0 and 2),
  created_at timestamptz not null default now(),
  last_seen timestamptz not null default now()
);

create table public.saves (
  player_id uuid primary key references public.players (id) on delete cascade,
  version integer not null default 1 check (version > 0),
  data jsonb not null,
  updated_at timestamptz not null default now()
);

create table public.mission_bounds (          -- what a real run can possibly score; filled from the game data
  mission smallint primary key check (mission between 1 and 21),
  min_seconds numeric not null, max_kills integer not null, fixed_clock boolean not null
);

create table public.scores (
  id bigint generated always as identity primary key,
  player_id uuid not null references public.players (id) on delete cascade,
  board text not null check (board in ('time', 'kills', 'endless', 'endless_week', 'stars')),
  mission smallint not null default 0 check (mission between 0 and 21),
  week date not null default '1970-01-05',    -- Monday of the week for weekly boards, a fixed date for all-time boards
  value numeric not null check (value >= 0),
  created_at timestamptz not null default now(),
  unique (player_id, board, mission, week)
);
create index scores_board_idx on public.scores (board, mission, week, value);

create table public.daily_claims (
  id bigint generated always as identity primary key,
  player_id uuid not null references public.players (id) on delete cascade,
  day date not null,
  streak_day smallint not null check (streak_day between 1 and 7),
  coins integer not null check (coins > 0),
  unique (player_id, day)
);

create table public.config (key text primary key, value jsonb not null);

create table public.events (
  id bigint generated always as identity primary key,
  player_id uuid not null references public.players (id) on delete cascade,
  name text not null check (char_length(name) <= 40),
  props jsonb not null default '{}'::jsonb,
  at timestamptz not null default now()
);
create index events_player_idx on public.events (player_id);

-- ---------- row-level security ----------
alter table public.players enable row level security;
alter table public.saves enable row level security;
alter table public.scores enable row level security;
alter table public.daily_claims enable row level security;
alter table public.config enable row level security;
alter table public.events enable row level security;
alter table public.mission_bounds enable row level security;

create policy players_own_select on public.players for select to authenticated using (id = (select auth.uid()));
create policy players_own_insert on public.players for insert to authenticated with check (id = (select auth.uid()));
create policy players_own_update on public.players for update to authenticated using (id = (select auth.uid())) with check (id = (select auth.uid()));
create policy saves_own_select on public.saves for select to authenticated using (player_id = (select auth.uid()));
create policy scores_read_all on public.scores for select to authenticated, anon using (true);        -- boards are public
create policy claims_own_select on public.daily_claims for select to authenticated using (player_id = (select auth.uid()));
create policy config_read_all on public.config for select to authenticated, anon using (true);
create policy bounds_read_all on public.mission_bounds for select to authenticated, anon using (true);
create policy events_own_insert on public.events for insert to authenticated with check (player_id = (select auth.uid()));
-- No insert/update policies on saves, scores, daily_claims: those rows are written only by the functions below.

-- ---------- functions (the only way to write a save, a score or a claim) ----------
create or replace function public.save_put(p_version integer, p_data jsonb) returns integer
language plpgsql security definer set search_path = '' as $$
declare me uuid := (select auth.uid()); cur integer;
begin
  if me is null then raise exception 'not signed in'; end if;
  if pg_column_size(p_data) > 60000 then raise exception 'save too large'; end if;
  select version into cur from public.saves where player_id = me for update;
  if cur is null then
    insert into public.saves (player_id, version, data) values (me, 1, p_data);
    return 1;
  end if;
  if p_version <> cur then return -cur; end if;         -- someone else wrote first: the caller must merge and retry
  update public.saves set version = cur + 1, data = p_data, updated_at = now() where player_id = me;
  return cur + 1;
end $$;

create or replace function public.submit_score(p_board text, p_mission smallint, p_value numeric) returns boolean
language plpgsql security definer set search_path = '' as $$
declare me uuid := (select auth.uid()); b public.mission_bounds; wk date := '1970-01-05'; better boolean;
begin
  if me is null then raise exception 'not signed in'; end if;
  if p_value is null or p_value = 'NaN'::numeric then return false; end if;   -- NaN sorts above every number: never accept it
  if p_board in ('time', 'kills', 'endless', 'endless_week') then
    select * into b from public.mission_bounds where mission = p_mission;
    if not found then return false; end if;
    if p_board = 'time' and (b.fixed_clock or p_value < b.min_seconds) then return false; end if;
    if p_board = 'kills' and (not b.fixed_clock or p_value > b.max_kills) then return false; end if;
    if p_board like 'endless%' and (p_mission <> 21 or p_value > 7200) then return false; end if;
  elsif p_board = 'stars' then
    if p_mission <> 0 or p_value > 60 then return false; end if;
  else return false;
  end if;
  if p_board = 'endless_week' then wk := (date_trunc('week', now() at time zone 'Asia/Kolkata'))::date; end if;
  better := p_board <> 'time';                           -- for 'time' lower is better; for the rest higher is better
  insert into public.scores (player_id, board, mission, week, value) values (me, p_board, p_mission, wk, p_value)
  on conflict (player_id, board, mission, week) do update set value = excluded.value, created_at = now()
    where (better and excluded.value > public.scores.value) or (not better and excluded.value < public.scores.value);
  return true;
end $$;

create or replace function public.claim_daily() returns integer
language plpgsql security definer set search_path = '' as $$
declare me uuid := (select auth.uid()); today date := (now() at time zone 'Asia/Kolkata')::date; last public.daily_claims; nxt smallint; amount integer;
begin
  if me is null then raise exception 'not signed in'; end if;
  select * into last from public.daily_claims where player_id = me order by day desc limit 1;
  if found and last.day = today then return 0; end if;   -- already claimed today
  nxt := case when not found or last.streak_day = 7 then 1 else last.streak_day + 1 end;   -- a missed day never resets the row
  amount := (array[100, 150, 200, 250, 300, 400, 700])[nxt];
  insert into public.daily_claims (player_id, day, streak_day, coins) values (me, today, nxt, amount);
  return amount;
end $$;

-- Board rows join players, whose rows are private, so names are read through this function.
create or replace function public.board(p_board text, p_mission smallint, p_week date default '1970-01-05', p_limit integer default 50)
returns table (place bigint, name text, value numeric) language sql stable security definer set search_path = '' as $$
  select rank() over (order by case when p_board = 'time' then s.value else -s.value end), p.name, s.value
  from public.scores s join public.players p on p.id = s.player_id
  where s.board = p_board and s.mission = p_mission and s.week = p_week
  order by 1 limit least(p_limit, 100);
$$;

revoke all on function public.save_put(integer, jsonb), public.submit_score(text, smallint, numeric), public.claim_daily() from public, anon;
grant execute on function public.save_put(integer, jsonb), public.submit_score(text, smallint, numeric), public.claim_daily() to authenticated;
grant execute on function public.board(text, smallint, date, integer) to authenticated, anon;
grant select, insert, update on public.players to authenticated;
grant select on public.saves, public.daily_claims to authenticated;
grant select on public.scores, public.config, public.mission_bounds to authenticated, anon;
grant insert on public.events to authenticated;
