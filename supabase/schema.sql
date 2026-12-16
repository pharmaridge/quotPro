-- AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
-- ============================================================================
-- Quote Ridge Supabase Schema (USER ACCOUNTS, DEVICES & QUOTA ENFORCEMENT)
-- ============================================================================
-- PRIVACY & ARCHITECTURE:
-- Client projects, quotations, measurements, material lists, artisan services,
-- and PDFs are NEVER stored in Supabase. All work data stays strictly on the
-- artisan's / site engineer's local device in Room.
-- Supabase manages ONLY:
--   1. The single App Owner (ADMIN) account who provisions users & limits
--   2. Artisan & Site Engineer accounts, personal PDF business branding,
--      subscription dates, quote usage ledger, and active device sessions.
-- ============================================================================

create extension if not exists pgcrypto;

create table if not exists public.artisan_accounts (
    id uuid primary key default gen_random_uuid(),
    email text not null unique,
    password_hash text not null,
    full_name text not null,
    business_name text not null,
    business_phone text default '',
    business_address text default '',
    role text not null default 'ARTISAN' check (role in ('ADMIN', 'ARTISAN', 'SITE_ENGINEER')),
    subscription_start timestamptz not null default now(),
    subscription_end timestamptz not null default (now() + interval '30 days'),
    max_quotes integer not null default -1, -- -1 = unlimited quotes within subscription period
    quotes_used integer not null default 0,
    max_devices integer not null default 1, -- 1 = single active device, -1 = unlimited devices
    allowed_verticals text not null default 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH',
    is_active boolean not null default true,
    session_token text,
    custom_plan_price_ngn double precision default null,
    admin_notes text not null default '',
    quote_limit_period text not null default 'ENTIRE_PLAN',
    quote_limit_custom_days integer not null default 30,
    quote_window_start timestamptz not null default now(),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Safe idempotent upgrades if upgrading an existing Quote Ridge / NaijaQuote schema
alter table public.artisan_accounts add column if not exists max_quotes integer not null default -1;
alter table public.artisan_accounts add column if not exists quotes_used integer not null default 0;
alter table public.artisan_accounts add column if not exists max_devices integer not null default 1;
alter table public.artisan_accounts add column if not exists allowed_verticals text not null default 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH';
alter table public.artisan_accounts add column if not exists custom_plan_price_ngn double precision default null;
alter table public.artisan_accounts add column if not exists admin_notes text not null default '';
alter table public.artisan_accounts add column if not exists quote_limit_period text not null default 'ENTIRE_PLAN';
alter table public.artisan_accounts add column if not exists quote_limit_custom_days integer not null default 30;
alter table public.artisan_accounts add column if not exists quote_window_start timestamptz not null default now();
alter table public.artisan_accounts drop constraint if exists artisan_accounts_role_check;
alter table public.artisan_accounts add constraint artisan_accounts_role_check check (role in ('ADMIN', 'ARTISAN', 'SITE_ENGINEER'));

-- Backfill existing App Owners and default-vertical subscribers with all 25 ecosystem trades while preserving custom restricted stacks
update public.artisan_accounts
set allowed_verticals = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH',
    updated_at = now()
where allowed_verticals is null
   or trim(allowed_verticals) = ''
   or role = 'ADMIN'
   or allowed_verticals = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR'
   or allowed_verticals = 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
   or allowed_verticals = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR,TILING,POP'
   or allowed_verticals = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,PAINTING,ELECTRICAL,PLUMBING,SOLAR,TILING,POP,INTERLOCK,HVAC_AC,SECURITY_CCTV'
   or allowed_verticals = 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL';

-- Track individual device sessions so multi-device logins cannot silently cheat limits
create table if not exists public.subscriber_devices (
    user_id uuid not null references public.artisan_accounts(id) on delete cascade,
    device_id text not null,
    device_name text not null default '',
    session_token text not null,
    is_revoked boolean not null default false,
    last_active_at timestamptz not null default now(),
    created_at timestamptz not null default now(),
    primary key (user_id, device_id)
);

-- Idempotent quotation usage ledger across all devices (prevents double-count or skipped usage)
create table if not exists public.quote_usage_ledger (
    quote_uid text primary key,
    user_id uuid not null references public.artisan_accounts(id) on delete cascade,
    device_id text not null default '',
    cycle_start timestamptz not null,
    created_at timestamptz not null default now()
);

-- Singleton App Owner payment details, instructions, and subscription rate card
create table if not exists public.platform_subscription_settings (
    id integer primary key default 1 check (id = 1),
    owner_contact_phone text not null default '',
    owner_whatsapp_number text not null default '',
    owner_bank_name text not null default '',
    owner_account_number text not null default '',
    owner_account_name text not null default '',
    owner_payment_instructions text not null default '',
    rate_per_day_ngn double precision not null default 0,
    rate_per_vertical_ngn double precision not null default 0,
    rate_per_quote_ngn double precision not null default 0,
    quotes_per_rate_unit integer not null default 1 check (quotes_per_rate_unit >= 1),
    rate_time_unit text not null default 'PER_DAY',
    rate_time_custom_days integer not null default 1,
    rate_time_amount_ngn double precision not null default 0,
    rate_quote_period text not null default 'ENTIRE_PLAN',
    rate_quote_custom_days integer not null default 30,
    updated_at timestamptz not null default now()
);

alter table public.platform_subscription_settings add column if not exists owner_contact_phone text not null default '';
alter table public.platform_subscription_settings add column if not exists owner_whatsapp_number text not null default '';
alter table public.platform_subscription_settings add column if not exists owner_bank_name text not null default '';
alter table public.platform_subscription_settings add column if not exists owner_account_number text not null default '';
alter table public.platform_subscription_settings add column if not exists owner_account_name text not null default '';
alter table public.platform_subscription_settings add column if not exists owner_payment_instructions text not null default '';
alter table public.platform_subscription_settings add column if not exists rate_per_day_ngn double precision not null default 0;
alter table public.platform_subscription_settings add column if not exists rate_per_vertical_ngn double precision not null default 0;
alter table public.platform_subscription_settings add column if not exists rate_per_quote_ngn double precision not null default 0;
alter table public.platform_subscription_settings add column if not exists quotes_per_rate_unit integer not null default 1;
alter table public.platform_subscription_settings add column if not exists rate_time_unit text not null default 'PER_DAY';
alter table public.platform_subscription_settings add column if not exists rate_time_custom_days integer not null default 1;
alter table public.platform_subscription_settings add column if not exists rate_time_amount_ngn double precision not null default 0;
alter table public.platform_subscription_settings add column if not exists rate_quote_period text not null default 'ENTIRE_PLAN';
alter table public.platform_subscription_settings add column if not exists rate_quote_custom_days integer not null default 30;

insert into public.platform_subscription_settings (id)
values (1)
on conflict (id) do nothing;

-- Production query indexes for fast admin listing, device checks, & quota lookups
create index if not exists idx_artisan_accounts_role_active on public.artisan_accounts (role, is_active);
create index if not exists idx_artisan_accounts_created_at on public.artisan_accounts (created_at desc);
create index if not exists idx_subscriber_devices_token on public.subscriber_devices (user_id, session_token) where is_revoked = false;
create index if not exists idx_quote_usage_ledger_user on public.quote_usage_ledger (user_id, created_at desc);

-- Lock down direct table access from anon/authenticated REST calls.
-- All access goes exclusively through SECURITY DEFINER RPC functions below.
alter table public.artisan_accounts enable row level security;
alter table public.subscriber_devices enable row level security;
alter table public.quote_usage_ledger enable row level security;
alter table public.platform_subscription_settings enable row level security;

grant usage on schema public to anon, authenticated;
revoke all on public.artisan_accounts from anon, authenticated;
revoke all on public.subscriber_devices from anon, authenticated;
revoke all on public.quote_usage_ledger from anon, authenticated;
revoke all on public.platform_subscription_settings from anon, authenticated;

-- Drop any existing overloads (v1/v2/v3) so PostgREST resolves unambiguous RPC signatures
do $$
declare
    fn record;
begin
    for fn in
        select p.oid::regprocedure as sig
        from pg_proc p
        join pg_namespace n on n.oid = p.pronamespace
        where n.nspname = 'public'
          and p.proname in (
              'has_any_admin',
              'bootstrap_first_admin',
              'login_user',
              'refresh_my_profile',
              'update_my_branding',
              'change_my_password',
              'admin_list_users',
              'admin_create_user',
              'admin_update_subscription',
              'admin_reset_user_password',
              'admin_revoke_user_devices',
              'increment_my_quote_usage',
              'get_subscription_payment_settings',
              'admin_update_subscription_settings',
              'qr_compute_window_start'
          )
    loop
        execute 'drop function if exists ' || fn.sig || ' cascade';
    end loop;
end;
$$;

-- Helper: Compute active recurring quota window start timestamp
create or replace function public.qr_compute_window_start(
    p_sub_start timestamptz,
    p_period text,
    p_custom_days integer,
    p_now timestamptz default now()
)
returns timestamptz
language plpgsql
immutable
as $$
declare
    v_days integer;
    v_win_sec double precision;
    v_anchor timestamptz;
    v_idx bigint;
begin
    v_days := case upper(trim(coalesce(p_period, 'ENTIRE_PLAN')))
        when 'PER_WEEK' then 7
        when 'PER_MONTH' then 30
        when 'PER_YEAR' then 365
        when 'CUSTOM_DAYS' then greatest(1, least(3650, coalesce(p_custom_days, 30)))
        else 0
    end;
    if v_days <= 0 then
        return coalesce(p_sub_start, p_now);
    end if;
    v_anchor := least(coalesce(p_sub_start, p_now), p_now);
    v_win_sec := v_days::double precision * 86400.0;
    v_idx := floor(greatest(0.0, extract(epoch from (p_now - v_anchor))) / v_win_sec)::bigint;
    return v_anchor + (v_idx * v_win_sec) * interval '1 second';
end;
$$;

-- 1. Check whether the App Owner (ADMIN) account already exists
create or replace function public.has_any_admin()
returns boolean
language sql
security definer
set search_path = public, extensions
as $$
    select exists(select 1 from public.artisan_accounts a where a.role = 'ADMIN');
$$;

-- 2. Bootstrap the App Owner (ADMIN) account (locks itself once an admin exists)
create or replace function public.bootstrap_first_admin(
    p_email text,
    p_password text,
    p_full_name text,
    p_business_name text default 'Quote Ridge Owner',
    p_business_phone text default '',
    p_business_address text default '',
    p_device_id text default 'owner-primary',
    p_device_name text default 'Owner Device'
)
returns table (
    id uuid,
    email text,
    full_name text,
    business_name text,
    business_phone text,
    business_address text,
    role text,
    subscription_start timestamptz,
    subscription_end timestamptz,
    max_quotes integer,
    quotes_used integer,
    max_devices integer,
    active_devices_count integer,
    allowed_verticals text,
    is_active boolean,
    session_token text,
    server_now timestamptz,
    custom_plan_price_ngn double precision,
    admin_notes text,
    quote_limit_period text,
    quote_limit_custom_days integer,
    quote_window_start timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_token text;
    v_id uuid;
    v_clean_email text;
    v_clean_name text;
    v_clean_device_id text;
begin
    if exists(select 1 from public.artisan_accounts a where a.role = 'ADMIN') then
        raise exception 'An administrator account already exists.';
    end if;

    v_clean_email := lower(trim(coalesce(p_email, '')));
    v_clean_name := trim(coalesce(p_full_name, ''));
    v_clean_device_id := coalesce(nullif(trim(p_device_id), ''), 'owner-primary');

    if v_clean_email = '' or position('@' in v_clean_email) = 0 then
        raise exception 'A valid administrator email address is required.';
    end if;
    if v_clean_name = '' then
        raise exception 'Administrator full name is required.';
    end if;
    if length(coalesce(p_password, '')) < 6 then
        raise exception 'Password must be at least 6 characters.';
    end if;
    if exists(select 1 from public.artisan_accounts a where lower(a.email) = v_clean_email) then
        raise exception 'An account with this email already exists.';
    end if;

    v_token := encode(gen_random_bytes(32), 'hex');

    insert into public.artisan_accounts as a (
        email, password_hash, full_name, business_name,
        business_phone, business_address, role,
        subscription_start, subscription_end, max_quotes, quotes_used, max_devices,
        allowed_verticals, is_active, session_token, quote_limit_period, quote_limit_custom_days, quote_window_start
    )
    values (
        v_clean_email,
        crypt(p_password, gen_salt('bf', 10)),
        v_clean_name,
        coalesce(nullif(trim(p_business_name), ''), 'Quote Ridge Owner'),
        coalesce(trim(p_business_phone), ''),
        coalesce(trim(p_business_address), ''),
        'ADMIN',
        now(),
        now() + interval '10 years',
        -1,
        0,
        -1,
        'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH',
        true,
        v_token,
        'ENTIRE_PLAN',
        30,
        now()
    )
    returning a.id into v_id;

    insert into public.subscriber_devices (user_id, device_id, device_name, session_token, is_revoked, last_active_at)
    values (v_id, v_clean_device_id, coalesce(nullif(trim(p_device_name), ''), 'Owner Device'), v_token, false, now())
    on conflict (user_id, device_id) do update
    set session_token = excluded.session_token,
        device_name = excluded.device_name,
        is_revoked = false,
        last_active_at = now();

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.max_devices,
           (select count(*)::integer from public.subscriber_devices sd where sd.user_id = a.id and sd.is_revoked = false),
           a.allowed_verticals, a.is_active, v_token, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start
    from public.artisan_accounts a
    where a.id = v_id;
end;
$$;

-- 3. User Login (verifies bcrypt hash on server, binds device, enforces max_devices & returns server_now)
create or replace function public.login_user(
    p_email text,
    p_password text,
    p_device_id text default 'default-device',
    p_device_name text default ''
)
returns table (
    id uuid,
    email text,
    full_name text,
    business_name text,
    business_phone text,
    business_address text,
    role text,
    subscription_start timestamptz,
    subscription_end timestamptz,
    max_quotes integer,
    quotes_used integer,
    max_devices integer,
    active_devices_count integer,
    allowed_verticals text,
    is_active boolean,
    session_token text,
    server_now timestamptz,
    custom_plan_price_ngn double precision,
    admin_notes text,
    quote_limit_period text,
    quote_limit_custom_days integer,
    quote_window_start timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_user public.artisan_accounts%rowtype;
    v_token text;
    v_clean_device_id text;
    v_cur_win_start timestamptz;
begin
    select a.* into v_user
    from public.artisan_accounts a
    where lower(a.email) = lower(trim(coalesce(p_email, '')))
    for update;

    if not found then
        raise exception 'Invalid email or password.';
    end if;

    if v_user.password_hash <> crypt(coalesce(p_password, ''), v_user.password_hash) then
        raise exception 'Invalid email or password.';
    end if;

    if not v_user.is_active then
        raise exception 'Account is currently suspended.';
    end if;

    v_clean_device_id := coalesce(nullif(trim(p_device_id), ''), 'default-device');
    v_token := encode(gen_random_bytes(32), 'hex');

    insert into public.subscriber_devices (user_id, device_id, device_name, session_token, is_revoked, last_active_at)
    values (v_user.id, v_clean_device_id, coalesce(trim(p_device_name), ''), v_token, false, now())
    on conflict (user_id, device_id) do update
    set session_token = excluded.session_token,
        device_name = case when excluded.device_name <> '' then excluded.device_name else subscriber_devices.device_name end,
        is_revoked = false,
        last_active_at = now();

    if v_user.role <> 'ADMIN' and v_user.max_devices > 0 then
        update public.subscriber_devices as d
        set is_revoked = true
        where d.user_id = v_user.id
          and d.is_revoked = false
          and d.device_id in (
              select ranked.device_id
              from (
                  select sd.device_id,
                         row_number() over (
                             order by case when sd.device_id = v_clean_device_id then 0 else 1 end,
                                      sd.last_active_at desc
                         ) as rn
                  from public.subscriber_devices sd
                  where sd.user_id = v_user.id
                    and sd.is_revoked = false
              ) ranked
              where ranked.rn > v_user.max_devices
          );
    end if;

    v_cur_win_start := public.qr_compute_window_start(v_user.subscription_start, v_user.quote_limit_period, v_user.quote_limit_custom_days, now());

    update public.artisan_accounts as a
    set session_token = v_token,
        quotes_used = case when a.quote_limit_period <> 'ENTIRE_PLAN' and a.quote_window_start < v_cur_win_start then 0 else a.quotes_used end,
        quote_window_start = case when a.quote_limit_period <> 'ENTIRE_PLAN' and a.quote_window_start < v_cur_win_start then v_cur_win_start else a.quote_window_start end,
        updated_at = now()
    where a.id = v_user.id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.max_devices,
           (select count(*)::integer from public.subscriber_devices sd where sd.user_id = a.id and sd.is_revoked = false),
           a.allowed_verticals, a.is_active, v_token, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start
    from public.artisan_accounts a
    where a.id = v_user.id;
end;
$$;

-- 4. Refresh active user's subscription, active device count, & server timestamp
create or replace function public.refresh_my_profile(
    p_user_id uuid,
    p_session_token text
)
returns table (
    id uuid,
    email text,
    full_name text,
    business_name text,
    business_phone text,
    business_address text,
    role text,
    subscription_start timestamptz,
    subscription_end timestamptz,
    max_quotes integer,
    quotes_used integer,
    max_devices integer,
    active_devices_count integer,
    allowed_verticals text,
    is_active boolean,
    session_token text,
    server_now timestamptz,
    custom_plan_price_ngn double precision,
    admin_notes text,
    quote_limit_period text,
    quote_limit_custom_days integer,
    quote_window_start timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_device_valid boolean := false;
    v_has_devices boolean := false;
begin
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;

    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id
              and sd.session_token = p_session_token
              and sd.is_revoked = false
        ) into v_device_valid;

        if not v_device_valid then
            return;
        end if;

        update public.subscriber_devices as sd
        set last_active_at = now()
        where sd.user_id = p_user_id
          and sd.session_token = p_session_token
          and sd.is_revoked = false;
    else
        if not exists(
            select 1 from public.artisan_accounts a
            where a.id = p_user_id and a.session_token = p_session_token
        ) then
            return;
        end if;
    end if;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes,
           case
               when a.quote_limit_period <> 'ENTIRE_PLAN'
                and a.quote_window_start < public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now())
               then 0
               else a.quotes_used
           end as quotes_used,
           a.max_devices,
           greatest(1, (select count(*)::integer from public.subscriber_devices sd where sd.user_id = a.id and sd.is_revoked = false)),
           a.allowed_verticals, a.is_active, p_session_token, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days,
           public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now()) as quote_window_start
    from public.artisan_accounts a
    where a.id = p_user_id;
end;
$$;

-- 5. Artisan / Site Engineer: Update personal PDF business branding
create or replace function public.update_my_branding(
    p_user_id uuid,
    p_session_token text,
    p_full_name text,
    p_business_name text,
    p_business_phone text default '',
    p_business_address text default ''
)
returns table (
    id uuid,
    email text,
    full_name text,
    business_name text,
    business_phone text,
    business_address text,
    role text,
    subscription_start timestamptz,
    subscription_end timestamptz,
    max_quotes integer,
    quotes_used integer,
    max_devices integer,
    active_devices_count integer,
    allowed_verticals text,
    is_active boolean,
    session_token text,
    server_now timestamptz,
    custom_plan_price_ngn double precision,
    admin_notes text,
    quote_limit_period text,
    quote_limit_custom_days integer,
    quote_window_start timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_has_devices boolean := false;
    v_authorized boolean := false;
begin
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;

    if v_has_devices then
        select exists(
            select 1
            from public.artisan_accounts a
            join public.subscriber_devices sd on sd.user_id = a.id
            where a.id = p_user_id
              and a.is_active = true
              and sd.session_token = p_session_token
              and sd.is_revoked = false
        ) into v_authorized;
    else
        select exists(
            select 1 from public.artisan_accounts a
            where a.id = p_user_id
              and a.session_token = p_session_token
              and a.is_active = true
        ) into v_authorized;
    end if;

    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    update public.artisan_accounts as a
    set full_name = coalesce(nullif(trim(p_full_name), ''), a.full_name),
        business_name = coalesce(nullif(trim(p_business_name), ''), a.business_name),
        business_phone = coalesce(trim(p_business_phone), ''),
        business_address = coalesce(trim(p_business_address), ''),
        updated_at = now()
    where a.id = p_user_id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes,
           case
               when a.quote_limit_period <> 'ENTIRE_PLAN'
                and a.quote_window_start < public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now())
               then 0
               else a.quotes_used
           end as quotes_used,
           a.max_devices,
           greatest(1, (select count(*)::integer from public.subscriber_devices sd where sd.user_id = a.id and sd.is_revoked = false)),
           a.allowed_verticals, a.is_active, p_session_token, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days,
           public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now()) as quote_window_start
    from public.artisan_accounts a
    where a.id = p_user_id;
end;
$$;

-- 6. Authenticated User: Change own password & revoke all other logged-in devices
create or replace function public.change_my_password(
    p_user_id uuid,
    p_session_token text,
    p_current_password text,
    p_new_password text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_valid_device boolean := false;
begin
    select a.* into v_user
    from public.artisan_accounts a
    where a.id = p_user_id
      and a.is_active = true
    for update;

    if not found then
        raise exception 'Unauthorized session.';
    end if;

    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;

    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id
              and sd.session_token = p_session_token
              and sd.is_revoked = false
        ) into v_valid_device;
        if not v_valid_device then
            raise exception 'Unauthorized session.';
        end if;
    elsif v_user.session_token <> p_session_token then
        raise exception 'Unauthorized session.';
    end if;

    if v_user.password_hash <> crypt(coalesce(p_current_password, ''), v_user.password_hash) then
        raise exception 'Current password is incorrect.';
    end if;

    if length(coalesce(p_new_password, '')) < 6 then
        raise exception 'New password must be at least 6 characters.';
    end if;

    update public.artisan_accounts as a
    set password_hash = crypt(p_new_password, gen_salt('bf', 10)),
        updated_at = now()
    where a.id = p_user_id;

    -- Revoke any OTHER devices using this account for security
    update public.subscriber_devices as sd
    set is_revoked = true
    where sd.user_id = p_user_id
      and sd.session_token <> p_session_token;

    return true;
end;
$$;

-- 7. Admin: List all users (never exposes password_hash or session_token)
create or replace function public.admin_list_users(
    p_admin_id uuid,
    p_session_token text
)
returns table (
    id uuid,
    email text,
    full_name text,
    business_name text,
    business_phone text,
    business_address text,
    role text,
    subscription_start timestamptz,
    subscription_end timestamptz,
    max_quotes integer,
    quotes_used integer,
    max_devices integer,
    active_devices_count integer,
    allowed_verticals text,
    is_active boolean,
    server_now timestamptz,
    custom_plan_price_ngn double precision,
    admin_notes text,
    quote_limit_period text,
    quote_limit_custom_days integer,
    quote_window_start timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.role = 'ADMIN'
          and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id
                    and sd.session_token = p_session_token
                    and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: App Owner (Admin) access required.';
    end if;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes,
           case
               when a.quote_limit_period <> 'ENTIRE_PLAN'
                and a.quote_window_start < public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now())
               then 0
               else a.quotes_used
           end as quotes_used,
           a.max_devices,
           (select count(*)::integer from public.subscriber_devices sd where sd.user_id = a.id and sd.is_revoked = false),
           a.allowed_verticals, a.is_active, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days,
           public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now()) as quote_window_start
    from public.artisan_accounts a
    order by a.created_at desc;
end;
$$;

-- 8. Admin: Create new Artisan or Site Engineer user with stacked business verticals, PDF branding, quote & device limits
create or replace function public.admin_create_user(
    p_admin_id uuid,
    p_session_token text,
    p_email text,
    p_password text,
    p_full_name text,
    p_business_name text,
    p_business_phone text,
    p_business_address text,
    p_role text,
    p_subscription_end_iso timestamptz,
    p_max_quotes integer default -1,
    p_allowed_verticals text default 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH',
    p_max_devices integer default 1,
    p_custom_plan_price_ngn double precision default null,
    p_admin_notes text default '',
    p_quote_limit_period text default 'ENTIRE_PLAN',
    p_quote_limit_custom_days integer default 30
)
returns table (
    id uuid,
    email text,
    full_name text,
    business_name text,
    business_phone text,
    business_address text,
    role text,
    subscription_start timestamptz,
    subscription_end timestamptz,
    max_quotes integer,
    quotes_used integer,
    max_devices integer,
    active_devices_count integer,
    allowed_verticals text,
    is_active boolean,
    server_now timestamptz,
    custom_plan_price_ngn double precision,
    admin_notes text,
    quote_limit_period text,
    quote_limit_custom_days integer,
    quote_window_start timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_new_id uuid;
    v_clean_role text;
    v_clean_verticals text;
    v_clean_email text;
    v_clean_name text;
    v_clean_biz text;
    v_safe_max_devices integer;
    v_clean_period text;
    v_safe_custom_days integer;
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.role = 'ADMIN'
          and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id
                    and sd.session_token = p_session_token
                    and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: App Owner (Admin) access required.';
    end if;

    v_clean_email := lower(trim(coalesce(p_email, '')));
    v_clean_name := trim(coalesce(p_full_name, ''));
    v_clean_biz := trim(coalesce(p_business_name, ''));

    if v_clean_email = '' or position('@' in v_clean_email) = 0 then
        raise exception 'A valid login email address is required.';
    end if;
    if v_clean_name = '' or v_clean_biz = '' then
        raise exception 'Full name and personal business name are required.';
    end if;
    if length(coalesce(p_password, '')) < 6 then
        raise exception 'Password must be at least 6 characters.';
    end if;
    if exists(select 1 from public.artisan_accounts a where lower(a.email) = v_clean_email) then
        raise exception 'An account with this email already exists.';
    end if;

    v_clean_role := case
        when upper(trim(coalesce(p_role, ''))) in ('SITE_ENGINEER', 'ENGINEER') then 'SITE_ENGINEER'
        else 'ARTISAN'
    end;

    v_clean_verticals := coalesce(nullif(trim(p_allowed_verticals), ''), 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH');
    v_safe_max_devices := case when coalesce(p_max_devices, 1) < 0 then -1 else greatest(1, coalesce(p_max_devices, 1)) end;
    v_clean_period := case upper(trim(coalesce(p_quote_limit_period, 'ENTIRE_PLAN')))
        when 'PER_WEEK' then 'PER_WEEK'
        when 'PER_MONTH' then 'PER_MONTH'
        when 'PER_YEAR' then 'PER_YEAR'
        when 'CUSTOM_DAYS' then 'CUSTOM_DAYS'
        else 'ENTIRE_PLAN'
    end;
    v_safe_custom_days := greatest(1, least(3650, coalesce(p_quote_limit_custom_days, 30)));

    insert into public.artisan_accounts as a (
        email, password_hash, full_name, business_name,
        business_phone, business_address, role,
        subscription_start, subscription_end, max_quotes, quotes_used, max_devices, allowed_verticals, is_active,
        custom_plan_price_ngn, admin_notes, quote_limit_period, quote_limit_custom_days, quote_window_start
    )
    values (
        v_clean_email,
        crypt(p_password, gen_salt('bf', 10)),
        v_clean_name,
        v_clean_biz,
        coalesce(trim(p_business_phone), ''),
        coalesce(trim(p_business_address), ''),
        v_clean_role,
        now(),
        p_subscription_end_iso,
        coalesce(p_max_quotes, -1),
        0,
        v_safe_max_devices,
        v_clean_verticals,
        true,
        case when p_custom_plan_price_ngn is not null and p_custom_plan_price_ngn >= 0 then p_custom_plan_price_ngn else null end,
        coalesce(trim(p_admin_notes), ''),
        v_clean_period,
        v_safe_custom_days,
        now()
    )
    returning a.id into v_new_id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.max_devices, 0::integer, a.allowed_verticals, a.is_active, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start
    from public.artisan_accounts a
    where a.id = v_new_id;
end;
$$;

-- 9. Admin: Update / re-subscribe Artisan or Site Engineer limits, dates, devices, verticals & cycle reset
create or replace function public.admin_update_subscription(
    p_admin_id uuid,
    p_session_token text,
    p_target_user_id uuid,
    p_subscription_end_iso timestamptz,
    p_max_quotes integer,
    p_is_active boolean,
    p_allowed_verticals text default 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH',
    p_reset_quotes_used boolean default false,
    p_max_devices integer default null,
    p_role text default null,
    p_full_name text default null,
    p_business_name text default null,
    p_business_phone text default null,
    p_business_address text default null,
    p_quotes_used_override integer default null,
    p_custom_plan_price_ngn double precision default null,
    p_clear_custom_plan_price boolean default false,
    p_admin_notes text default null,
    p_quote_limit_period text default null,
    p_quote_limit_custom_days integer default null
)
returns table (
    id uuid,
    email text,
    full_name text,
    business_name text,
    business_phone text,
    business_address text,
    role text,
    subscription_start timestamptz,
    subscription_end timestamptz,
    max_quotes integer,
    quotes_used integer,
    max_devices integer,
    active_devices_count integer,
    allowed_verticals text,
    is_active boolean,
    server_now timestamptz,
    custom_plan_price_ngn double precision,
    admin_notes text,
    quote_limit_period text,
    quote_limit_custom_days integer,
    quote_window_start timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_clean_verticals text;
    v_safe_max_devices integer;
    v_safe_role text;
    v_safe_quotes_used integer;
    v_safe_period text;
    v_safe_custom_days integer;
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.role = 'ADMIN'
          and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id
                    and sd.session_token = p_session_token
                    and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: App Owner (Admin) access required.';
    end if;

    v_clean_verticals := coalesce(nullif(trim(p_allowed_verticals), ''), 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH');
    v_safe_max_devices := case
        when p_max_devices is null then null
        when p_max_devices < 0 then -1
        else greatest(1, p_max_devices)
    end;
    v_safe_role := case
        when p_role is null or trim(p_role) = '' then null
        when upper(trim(p_role)) = 'SITE_ENGINEER' then 'SITE_ENGINEER'
        when upper(trim(p_role)) = 'ARTISAN' then 'ARTISAN'
        else null
    end;
    v_safe_quotes_used := case
        when p_quotes_used_override is null then null
        else greatest(0, p_quotes_used_override)
    end;
    v_safe_period := case
        when p_quote_limit_period is null or trim(p_quote_limit_period) = '' then null
        when upper(trim(p_quote_limit_period)) = 'PER_WEEK' then 'PER_WEEK'
        when upper(trim(p_quote_limit_period)) = 'PER_MONTH' then 'PER_MONTH'
        when upper(trim(p_quote_limit_period)) = 'PER_YEAR' then 'PER_YEAR'
        when upper(trim(p_quote_limit_period)) = 'CUSTOM_DAYS' then 'CUSTOM_DAYS'
        when upper(trim(p_quote_limit_period)) = 'ENTIRE_PLAN' then 'ENTIRE_PLAN'
        else null
    end;
    v_safe_custom_days := case
        when p_quote_limit_custom_days is null then null
        else greatest(1, least(3650, p_quote_limit_custom_days))
    end;

    update public.artisan_accounts as a
    set subscription_start = case when coalesce(p_reset_quotes_used, false) then now() else a.subscription_start end,
        subscription_end = p_subscription_end_iso,
        max_quotes = coalesce(p_max_quotes, -1),
        quotes_used = case
            when coalesce(p_reset_quotes_used, false) then 0
            when v_safe_quotes_used is not null then v_safe_quotes_used
            else a.quotes_used
        end,
        quote_limit_period = coalesce(v_safe_period, a.quote_limit_period),
        quote_limit_custom_days = coalesce(v_safe_custom_days, a.quote_limit_custom_days),
        quote_window_start = case
            when coalesce(p_reset_quotes_used, false) then now()
            else public.qr_compute_window_start(a.subscription_start, coalesce(v_safe_period, a.quote_limit_period), coalesce(v_safe_custom_days, a.quote_limit_custom_days), now())
        end,
        max_devices = coalesce(v_safe_max_devices, a.max_devices),
        role = coalesce(v_safe_role, a.role),
        full_name = coalesce(nullif(trim(p_full_name), ''), a.full_name),
        business_name = coalesce(nullif(trim(p_business_name), ''), a.business_name),
        business_phone = coalesce(p_business_phone, a.business_phone),
        business_address = coalesce(p_business_address, a.business_address),
        is_active = p_is_active,
        allowed_verticals = v_clean_verticals,
        custom_plan_price_ngn = case
            when coalesce(p_clear_custom_plan_price, false) then null
            when p_custom_plan_price_ngn is not null and p_custom_plan_price_ngn >= 0 then p_custom_plan_price_ngn
            else a.custom_plan_price_ngn
        end,
        admin_notes = coalesce(p_admin_notes, a.admin_notes),
        updated_at = now()
    where a.id = p_target_user_id
      and a.role <> 'ADMIN';

    if not p_is_active then
        update public.subscriber_devices as sd
        set is_revoked = true
        where sd.user_id = p_target_user_id;
    elsif v_safe_max_devices is not null and v_safe_max_devices > 0 then
        update public.subscriber_devices as sd
        set is_revoked = true
        where sd.user_id = p_target_user_id
          and sd.is_revoked = false
          and sd.device_id in (
              select ranked.device_id
              from (
                  select s.device_id,
                         row_number() over (order by s.last_active_at desc) as rn
                  from public.subscriber_devices s
                  where s.user_id = p_target_user_id
                    and s.is_revoked = false
              ) ranked
              where ranked.rn > v_safe_max_devices
          );
    end if;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes,
           case
               when a.quote_limit_period <> 'ENTIRE_PLAN'
                and a.quote_window_start < public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now())
               then 0
               else a.quotes_used
           end as quotes_used,
           a.max_devices,
           (select count(*)::integer from public.subscriber_devices sd where sd.user_id = a.id and sd.is_revoked = false),
           a.allowed_verticals, a.is_active, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start
    from public.artisan_accounts a
    where a.id = p_target_user_id;
end;
$$;

-- 10. Admin: Reset / update subscriber password (revokes all active sessions across devices)
create or replace function public.admin_reset_user_password(
    p_admin_id uuid,
    p_session_token text,
    p_target_user_id uuid,
    p_new_password text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_updated_id uuid;
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.role = 'ADMIN'
          and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id
                    and sd.session_token = p_session_token
                    and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: App Owner (Admin) access required.';
    end if;

    if length(coalesce(p_new_password, '')) < 6 then
        raise exception 'New password must be at least 6 characters.';
    end if;

    update public.artisan_accounts as a
    set password_hash = crypt(p_new_password, gen_salt('bf', 10)),
        session_token = null,
        updated_at = now()
    where a.id = p_target_user_id
      and a.role <> 'ADMIN'
    returning a.id into v_updated_id;

    if v_updated_id is null then
        raise exception 'Subscriber account not found or cannot change App Owner password here.';
    end if;

    update public.subscriber_devices as sd
    set is_revoked = true
    where sd.user_id = p_target_user_id;

    return true;
end;
$$;

-- 11. Admin: Revoke all active device sessions for a subscriber (forces fresh sign-in)
create or replace function public.admin_revoke_user_devices(
    p_admin_id uuid,
    p_session_token text,
    p_target_user_id uuid
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.role = 'ADMIN'
          and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id
                    and sd.session_token = p_session_token
                    and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: App Owner (Admin) access required.';
    end if;

    update public.subscriber_devices as sd
    set is_revoked = true
    where sd.user_id = p_target_user_id;

    update public.artisan_accounts as a
    set session_token = null,
        updated_at = now()
    where a.id = p_target_user_id
      and a.role <> 'ADMIN';

    return true;
end;
$$;

-- 12. Subscriber: Idempotent, row-locked server-side quotation usage consumption across devices
create or replace function public.increment_my_quote_usage(
    p_user_id uuid,
    p_session_token text,
    p_delta integer default 1,
    p_quote_uid text default null,
    p_device_id text default 'default-device'
)
returns table (
    id uuid,
    email text,
    full_name text,
    business_name text,
    business_phone text,
    business_address text,
    role text,
    subscription_start timestamptz,
    subscription_end timestamptz,
    max_quotes integer,
    quotes_used integer,
    max_devices integer,
    active_devices_count integer,
    allowed_verticals text,
    is_active boolean,
    session_token text,
    server_now timestamptz,
    custom_plan_price_ngn double precision,
    admin_notes text,
    quote_limit_period text,
    quote_limit_custom_days integer,
    quote_window_start timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_valid_device boolean := false;
    v_safe_delta integer;
    v_clean_uid text;
    v_inserted_uid text;
    v_clean_device_id text;
    v_cur_win_start timestamptz;
begin
    select a.* into v_user
    from public.artisan_accounts a
    where a.id = p_user_id
    for update;

    if not found then
        raise exception 'Unauthorized session.';
    end if;

    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;

    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id
              and sd.session_token = p_session_token
              and sd.is_revoked = false
        ) into v_valid_device;
        if not v_valid_device then
            raise exception 'Session expired or signed out from another device.';
        end if;
    elsif v_user.session_token <> p_session_token then
        raise exception 'Unauthorized session.';
    end if;

    if not v_user.is_active then
        raise exception 'Account is currently suspended.';
    end if;

    update public.subscriber_devices as sd
    set last_active_at = now()
    where sd.user_id = p_user_id
      and sd.session_token = p_session_token
      and sd.is_revoked = false;

    v_cur_win_start := public.qr_compute_window_start(v_user.subscription_start, v_user.quote_limit_period, v_user.quote_limit_custom_days, now());
    if v_user.quote_limit_period <> 'ENTIRE_PLAN' and v_user.quote_window_start < v_cur_win_start then
        update public.artisan_accounts as a
        set quotes_used = 0,
            quote_window_start = v_cur_win_start,
            updated_at = now()
        where a.id = p_user_id;
        v_user.quotes_used := 0;
        v_user.quote_window_start := v_cur_win_start;
    end if;

    v_safe_delta := greatest(0, coalesce(p_delta, 1));
    v_clean_uid := nullif(trim(coalesce(p_quote_uid, '')), '');
    v_clean_device_id := coalesce(nullif(trim(p_device_id), ''), 'default-device');

    if v_user.role <> 'ADMIN' and v_safe_delta > 0 then
        if v_user.subscription_end <= now() then
            raise exception 'Subscription days expired. Contact Quote Ridge Admin to re-subscribe.';
        end if;

        if v_clean_uid is not null then
            -- If already logged idempotently in ledger, do not double-charge
            if exists(select 1 from public.quote_usage_ledger l where l.quote_uid = v_clean_uid) then
                return query
                select a.id, a.email, a.full_name, a.business_name, a.business_phone,
                       a.business_address, a.role, a.subscription_start, a.subscription_end,
                       a.max_quotes, a.quotes_used, a.max_devices,
                       greatest(1, (select count(*)::integer from public.subscriber_devices sd where sd.user_id = a.id and sd.is_revoked = false)),
                       a.allowed_verticals, a.is_active, p_session_token, now(),
                       a.custom_plan_price_ngn, a.admin_notes,
                       a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start
                from public.artisan_accounts a
                where a.id = p_user_id;
                return;
            end if;
        end if;

        if v_user.max_quotes = 0 or (v_user.max_quotes > 0 and v_user.quotes_used >= v_user.max_quotes) then
            raise exception 'Quotation quota reached for the active limit period. Contact Quote Ridge Admin to re-subscribe.';
        end if;

        if v_clean_uid is not null then
            insert into public.quote_usage_ledger (quote_uid, user_id, device_id, cycle_start)
            values (v_clean_uid, p_user_id, v_clean_device_id, v_user.quote_window_start)
            on conflict (quote_uid) do nothing
            returning quote_uid into v_inserted_uid;

            if v_inserted_uid is not null then
                update public.artisan_accounts as a
                set quotes_used = case
                        when a.max_quotes > 0 then least(a.max_quotes, a.quotes_used + 1)
                        else a.quotes_used + 1
                    end,
                    updated_at = now()
                where a.id = p_user_id;
            end if;
        else
            update public.artisan_accounts as a
            set quotes_used = case
                    when a.max_quotes > 0 then least(a.max_quotes, a.quotes_used + v_safe_delta)
                    else a.quotes_used + v_safe_delta
                end,
                updated_at = now()
            where a.id = p_user_id;
        end if;
    end if;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.max_devices,
           greatest(1, (select count(*)::integer from public.subscriber_devices sd where sd.user_id = a.id and sd.is_revoked = false)),
           a.allowed_verticals, a.is_active, p_session_token, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start
    from public.artisan_accounts a
    where a.id = p_user_id;
end;
$$;

-- 13. Public/Subscriber Read: Fetch Owner contact, WhatsApp, bank payment details, instructions, & rate schedule
create or replace function public.get_subscription_payment_settings()
returns table (
    owner_contact_phone text,
    owner_whatsapp_number text,
    owner_bank_name text,
    owner_account_number text,
    owner_account_name text,
    owner_payment_instructions text,
    rate_per_day_ngn double precision,
    rate_per_vertical_ngn double precision,
    rate_per_quote_ngn double precision,
    quotes_per_rate_unit integer,
    rate_time_unit text,
    rate_time_custom_days integer,
    rate_time_amount_ngn double precision,
    rate_quote_period text,
    rate_quote_custom_days integer,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
begin
    insert into public.platform_subscription_settings (id)
    values (1)
    on conflict (id) do nothing;

    return query
    select s.owner_contact_phone,
           s.owner_whatsapp_number,
           s.owner_bank_name,
           s.owner_account_number,
           s.owner_account_name,
           s.owner_payment_instructions,
           s.rate_per_day_ngn,
           s.rate_per_vertical_ngn,
           s.rate_per_quote_ngn,
           s.quotes_per_rate_unit,
           s.rate_time_unit,
           s.rate_time_custom_days,
           s.rate_time_amount_ngn,
           s.rate_quote_period,
           s.rate_quote_custom_days,
           s.updated_at
    from public.platform_subscription_settings s
    where s.id = 1;
end;
$$;

-- 14. Admin Only: Update Owner contact, WhatsApp, bank details, step instructions, & subscription rate schedule
create or replace function public.admin_update_subscription_settings(
    p_admin_id uuid,
    p_session_token text,
    p_owner_contact_phone text default '',
    p_owner_whatsapp_number text default '',
    p_owner_bank_name text default '',
    p_owner_account_number text default '',
    p_owner_account_name text default '',
    p_owner_payment_instructions text default '',
    p_rate_per_day_ngn double precision default 0,
    p_rate_per_vertical_ngn double precision default 0,
    p_rate_per_quote_ngn double precision default 0,
    p_quotes_per_rate_unit integer default 1,
    p_rate_time_unit text default 'PER_DAY',
    p_rate_time_custom_days integer default 1,
    p_rate_time_amount_ngn double precision default 0,
    p_rate_quote_period text default 'ENTIRE_PLAN',
    p_rate_quote_custom_days integer default 30
)
returns table (
    owner_contact_phone text,
    owner_whatsapp_number text,
    owner_bank_name text,
    owner_account_number text,
    owner_account_name text,
    owner_payment_instructions text,
    rate_per_day_ngn double precision,
    rate_per_vertical_ngn double precision,
    rate_per_quote_ngn double precision,
    quotes_per_rate_unit integer,
    rate_time_unit text,
    rate_time_custom_days integer,
    rate_time_amount_ngn double precision,
    rate_quote_period text,
    rate_quote_custom_days integer,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_clean_time_unit text;
    v_clean_quote_period text;
    v_safe_time_custom_days integer;
    v_safe_quote_custom_days integer;
    v_unit_days integer;
    v_safe_time_amount double precision;
    v_normalized_per_day double precision;
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.role = 'ADMIN'
          and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id
                    and sd.session_token = p_session_token
                    and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: App Owner (Admin) access required.';
    end if;

    v_clean_time_unit := case upper(trim(coalesce(p_rate_time_unit, 'PER_DAY')))
        when 'PER_WEEK' then 'PER_WEEK'
        when 'PER_MONTH' then 'PER_MONTH'
        when 'PER_YEAR' then 'PER_YEAR'
        when 'CUSTOM_DAYS' then 'CUSTOM_DAYS'
        else 'PER_DAY'
    end;
    v_safe_time_custom_days := greatest(1, least(3650, coalesce(p_rate_time_custom_days, 1)));
    v_unit_days := case v_clean_time_unit
        when 'PER_WEEK' then 7
        when 'PER_MONTH' then 30
        when 'PER_YEAR' then 365
        when 'CUSTOM_DAYS' then v_safe_time_custom_days
        else 1
    end;
    v_clean_quote_period := case upper(trim(coalesce(p_rate_quote_period, 'ENTIRE_PLAN')))
        when 'PER_WEEK' then 'PER_WEEK'
        when 'PER_MONTH' then 'PER_MONTH'
        when 'PER_YEAR' then 'PER_YEAR'
        when 'CUSTOM_DAYS' then 'CUSTOM_DAYS'
        else 'ENTIRE_PLAN'
    end;
    v_safe_quote_custom_days := greatest(1, least(3650, coalesce(p_rate_quote_custom_days, 30)));
    v_safe_time_amount := greatest(0, coalesce(p_rate_time_amount_ngn, 0));
    if v_safe_time_amount > 0 then
        v_normalized_per_day := v_safe_time_amount / greatest(1, v_unit_days)::double precision;
    else
        v_normalized_per_day := greatest(0, coalesce(p_rate_per_day_ngn, 0));
        v_safe_time_amount := v_normalized_per_day * v_unit_days::double precision;
    end if;

    insert into public.platform_subscription_settings as s (
        id,
        owner_contact_phone,
        owner_whatsapp_number,
        owner_bank_name,
        owner_account_number,
        owner_account_name,
        owner_payment_instructions,
        rate_per_day_ngn,
        rate_per_vertical_ngn,
        rate_per_quote_ngn,
        quotes_per_rate_unit,
        rate_time_unit,
        rate_time_custom_days,
        rate_time_amount_ngn,
        rate_quote_period,
        rate_quote_custom_days,
        updated_at
    )
    values (
        1,
        coalesce(trim(p_owner_contact_phone), ''),
        coalesce(trim(p_owner_whatsapp_number), ''),
        coalesce(trim(p_owner_bank_name), ''),
        coalesce(trim(p_owner_account_number), ''),
        coalesce(trim(p_owner_account_name), ''),
        coalesce(trim(p_owner_payment_instructions), ''),
        v_normalized_per_day,
        greatest(0, coalesce(p_rate_per_vertical_ngn, 0)),
        greatest(0, coalesce(p_rate_per_quote_ngn, 0)),
        greatest(1, coalesce(p_quotes_per_rate_unit, 1)),
        v_clean_time_unit,
        v_safe_time_custom_days,
        v_safe_time_amount,
        v_clean_quote_period,
        v_safe_quote_custom_days,
        now()
    )
    on conflict (id) do update
    set owner_contact_phone = excluded.owner_contact_phone,
        owner_whatsapp_number = excluded.owner_whatsapp_number,
        owner_bank_name = excluded.owner_bank_name,
        owner_account_number = excluded.owner_account_number,
        owner_account_name = excluded.owner_account_name,
        owner_payment_instructions = excluded.owner_payment_instructions,
        rate_per_day_ngn = excluded.rate_per_day_ngn,
        rate_per_vertical_ngn = excluded.rate_per_vertical_ngn,
        rate_per_quote_ngn = excluded.rate_per_quote_ngn,
        quotes_per_rate_unit = excluded.quotes_per_rate_unit,
        rate_time_unit = excluded.rate_time_unit,
        rate_time_custom_days = excluded.rate_time_custom_days,
        rate_time_amount_ngn = excluded.rate_time_amount_ngn,
        rate_quote_period = excluded.rate_quote_period,
        rate_quote_custom_days = excluded.rate_quote_custom_days,
        updated_at = now();

    return query
    select s.owner_contact_phone,
           s.owner_whatsapp_number,
           s.owner_bank_name,
           s.owner_account_number,
           s.owner_account_name,
           s.owner_payment_instructions,
           s.rate_per_day_ngn,
           s.rate_per_vertical_ngn,
           s.rate_per_quote_ngn,
           s.quotes_per_rate_unit,
           s.rate_time_unit,
           s.rate_time_custom_days,
           s.rate_time_amount_ngn,
           s.rate_quote_period,
           s.rate_quote_custom_days,
           s.updated_at
    from public.platform_subscription_settings s
    where s.id = 1;
end;
$$;

grant execute on function public.has_any_admin() to anon, authenticated;
grant execute on function public.bootstrap_first_admin(text, text, text, text, text, text, text, text) to anon, authenticated;
grant execute on function public.login_user(text, text, text, text) to anon, authenticated;
grant execute on function public.refresh_my_profile(uuid, text) to anon, authenticated;
grant execute on function public.update_my_branding(uuid, text, text, text, text, text) to anon, authenticated;
grant execute on function public.change_my_password(uuid, text, text, text) to anon, authenticated;
grant execute on function public.admin_list_users(uuid, text) to anon, authenticated;
grant execute on function public.admin_create_user(uuid, text, text, text, text, text, text, text, text, timestamptz, integer, text, integer, double precision, text, text, integer) to anon, authenticated;
grant execute on function public.admin_update_subscription(uuid, text, uuid, timestamptz, integer, boolean, text, boolean, integer, text, text, text, text, text, integer, double precision, boolean, text, text, integer) to anon, authenticated;
grant execute on function public.admin_reset_user_password(uuid, text, uuid, text) to anon, authenticated;
grant execute on function public.admin_revoke_user_devices(uuid, text, uuid) to anon, authenticated;
grant execute on function public.increment_my_quote_usage(uuid, text, integer, text, text) to anon, authenticated;
grant execute on function public.get_subscription_payment_settings() to anon, authenticated;
grant execute on function public.admin_update_subscription_settings(uuid, text, text, text, text, text, text, text, double precision, double precision, double precision, integer, text, integer, double precision, text, integer) to anon, authenticated;

-- Ensure PostgREST immediately refreshes its API schema cache
notify pgrst, 'reload schema';
