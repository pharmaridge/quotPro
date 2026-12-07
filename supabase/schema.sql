-- ============================================================================
-- Quote Ridge Supabase Schema (USER ACCOUNTS & SUBSCRIPTIONS ONLY)
-- ============================================================================
-- PRIVACY & ARCHITECTURE:
-- Client projects, quotations, measurements, material lists, artisan services,
-- and PDFs are NEVER stored in Supabase. All work data stays strictly on the
-- artisan's / site engineer's local device in Room.
-- Supabase manages ONLY:
--   1. The single App Owner (ADMIN) account who provisions users & limits
--   2. Artisan & Site Engineer accounts, their personal PDF business branding,
--      and their subscription expiry dates & quote limits.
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
    allowed_verticals text not null default 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR',
    is_active boolean not null default true,
    session_token text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Safe idempotent upgrades if upgrading an existing Quote Ridge / NaijaQuote schema
alter table public.artisan_accounts add column if not exists max_quotes integer not null default -1;
alter table public.artisan_accounts add column if not exists quotes_used integer not null default 0;
alter table public.artisan_accounts add column if not exists allowed_verticals text not null default 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR';
alter table public.artisan_accounts drop constraint if exists artisan_accounts_role_check;
alter table public.artisan_accounts add constraint artisan_accounts_role_check check (role in ('ADMIN', 'ARTISAN', 'SITE_ENGINEER'));

-- Production query indexes for fast admin listing & role/status lookups
create index if not exists idx_artisan_accounts_role_active on public.artisan_accounts (role, is_active);
create index if not exists idx_artisan_accounts_created_at on public.artisan_accounts (created_at desc);

-- Lock down direct table access from anon/authenticated REST calls.
-- All access goes exclusively through SECURITY DEFINER RPC functions below.
alter table public.artisan_accounts enable row level security;

grant usage on schema public to anon, authenticated;
revoke all on public.artisan_accounts from anon, authenticated;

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
              'admin_list_users',
              'admin_create_user',
              'admin_update_subscription',
              'admin_reset_user_password',
              'increment_my_quote_usage'
          )
    loop
        execute 'drop function if exists ' || fn.sig || ' cascade';
    end loop;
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
    allowed_verticals text,
    is_active boolean,
    session_token text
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
begin
    if exists(select 1 from public.artisan_accounts a where a.role = 'ADMIN') then
        raise exception 'An administrator account already exists.';
    end if;

    v_clean_email := lower(trim(coalesce(p_email, '')));
    v_clean_name := trim(coalesce(p_full_name, ''));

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
        subscription_start, subscription_end, max_quotes, quotes_used, allowed_verticals, is_active, session_token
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
        'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR',
        true,
        v_token
    )
    returning a.id into v_id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.allowed_verticals, a.is_active, a.session_token
    from public.artisan_accounts a
    where a.id = v_id;
end;
$$;

-- 3. User Login (verifies bcrypt hash on server & returns profile + session token)
create or replace function public.login_user(
    p_email text,
    p_password text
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
    allowed_verticals text,
    is_active boolean,
    session_token text
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_user public.artisan_accounts%rowtype;
    v_token text;
begin
    select a.* into v_user
    from public.artisan_accounts a
    where lower(a.email) = lower(trim(coalesce(p_email, '')))
    limit 1;

    if not found then
        raise exception 'Invalid email or password.';
    end if;

    if v_user.password_hash <> crypt(coalesce(p_password, ''), v_user.password_hash) then
        raise exception 'Invalid email or password.';
    end if;

    if not v_user.is_active then
        raise exception 'Account is currently suspended.';
    end if;

    v_token := encode(gen_random_bytes(32), 'hex');
    update public.artisan_accounts as a
    set session_token = v_token, updated_at = now()
    where a.id = v_user.id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.allowed_verticals, a.is_active, v_token
    from public.artisan_accounts a
    where a.id = v_user.id;
end;
$$;

-- 4. Refresh active user's subscription & profile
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
    allowed_verticals text,
    is_active boolean,
    session_token text
)
language sql
security definer
set search_path = public, extensions
as $$
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.allowed_verticals, a.is_active, a.session_token
    from public.artisan_accounts a
    where a.id = p_user_id
      and a.session_token = p_session_token;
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
    allowed_verticals text,
    is_active boolean,
    session_token text
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_user_id
          and a.session_token = p_session_token
          and a.is_active = true
    ) then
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
           a.max_quotes, a.quotes_used, a.allowed_verticals, a.is_active, a.session_token
    from public.artisan_accounts a
    where a.id = p_user_id;
end;
$$;

-- 6. Admin: List all users (never exposes password_hash or session_token)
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
    allowed_verticals text,
    is_active boolean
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
          and a.session_token = p_session_token
          and a.role = 'ADMIN'
          and a.is_active = true
    ) then
        raise exception 'Unauthorized: App Owner (Admin) access required.';
    end if;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.allowed_verticals, a.is_active
    from public.artisan_accounts a
    order by a.created_at desc;
end;
$$;

-- 7. Admin: Create new Artisan or Site Engineer user with stacked business verticals, PDF branding & subscription limits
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
    p_allowed_verticals text default 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR'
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
    allowed_verticals text,
    is_active boolean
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
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.session_token = p_session_token
          and a.role = 'ADMIN'
          and a.is_active = true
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

    -- Admin is strictly the single App Owner; created accounts are ARTISAN or SITE_ENGINEER
    v_clean_role := case
        when upper(trim(coalesce(p_role, ''))) in ('SITE_ENGINEER', 'ENGINEER') then 'SITE_ENGINEER'
        else 'ARTISAN'
    end;

    v_clean_verticals := coalesce(nullif(trim(p_allowed_verticals), ''), 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR');

    insert into public.artisan_accounts as a (
        email, password_hash, full_name, business_name,
        business_phone, business_address, role,
        subscription_start, subscription_end, max_quotes, quotes_used, allowed_verticals, is_active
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
        v_clean_verticals,
        true
    )
    returning a.id into v_new_id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.allowed_verticals, a.is_active
    from public.artisan_accounts a
    where a.id = v_new_id;
end;
$$;

-- 8. Admin: Update / re-subscribe Artisan or Site Engineer limits, dates, verticals & optional counter reset
create or replace function public.admin_update_subscription(
    p_admin_id uuid,
    p_session_token text,
    p_target_user_id uuid,
    p_subscription_end_iso timestamptz,
    p_max_quotes integer,
    p_is_active boolean,
    p_allowed_verticals text default 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR',
    p_reset_quotes_used boolean default false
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
    allowed_verticals text,
    is_active boolean
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_clean_verticals text;
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.session_token = p_session_token
          and a.role = 'ADMIN'
          and a.is_active = true
    ) then
        raise exception 'Unauthorized: App Owner (Admin) access required.';
    end if;

    v_clean_verticals := coalesce(nullif(trim(p_allowed_verticals), ''), 'ALUMINUM,WELDING,BLOCKWORK,ROOFING_WOOD,ELECTRICAL,PLUMBING,SOLAR');

    update public.artisan_accounts as a
    set subscription_start = case when coalesce(p_reset_quotes_used, false) then now() else a.subscription_start end,
        subscription_end = p_subscription_end_iso,
        max_quotes = coalesce(p_max_quotes, -1),
        quotes_used = case when coalesce(p_reset_quotes_used, false) then 0 else a.quotes_used end,
        is_active = p_is_active,
        allowed_verticals = v_clean_verticals,
        updated_at = now()
    where a.id = p_target_user_id
      and a.role <> 'ADMIN';

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.allowed_verticals, a.is_active
    from public.artisan_accounts a
    where a.id = p_target_user_id;
end;
$$;

-- 9. Admin: Reset / update an Artisan or Site Engineer password (never exposes hash; revokes stale session)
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
          and a.session_token = p_session_token
          and a.role = 'ADMIN'
          and a.is_active = true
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

    return true;
end;
$$;

-- 10. Subscriber: Record new quotation usage and enforce days/quota ceiling server-side
create or replace function public.increment_my_quote_usage(
    p_user_id uuid,
    p_session_token text,
    p_delta integer default 1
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
    allowed_verticals text,
    is_active boolean,
    session_token text
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_user public.artisan_accounts%rowtype;
    v_safe_delta integer;
begin
    select a.* into v_user
    from public.artisan_accounts a
    where a.id = p_user_id
      and a.session_token = p_session_token
    for update;

    if not found then
        raise exception 'Unauthorized session.';
    end if;

    if not v_user.is_active then
        raise exception 'Account is currently suspended.';
    end if;

    v_safe_delta := greatest(0, coalesce(p_delta, 1));

    if v_user.role <> 'ADMIN' and v_safe_delta > 0 then
        if v_user.subscription_end <= now() then
            raise exception 'Subscription days expired. Contact Quote Ridge Admin to re-subscribe.';
        end if;
        if v_user.max_quotes > 0 and v_user.quotes_used >= v_user.max_quotes then
            raise exception 'Quotation quota reached. Contact Quote Ridge Admin to re-subscribe.';
        end if;

        update public.artisan_accounts as a
        set quotes_used = case
                when a.max_quotes > 0 then least(a.max_quotes, a.quotes_used + v_safe_delta)
                else a.quotes_used + v_safe_delta
            end,
            updated_at = now()
        where a.id = p_user_id;
    end if;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.allowed_verticals, a.is_active, a.session_token
    from public.artisan_accounts a
    where a.id = p_user_id;
end;
$$;

grant execute on function public.has_any_admin() to anon, authenticated;
grant execute on function public.bootstrap_first_admin(text, text, text, text, text, text) to anon, authenticated;
grant execute on function public.login_user(text, text) to anon, authenticated;
grant execute on function public.refresh_my_profile(uuid, text) to anon, authenticated;
grant execute on function public.update_my_branding(uuid, text, text, text, text, text) to anon, authenticated;
grant execute on function public.admin_list_users(uuid, text) to anon, authenticated;
grant execute on function public.admin_create_user(uuid, text, text, text, text, text, text, text, text, timestamptz, integer, text) to anon, authenticated;
grant execute on function public.admin_update_subscription(uuid, text, uuid, timestamptz, integer, boolean, text, boolean) to anon, authenticated;
grant execute on function public.admin_reset_user_password(uuid, text, uuid, text) to anon, authenticated;
grant execute on function public.increment_my_quote_usage(uuid, text, integer) to anon, authenticated;

-- Ensure PostgREST immediately refreshes its API schema cache
notify pgrst, 'reload schema';
