-- ============================================================================
-- NaijaQuote Supabase Schema (USER ACCOUNTS & SUBSCRIPTIONS ONLY)
-- ============================================================================
-- PRIVACY & ARCHITECTURE:
-- Client quotations, measurements, material lists, and PDFs are NEVER stored
-- in Supabase. All work data stays strictly on the artisan's local device.
-- Supabase manages ONLY user profiles, business branding, roles, and
-- subscription expiration dates.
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
    role text not null default 'ARTISAN' check (role in ('ADMIN', 'ARTISAN')),
    subscription_start timestamptz not null default now(),
    subscription_end timestamptz not null default (now() + interval '30 days'),
    is_active boolean not null default true,
    session_token text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Lock down direct table access from anon/authenticated REST calls.
-- All access goes exclusively through SECURITY DEFINER RPC functions below.
alter table public.artisan_accounts enable row level security;

revoke all on public.artisan_accounts from anon, authenticated;

-- 1. Check whether any admin exists (for first-run admin claim)
create or replace function public.has_any_admin()
returns boolean
language sql
security definer
set search_path = public
as $$
    select exists(select 1 from public.artisan_accounts where role = 'ADMIN');
$$;

-- 2. Bootstrap the very first Admin account (locks itself once an admin exists)
create or replace function public.bootstrap_first_admin(
    p_email text,
    p_password text,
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
    is_active boolean,
    session_token text
)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_token text;
    v_id uuid;
begin
    if exists(select 1 from public.artisan_accounts where role = 'ADMIN') then
        raise exception 'An administrator account already exists.';
    end if;
    if length(coalesce(p_password, '')) < 6 then
        raise exception 'Password must be at least 6 characters.';
    end if;

    v_token := encode(gen_random_bytes(32), 'hex');

    insert into public.artisan_accounts (
        email, password_hash, full_name, business_name,
        business_phone, business_address, role,
        subscription_start, subscription_end, is_active, session_token
    )
    values (
        lower(trim(p_email)),
        crypt(p_password, gen_salt('bf', 10)),
        trim(p_full_name),
        trim(p_business_name),
        coalesce(trim(p_business_phone), ''),
        coalesce(trim(p_business_address), ''),
        'ADMIN',
        now(),
        now() + interval '10 years',
        true,
        v_token
    )
    returning artisan_accounts.id into v_id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.is_active, a.session_token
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
    is_active boolean,
    session_token text
)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_token text;
begin
    select * into v_user
    from public.artisan_accounts a
    where lower(a.email) = lower(trim(p_email))
    limit 1;

    if not found then
        raise exception 'Invalid email or password.';
    end if;

    if v_user.password_hash <> crypt(p_password, v_user.password_hash) then
        raise exception 'Invalid email or password.';
    end if;

    if not v_user.is_active then
        raise exception 'Account is currently suspended.';
    end if;

    v_token := encode(gen_random_bytes(32), 'hex');
    update public.artisan_accounts
    set session_token = v_token, updated_at = now()
    where artisan_accounts.id = v_user.id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.is_active, v_token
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
    is_active boolean,
    session_token text
)
language sql
security definer
set search_path = public
as $$
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.is_active, a.session_token
    from public.artisan_accounts a
    where a.id = p_user_id
      and a.session_token = p_session_token;
$$;

-- 5. Admin: List all users (never exposes password_hash or session_token)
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
    is_active boolean
)
language plpgsql
security definer
set search_path = public
as $$
begin
    if not exists(
        select 1 from public.artisan_accounts
        where artisan_accounts.id = p_admin_id
          and artisan_accounts.session_token = p_session_token
          and artisan_accounts.role = 'ADMIN'
          and artisan_accounts.is_active = true
    ) then
        raise exception 'Unauthorized: Admin access required.';
    end if;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.is_active
    from public.artisan_accounts a
    order by a.created_at desc;
end;
$$;

-- 6. Admin: Create new artisan/engineer user with branding & subscription expiry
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
    p_subscription_end_iso timestamptz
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
    is_active boolean
)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_new_id uuid;
begin
    if not exists(
        select 1 from public.artisan_accounts
        where artisan_accounts.id = p_admin_id
          and artisan_accounts.session_token = p_session_token
          and artisan_accounts.role = 'ADMIN'
          and artisan_accounts.is_active = true
    ) then
        raise exception 'Unauthorized: Admin access required.';
    end if;

    if length(coalesce(p_password, '')) < 6 then
        raise exception 'Password must be at least 6 characters.';
    end if;

    insert into public.artisan_accounts (
        email, password_hash, full_name, business_name,
        business_phone, business_address, role,
        subscription_start, subscription_end, is_active
    )
    values (
        lower(trim(p_email)),
        crypt(p_password, gen_salt('bf', 10)),
        trim(p_full_name),
        trim(p_business_name),
        coalesce(trim(p_business_phone), ''),
        coalesce(trim(p_business_address), ''),
        case when upper(p_role) = 'ADMIN' then 'ADMIN' else 'ARTISAN' end,
        now(),
        p_subscription_end_iso,
        true
    )
    returning artisan_accounts.id into v_new_id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.is_active
    from public.artisan_accounts a
    where a.id = v_new_id;
end;
$$;

-- 7. Admin: Update user subscription date & active status
create or replace function public.admin_update_subscription(
    p_admin_id uuid,
    p_session_token text,
    p_target_user_id uuid,
    p_subscription_end_iso timestamptz,
    p_is_active boolean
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
    is_active boolean
)
language plpgsql
security definer
set search_path = public
as $$
begin
    if not exists(
        select 1 from public.artisan_accounts
        where artisan_accounts.id = p_admin_id
          and artisan_accounts.session_token = p_session_token
          and artisan_accounts.role = 'ADMIN'
          and artisan_accounts.is_active = true
    ) then
        raise exception 'Unauthorized: Admin access required.';
    end if;

    update public.artisan_accounts
    set subscription_end = p_subscription_end_iso,
        is_active = p_is_active,
        updated_at = now()
    where artisan_accounts.id = p_target_user_id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.is_active
    from public.artisan_accounts a
    where a.id = p_target_user_id;
end;
$$;

grant execute on function public.has_any_admin() to anon, authenticated;
grant execute on function public.bootstrap_first_admin(text, text, text, text, text, text) to anon, authenticated;
grant execute on function public.login_user(text, text) to anon, authenticated;
grant execute on function public.refresh_my_profile(uuid, text) to anon, authenticated;
grant execute on function public.admin_list_users(uuid, text) to anon, authenticated;
grant execute on function public.admin_create_user(uuid, text, text, text, text, text, text, text, text, timestamptz) to anon, authenticated;
grant execute on function public.admin_update_subscription(uuid, text, uuid, timestamptz, boolean) to anon, authenticated;
