-- AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
-- ============================================================================
-- SiteSabi Supabase Schema (USER ACCOUNTS, DEVICES & QUOTA ENFORCEMENT)
-- Hybrid DB note: Materials (seller_products), ratings (directory_ratings), and
-- price-change events can run on Turso DB (libSQL) via cloudflare-turso-worker/,
-- while Supabase retains Auth, accounts, devices, tools, adverts, deals, and alerts.
-- ============================================================================
-- PRIVACY & ARCHITECTURE:
-- Client projects, quotations, measurements, material lists, artisan services,
-- and PDFs are NEVER stored in Supabase. All work data stays strictly on the
-- artisan's / site engineer's local device in Room.
-- Supabase manages ONLY:
--   1. The single App Owner (ADMIN) account who provisions users & limits
--   2. Artisan, Site Engineer & Seller accounts, business branding, location
--      directory metadata (State, LGA, Market/Plaza), subscription dates,
--      quote usage ledger, active device sessions, and Seller product listings.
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
    role text not null default 'ARTISAN' check (role in ('ADMIN', 'ARTISAN', 'SITE_ENGINEER', 'SELLER')),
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
    attendant_name text not null default '',
    contact_numbers text not null default '',
    contact_email text not null default '',
    shop_number text not null default '',
    state text not null default '',
    lga text not null default '',
    market_or_plaza text not null default '',
    product_categories text not null default '',
    latitude double precision default null,
    longitude double precision default null,
    location_updated_at timestamptz default null,
    plan_tier text not null default 'FREE' check (plan_tier in ('FREE', 'PAID', 'PREMIUM')),
    logo_url text not null default '',
    whatsapp_number text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Safe idempotent upgrades if upgrading an existing SiteSabi / BuildAhia / QuoteRidge schema
alter table public.artisan_accounts add column if not exists max_quotes integer not null default -1;
alter table public.artisan_accounts add column if not exists quotes_used integer not null default 0;
alter table public.artisan_accounts add column if not exists max_devices integer not null default 1;
alter table public.artisan_accounts add column if not exists allowed_verticals text not null default 'ALUMINUM,WELDING,BLOCKWORK,IRON_BENDING,ROOFING_WOOD,EXCAVATION_CONCRETE,PLASTERING,PAINTING,CABINETRY_JOINERY,GLASS_CUBICLES,ELECTRICAL,PLUMBING,BOREHOLE_WATER,SOLAR,TILING,POP,INTERLOCK,LANDSCAPING,HVAC_AC,SECURITY_CCTV,SMART_ACCESS,SCAFFOLD_RENTAL,ARCHITECTURE,SITE_ENGINEERING,SURVEY_GEOTECH';
alter table public.artisan_accounts add column if not exists custom_plan_price_ngn double precision default null;
alter table public.artisan_accounts add column if not exists admin_notes text not null default '';
alter table public.artisan_accounts add column if not exists quote_limit_period text not null default 'ENTIRE_PLAN';
alter table public.artisan_accounts add column if not exists quote_limit_custom_days integer not null default 30;
alter table public.artisan_accounts add column if not exists quote_window_start timestamptz not null default now();
alter table public.artisan_accounts add column if not exists attendant_name text not null default '';
alter table public.artisan_accounts add column if not exists contact_numbers text not null default '';
alter table public.artisan_accounts add column if not exists contact_email text not null default '';
alter table public.artisan_accounts add column if not exists shop_number text not null default '';
alter table public.artisan_accounts add column if not exists state text not null default '';
alter table public.artisan_accounts add column if not exists lga text not null default '';
alter table public.artisan_accounts add column if not exists market_or_plaza text not null default '';
alter table public.artisan_accounts add column if not exists product_categories text not null default '';
alter table public.artisan_accounts add column if not exists latitude double precision default null;
alter table public.artisan_accounts add column if not exists longitude double precision default null;
alter table public.artisan_accounts add column if not exists location_updated_at timestamptz default null;
alter table public.artisan_accounts add column if not exists plan_tier text not null default 'FREE';
alter table public.artisan_accounts add column if not exists logo_url text not null default '';
alter table public.artisan_accounts add column if not exists whatsapp_number text not null default '';
alter table public.artisan_accounts drop constraint if exists artisan_accounts_plan_tier_check;
alter table public.artisan_accounts add constraint artisan_accounts_plan_tier_check check (plan_tier in ('FREE', 'PAID', 'PREMIUM'));
alter table public.artisan_accounts drop constraint if exists artisan_accounts_role_check;
alter table public.artisan_accounts add constraint artisan_accounts_role_check check (role in ('ADMIN', 'ARTISAN', 'SITE_ENGINEER', 'SELLER'));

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

-- Seller Product Catalog table (synced by SELLER accounts & exposed via read-only public directory RPCs)
create table if not exists public.seller_products (
    product_uid text primary key,
    seller_user_id uuid not null references public.artisan_accounts(id) on delete cascade,
    name text not null,
    category text not null default 'General Building Materials',
    brand_or_spec text not null default '',
    sku_code text not null default '',
    description text not null default '',
    unit_label text not null default 'piece',
    price_ngn double precision not null default 0 check (price_ngn >= 0),
    stock_quantity integer not null default 0 check (stock_quantity >= 0),
    is_available boolean not null default true,
    is_negotiable boolean not null default false,
    min_order_quantity integer not null default 1 check (min_order_quantity >= 1),
    image_url text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

alter table public.seller_products add column if not exists image_url text not null default '';

-- Production query indexes for fast admin listing, directory filtering, device checks, & quota lookups
create index if not exists idx_artisan_accounts_role_active on public.artisan_accounts (role, is_active);
create index if not exists idx_artisan_accounts_plan_tier on public.artisan_accounts (plan_tier, is_active);
create index if not exists idx_artisan_accounts_created_at on public.artisan_accounts (created_at desc);
create index if not exists idx_artisan_accounts_directory_loc on public.artisan_accounts (role, state, lga, market_or_plaza);
create index if not exists idx_subscriber_devices_token on public.subscriber_devices (user_id, session_token) where is_revoked = false;
create index if not exists idx_quote_usage_ledger_user on public.quote_usage_ledger (user_id, created_at desc);
create index if not exists idx_seller_products_seller on public.seller_products (seller_user_id, updated_at desc);
create index if not exists idx_seller_products_category on public.seller_products (seller_user_id, category);
create index if not exists idx_seller_products_public_filter on public.seller_products (is_available, category, is_negotiable);

-- Lock down direct table access from anon/authenticated REST calls.
-- All access goes exclusively through SECURITY DEFINER RPC functions below.
alter table public.artisan_accounts enable row level security;
alter table public.subscriber_devices enable row level security;
alter table public.quote_usage_ledger enable row level security;
alter table public.platform_subscription_settings enable row level security;
alter table public.seller_products enable row level security;

grant usage on schema public to anon, authenticated;
revoke all on public.artisan_accounts from anon, authenticated;
revoke all on public.subscriber_devices from anon, authenticated;
revoke all on public.quote_usage_ledger from anon, authenticated;
revoke all on public.platform_subscription_settings from anon, authenticated;
revoke all on public.seller_products from anon, authenticated;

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
              'qr_compute_window_start',
              'list_my_seller_products',
              'upsert_my_seller_product',
              'delete_my_seller_product',
              'public_directory_providers',
              'public_directory_products',
              'public_directory_locations'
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
drop function if exists public.bootstrap_first_admin(text, text, text, text, text, text, text, text, text, text, text, text, text);
drop function if exists public.bootstrap_first_admin(text, text, text, text, text, text, text, text, text, text, text, text, text, double precision, double precision);
create or replace function public.bootstrap_first_admin(
    p_email text,
    p_password text,
    p_full_name text,
    p_business_name text default 'SiteSabi Owner',
    p_business_phone text default '',
    p_business_address text default '',
    p_device_id text default 'owner-primary',
    p_device_name text default 'Owner Device',
    p_contact_numbers text default '',
    p_contact_email text default '',
    p_state text default '',
    p_lga text default '',
    p_market_or_plaza text default '',
    p_latitude double precision default null,
    p_longitude double precision default null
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
    quote_window_start timestamptz,
    attendant_name text,
    contact_numbers text,
    contact_email text,
    shop_number text,
    state text,
    lga text,
    market_or_plaza text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz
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
    v_valid_coords boolean;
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

    v_valid_coords := (p_latitude is not null and p_longitude is not null and p_latitude between -90 and 90 and p_longitude between -180 and 180);
    v_token := encode(gen_random_bytes(32), 'hex');

    insert into public.artisan_accounts as a (
        email, password_hash, full_name, business_name,
        business_phone, business_address, role,
        subscription_start, subscription_end, max_quotes, quotes_used, max_devices,
        allowed_verticals, is_active, session_token, quote_limit_period, quote_limit_custom_days, quote_window_start,
        contact_numbers, contact_email, state, lga, market_or_plaza,
        latitude, longitude, location_updated_at
    )
    values (
        v_clean_email,
        crypt(p_password, gen_salt('bf', 10)),
        v_clean_name,
        coalesce(nullif(trim(p_business_name), ''), 'SiteSabi Owner'),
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
        now(),
        coalesce(trim(p_contact_numbers), ''),
        coalesce(trim(p_contact_email), ''),
        coalesce(trim(p_state), ''),
        coalesce(trim(p_lga), ''),
        coalesce(trim(p_market_or_plaza), ''),
        case when v_valid_coords then p_latitude else null end,
        case when v_valid_coords then p_longitude else null end,
        case when v_valid_coords then now() else null end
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
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start,
           a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
           a.state, a.lga, a.market_or_plaza, a.product_categories,
           a.latitude, a.longitude, a.location_updated_at
    from public.artisan_accounts a
    where a.id = v_id;
end;
$$;

-- 3. User Login (verifies bcrypt hash on server, binds device, enforces max_devices & returns server_now)
drop function if exists public.login_user(text, text, text, text);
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
    quote_window_start timestamptz,
    attendant_name text,
    contact_numbers text,
    contact_email text,
    shop_number text,
    state text,
    lga text,
    market_or_plaza text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz,
    plan_tier text,
    logo_url text,
    whatsapp_number text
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
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start,
           a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
           a.state, a.lga, a.market_or_plaza, a.product_categories,
           a.latitude, a.longitude, a.location_updated_at,
           coalesce(a.plan_tier, 'FREE'), coalesce(a.logo_url, ''),
           coalesce(nullif(trim(a.whatsapp_number), ''), coalesce(a.business_phone, ''))
    from public.artisan_accounts a
    where a.id = v_user.id;
end;
$$;

-- 4. Refresh active user's subscription, active device count, & server timestamp
drop function if exists public.refresh_my_profile(uuid, text);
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
    quote_window_start timestamptz,
    attendant_name text,
    contact_numbers text,
    contact_email text,
    shop_number text,
    state text,
    lga text,
    market_or_plaza text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz,
    plan_tier text,
    logo_url text,
    whatsapp_number text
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
           public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now()) as quote_window_start,
           a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
           a.state, a.lga, a.market_or_plaza, a.product_categories,
           a.latitude, a.longitude, a.location_updated_at,
           coalesce(a.plan_tier, 'FREE'), coalesce(a.logo_url, ''),
           coalesce(nullif(trim(a.whatsapp_number), ''), coalesce(a.business_phone, ''))
    from public.artisan_accounts a
    where a.id = p_user_id;
end;
$$;

-- 5. Artisan / Site Engineer / Seller: Update personal PDF business branding & shop location
drop function if exists public.update_my_branding(uuid, text, text, text, text, text, text, text, text, text, text, text, text, text);
drop function if exists public.update_my_branding(uuid, text, text, text, text, text, text, text, text, text, text, text, text, text, double precision, double precision, boolean);
create or replace function public.update_my_branding(
    p_user_id uuid,
    p_session_token text,
    p_full_name text,
    p_business_name text,
    p_business_phone text default '',
    p_business_address text default '',
    p_attendant_name text default '',
    p_contact_numbers text default '',
    p_contact_email text default '',
    p_shop_number text default '',
    p_state text default '',
    p_lga text default '',
    p_market_or_plaza text default '',
    p_product_categories text default '',
    p_latitude double precision default null,
    p_longitude double precision default null,
    p_clear_location_coordinates boolean default false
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
    quote_window_start timestamptz,
    attendant_name text,
    contact_numbers text,
    contact_email text,
    shop_number text,
    state text,
    lga text,
    market_or_plaza text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
#variable_conflict use_column
declare
    v_has_devices boolean := false;
    v_authorized boolean := false;
    v_valid_coords boolean := false;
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

    v_valid_coords := (p_latitude is not null and p_longitude is not null and p_latitude between -90 and 90 and p_longitude between -180 and 180);

    update public.artisan_accounts as a
    set full_name = coalesce(nullif(trim(p_full_name), ''), a.full_name),
        business_name = coalesce(nullif(trim(p_business_name), ''), a.business_name),
        business_phone = coalesce(trim(p_business_phone), ''),
        business_address = coalesce(trim(p_business_address), ''),
        attendant_name = coalesce(trim(p_attendant_name), ''),
        contact_numbers = coalesce(trim(p_contact_numbers), ''),
        contact_email = coalesce(trim(p_contact_email), ''),
        shop_number = coalesce(trim(p_shop_number), ''),
        state = coalesce(trim(p_state), ''),
        lga = coalesce(trim(p_lga), ''),
        market_or_plaza = coalesce(trim(p_market_or_plaza), ''),
        product_categories = coalesce(trim(p_product_categories), ''),
        latitude = case
            when coalesce(p_clear_location_coordinates, false) then null
            when v_valid_coords then p_latitude
            else a.latitude
        end,
        longitude = case
            when coalesce(p_clear_location_coordinates, false) then null
            when v_valid_coords then p_longitude
            else a.longitude
        end,
        location_updated_at = case
            when coalesce(p_clear_location_coordinates, false) then null
            when v_valid_coords and (a.latitude is distinct from p_latitude or a.longitude is distinct from p_longitude) then now()
            else a.location_updated_at
        end,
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
           public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now()) as quote_window_start,
           a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
           a.state, a.lga, a.market_or_plaza, a.product_categories,
           a.latitude, a.longitude, a.location_updated_at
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
drop function if exists public.admin_list_users(uuid, text);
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
    quote_window_start timestamptz,
    attendant_name text,
    contact_numbers text,
    contact_email text,
    shop_number text,
    state text,
    lga text,
    market_or_plaza text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz,
    plan_tier text,
    logo_url text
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
           public.qr_compute_window_start(a.subscription_start, a.quote_limit_period, a.quote_limit_custom_days, now()) as quote_window_start,
           a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
           a.state, a.lga, a.market_or_plaza, a.product_categories,
           a.latitude, a.longitude, a.location_updated_at,
           coalesce(a.plan_tier, 'FREE'), coalesce(a.logo_url, '')
    from public.artisan_accounts a
    order by case when a.plan_tier = 'PREMIUM' then 0 when a.plan_tier = 'PAID' then 1 else 2 end asc, a.created_at desc;
end;
$$;

-- 8. Admin: Create new Artisan, Site Engineer or Seller user with verticals, PDF/Shop branding, location, quote & device limits
drop function if exists public.admin_create_user(uuid, text, text, text, text, text, text, text, text, timestamptz, integer, text, integer, double precision, text, text, integer, text, text, text, text, text, text, text, text);
drop function if exists public.admin_create_user(uuid, text, text, text, text, text, text, text, text, timestamptz, integer, text, integer, double precision, text, text, integer, text, text, text, text, text, text, text, text, double precision, double precision);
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
    p_quote_limit_custom_days integer default 30,
    p_attendant_name text default '',
    p_contact_numbers text default '',
    p_contact_email text default '',
    p_shop_number text default '',
    p_state text default '',
    p_lga text default '',
    p_market_or_plaza text default '',
    p_product_categories text default '',
    p_latitude double precision default null,
    p_longitude double precision default null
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
    quote_window_start timestamptz,
    attendant_name text,
    contact_numbers text,
    contact_email text,
    shop_number text,
    state text,
    lga text,
    market_or_plaza text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz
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
    v_valid_coords boolean;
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
        when upper(trim(coalesce(p_role, ''))) in ('SELLER', 'VENDOR', 'SHOP') then 'SELLER'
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
    v_valid_coords := (p_latitude is not null and p_longitude is not null and p_latitude between -90 and 90 and p_longitude between -180 and 180);

    insert into public.artisan_accounts as a (
        email, password_hash, full_name, business_name,
        business_phone, business_address, role,
        subscription_start, subscription_end, max_quotes, quotes_used, max_devices, allowed_verticals, is_active,
        custom_plan_price_ngn, admin_notes, quote_limit_period, quote_limit_custom_days, quote_window_start,
        attendant_name, contact_numbers, contact_email, shop_number, state, lga, market_or_plaza, product_categories,
        latitude, longitude, location_updated_at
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
        now(),
        coalesce(trim(p_attendant_name), ''),
        coalesce(trim(p_contact_numbers), ''),
        coalesce(trim(p_contact_email), ''),
        coalesce(trim(p_shop_number), ''),
        coalesce(trim(p_state), ''),
        coalesce(trim(p_lga), ''),
        coalesce(trim(p_market_or_plaza), ''),
        coalesce(trim(p_product_categories), ''),
        case when v_valid_coords then p_latitude else null end,
        case when v_valid_coords then p_longitude else null end,
        case when v_valid_coords then now() else null end
    )
    returning a.id into v_new_id;

    return query
    select a.id, a.email, a.full_name, a.business_name, a.business_phone,
           a.business_address, a.role, a.subscription_start, a.subscription_end,
           a.max_quotes, a.quotes_used, a.max_devices, 0::integer, a.allowed_verticals, a.is_active, now(),
           a.custom_plan_price_ngn, a.admin_notes,
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start,
           a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
           a.state, a.lga, a.market_or_plaza, a.product_categories,
           a.latitude, a.longitude, a.location_updated_at
    from public.artisan_accounts a
    where a.id = v_new_id;
end;
$$;

-- 9. Admin: Update / re-subscribe Artisan, Site Engineer or Seller limits, dates, devices, verticals, location & cycle reset
drop function if exists public.admin_update_subscription(uuid, text, uuid, timestamptz, integer, boolean, text, boolean, integer, text, text, text, text, text, integer, double precision, boolean, text, text, integer, text, text, text, text, text, text, text, text);
drop function if exists public.admin_update_subscription(uuid, text, uuid, timestamptz, integer, boolean, text, boolean, integer, text, text, text, text, text, integer, double precision, boolean, text, text, integer, text, text, text, text, text, text, text, text, double precision, double precision, boolean);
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
    p_quote_limit_custom_days integer default null,
    p_attendant_name text default null,
    p_contact_numbers text default null,
    p_contact_email text default null,
    p_shop_number text default null,
    p_state text default null,
    p_lga text default null,
    p_market_or_plaza text default null,
    p_product_categories text default null,
    p_latitude double precision default null,
    p_longitude double precision default null,
    p_clear_location_coordinates boolean default false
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
    quote_window_start timestamptz,
    attendant_name text,
    contact_numbers text,
    contact_email text,
    shop_number text,
    state text,
    lga text,
    market_or_plaza text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz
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
    v_valid_coords boolean;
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
        when upper(trim(p_role)) in ('SITE_ENGINEER', 'ENGINEER') then 'SITE_ENGINEER'
        when upper(trim(p_role)) in ('SELLER', 'VENDOR', 'SHOP') then 'SELLER'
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
    v_valid_coords := (p_latitude is not null and p_longitude is not null and p_latitude between -90 and 90 and p_longitude between -180 and 180);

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
        attendant_name = coalesce(p_attendant_name, a.attendant_name),
        contact_numbers = coalesce(p_contact_numbers, a.contact_numbers),
        contact_email = coalesce(p_contact_email, a.contact_email),
        shop_number = coalesce(p_shop_number, a.shop_number),
        state = coalesce(p_state, a.state),
        lga = coalesce(p_lga, a.lga),
        market_or_plaza = coalesce(p_market_or_plaza, a.market_or_plaza),
        product_categories = coalesce(p_product_categories, a.product_categories),
        latitude = case
            when coalesce(p_clear_location_coordinates, false) then null
            when v_valid_coords then p_latitude
            else a.latitude
        end,
        longitude = case
            when coalesce(p_clear_location_coordinates, false) then null
            when v_valid_coords then p_longitude
            else a.longitude
        end,
        location_updated_at = case
            when coalesce(p_clear_location_coordinates, false) then null
            when v_valid_coords and (a.latitude is distinct from p_latitude or a.longitude is distinct from p_longitude) then now()
            else a.location_updated_at
        end,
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
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start,
           a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
           a.state, a.lga, a.market_or_plaza, a.product_categories,
           a.latitude, a.longitude, a.location_updated_at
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
drop function if exists public.increment_my_quote_usage(uuid, text, integer, text, text);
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
    quote_window_start timestamptz,
    attendant_name text,
    contact_numbers text,
    contact_email text,
    shop_number text,
    state text,
    lga text,
    market_or_plaza text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz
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

    if v_user.role not in ('ADMIN', 'SELLER') and v_safe_delta > 0 then
        if v_user.subscription_end <= now() then
            raise exception 'Subscription days expired. Contact SiteSabi Admin to re-subscribe.';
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
                       a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start,
                       a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
                       a.state, a.lga, a.market_or_plaza, a.product_categories,
                       a.latitude, a.longitude, a.location_updated_at
                from public.artisan_accounts a
                where a.id = p_user_id;
                return;
            end if;
        end if;

        -- Hard Free-tier post-trial cap: max 2 active quotations per 30 days
        if upper(coalesce(v_user.plan_tier, 'FREE')) = 'FREE'
           and (v_user.subscription_start is null or now() > (v_user.subscription_start + interval '30 days')) then
            if (
                select count(*) from public.quote_usage_ledger l
                where l.user_id = p_user_id
                  and l.created_at >= now() - interval '30 days'
            ) >= 2 then
                raise exception 'Free plan limit reached (2 quotations / 30 days after 1-month trial). Upgrade to Pro for unlimited quotes.';
            end if;
        end if;

        if v_user.max_quotes = 0 or (v_user.max_quotes > 0 and v_user.quotes_used >= v_user.max_quotes) then
            raise exception 'Quotation quota reached for the active limit period. Contact SiteSabi Admin to re-subscribe.';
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
           a.quote_limit_period, a.quote_limit_custom_days, a.quote_window_start,
           a.attendant_name, a.contact_numbers, a.contact_email, a.shop_number,
           a.state, a.lga, a.market_or_plaza, a.product_categories,
           a.latitude, a.longitude, a.location_updated_at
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

-- ============================================================================
-- 15. Seller: List own product inventory
-- ============================================================================
create or replace function public.list_my_seller_products(
    p_user_id uuid,
    p_session_token text
)
returns table (
    product_uid text,
    seller_user_id uuid,
    name text,
    category text,
    brand_or_spec text,
    sku_code text,
    description text,
    unit_label text,
    price_ngn double precision,
    stock_quantity integer,
    is_available boolean,
    is_negotiable boolean,
    min_order_quantity integer,
    created_at timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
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

    return query
    select p.product_uid, p.seller_user_id, p.name, p.category,
           p.brand_or_spec, p.sku_code, p.description, p.unit_label,
           p.price_ngn, p.stock_quantity, p.is_available, p.is_negotiable,
           p.min_order_quantity, p.created_at, p.updated_at
    from public.seller_products p
    where p.seller_user_id = p_user_id
    order by p.updated_at desc, p.name asc;
end;
$$;

-- 16. Seller: Upsert product item (create or edit price/availability/quantity/negotiable)
create or replace function public.upsert_my_seller_product(
    p_user_id uuid,
    p_session_token text,
    p_product_uid text,
    p_name text,
    p_category text default 'General Building Materials',
    p_brand_or_spec text default '',
    p_sku_code text default '',
    p_description text default '',
    p_unit_label text default 'piece',
    p_price_ngn double precision default 0,
    p_stock_quantity integer default 0,
    p_is_available boolean default true,
    p_is_negotiable boolean default false,
    p_min_order_quantity integer default 1
)
returns table (
    product_uid text,
    seller_user_id uuid,
    name text,
    category text,
    brand_or_spec text,
    sku_code text,
    description text,
    unit_label text,
    price_ngn double precision,
    stock_quantity integer,
    is_available boolean,
    is_negotiable boolean,
    min_order_quantity integer,
    created_at timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
    v_clean_uid text;
    v_clean_name text;
begin
    select a.* into v_user
    from public.artisan_accounts a
    where a.id = p_user_id;

    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;

    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;

    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id
              and sd.session_token = p_session_token
              and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;

    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    if v_user.role not in ('SELLER', 'ADMIN') then
        raise exception 'Only Seller accounts can publish shop products.';
    end if;

    if v_user.role <> 'ADMIN' and v_user.subscription_end <= now() then
        raise exception 'Subscription expired. Contact SiteSabi Admin to re-subscribe.';
    end if;

    v_clean_uid := trim(coalesce(p_product_uid, ''));
    v_clean_name := trim(coalesce(p_name, ''));
    if v_clean_uid = '' or v_clean_name = '' then
        raise exception 'Product ID and name are required.';
    end if;

    -- Prevent hijacking another seller's product UID
    if exists(
        select 1 from public.seller_products sp
        where sp.product_uid = v_clean_uid
          and sp.seller_user_id <> p_user_id
    ) then
        raise exception 'Product ID belongs to another seller.';
    end if;

    insert into public.seller_products as sp (
        product_uid, seller_user_id, name, category, brand_or_spec,
        sku_code, description, unit_label, price_ngn, stock_quantity,
        is_available, is_negotiable, min_order_quantity, created_at, updated_at
    )
    values (
        v_clean_uid,
        p_user_id,
        v_clean_name,
        coalesce(nullif(trim(p_category), ''), 'General Building Materials'),
        coalesce(trim(p_brand_or_spec), ''),
        coalesce(trim(p_sku_code), ''),
        coalesce(trim(p_description), ''),
        coalesce(nullif(trim(p_unit_label), ''), 'piece'),
        greatest(0, coalesce(p_price_ngn, 0)),
        greatest(0, coalesce(p_stock_quantity, 0)),
        coalesce(p_is_available, true),
        coalesce(p_is_negotiable, false),
        greatest(1, coalesce(p_min_order_quantity, 1)),
        now(),
        now()
    )
    on conflict (product_uid) do update
    set name = excluded.name,
        category = excluded.category,
        brand_or_spec = excluded.brand_or_spec,
        sku_code = excluded.sku_code,
        description = excluded.description,
        unit_label = excluded.unit_label,
        price_ngn = excluded.price_ngn,
        stock_quantity = excluded.stock_quantity,
        is_available = excluded.is_available,
        is_negotiable = excluded.is_negotiable,
        min_order_quantity = excluded.min_order_quantity,
        updated_at = now();

    return query
    select p.product_uid, p.seller_user_id, p.name, p.category,
           p.brand_or_spec, p.sku_code, p.description, p.unit_label,
           p.price_ngn, p.stock_quantity, p.is_available, p.is_negotiable,
           p.min_order_quantity, p.created_at, p.updated_at
    from public.seller_products p
    where p.product_uid = v_clean_uid
      and p.seller_user_id = p_user_id;
end;
$$;

-- 17. Seller: Delete own product
create or replace function public.delete_my_seller_product(
    p_user_id uuid,
    p_session_token text,
    p_product_uid text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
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

    delete from public.seller_products sp
    where sp.product_uid = trim(coalesce(p_product_uid, ''))
      and sp.seller_user_id = p_user_id;

    return true;
end;
$$;

-- 17b. Device-ID Rater Profiles (binds an app/browser device UUID to a required display name)
create table if not exists public.device_rater_profiles (
    device_id text primary key,
    display_name text not null check (length(trim(display_name)) >= 2),
    user_id uuid references public.artisan_accounts(id) on delete set null,
    last_role text not null default 'GUEST' check (last_role in ('GUEST', 'ARTISAN', 'SITE_ENGINEER', 'SELLER', 'ADMIN')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

alter table public.device_rater_profiles enable row level security;

-- 17c. Directory Ratings (Providers, Sellers/Shops, and Materials/Products)
create table if not exists public.directory_ratings (
    id uuid primary key default gen_random_uuid(),
    rater_device_id text not null references public.device_rater_profiles(device_id) on delete cascade,
    rater_user_id uuid references public.artisan_accounts(id) on delete set null,
    rater_name text not null check (length(trim(rater_name)) >= 2),
    rater_role text not null default 'GUEST' check (rater_role in ('GUEST', 'ARTISAN', 'SITE_ENGINEER', 'SELLER', 'ADMIN')),
    target_type text not null check (target_type in ('PROVIDER', 'SELLER', 'PRODUCT')),
    target_id text not null check (length(trim(target_id)) > 0),
    target_label text not null default '',
    rating integer not null check (rating between 1 and 5),
    comment text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    unique (rater_device_id, target_type, target_id)
);

create index if not exists idx_directory_ratings_target on public.directory_ratings (target_type, target_id, updated_at desc);
create index if not exists idx_directory_ratings_device on public.directory_ratings (rater_device_id, updated_at desc);
create index if not exists idx_directory_ratings_user on public.directory_ratings (rater_user_id);

-- Deduplicate any legacy duplicate rows per signed-in user before creating the unique index
delete from public.directory_ratings dr
using (
    select id,
           row_number() over (
               partition by rater_user_id, target_type, target_id
               order by updated_at desc, created_at desc, id desc
           ) as rn
    from public.directory_ratings
    where rater_user_id is not null
) ranked
where dr.id = ranked.id
  and ranked.rn > 1;

-- Strict 1-rating-per-authenticated-user across ALL devices (paired with unique (rater_device_id, target_type, target_id))
create unique index if not exists idx_directory_ratings_unique_user_target
    on public.directory_ratings (rater_user_id, target_type, target_id)
    where rater_user_id is not null;

alter table public.directory_ratings enable row level security;

-- 17d. Device Rater Profile Lookup RPC
drop function if exists public.get_device_rater_profile(text);
create or replace function public.get_device_rater_profile(
    p_device_id text
)
returns table (
    device_id text,
    display_name text,
    last_role text,
    ratings_count integer,
    updated_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    select p.device_id,
           p.display_name,
           p.last_role,
           (select count(*)::integer from public.directory_ratings dr where dr.rater_device_id = p.device_id) as ratings_count,
           p.updated_at
    from public.device_rater_profiles p
    where p.device_id = trim(coalesce(p_device_id, ''));
$$;

-- 17d-2. Lookup current user's or device's single existing rating for a target
drop function if exists public.get_my_directory_rating(text, text, text, uuid, text);
create or replace function public.get_my_directory_rating(
    p_device_id text,
    p_target_type text,
    p_target_id text,
    p_user_id uuid default null,
    p_session_token text default null
)
returns table (
    rating_id uuid,
    target_type text,
    target_id text,
    rater_device_id text,
    rater_user_id uuid,
    rater_name text,
    rater_role text,
    rating integer,
    comment text,
    updated_at timestamptz,
    is_account_locked boolean
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_device_id text := trim(coalesce(p_device_id, ''));
    v_target_type text := upper(trim(coalesce(p_target_type, '')));
    v_target_id text := trim(coalesce(p_target_id, ''));
    v_verified_user_id uuid := null;
    v_has_devices boolean := false;
    v_authorized boolean := false;
begin
    if v_target_type not in ('PROVIDER', 'SELLER', 'PRODUCT') or v_target_id = '' then
        return;
    end if;

    if p_user_id is not null and trim(coalesce(p_session_token, '')) <> '' then
        select exists(select 1 from public.subscriber_devices where user_id = p_user_id) into v_has_devices;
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
                select 1
                from public.artisan_accounts a
                where a.id = p_user_id
                  and a.session_token = p_session_token
                  and a.is_active = true
            ) into v_authorized;
        end if;
        if v_authorized then
            v_verified_user_id := p_user_id;
        end if;
    end if;

    return query
    select dr.id,
           dr.target_type,
           dr.target_id,
           dr.rater_device_id,
           case
               when v_verified_user_id is not null and dr.rater_user_id = v_verified_user_id then dr.rater_user_id
               else null
           end as rater_user_id,
           dr.rater_name,
           dr.rater_role,
           dr.rating,
           dr.comment,
           dr.updated_at,
           (dr.rater_user_id is not null and (v_verified_user_id is null or dr.rater_user_id <> v_verified_user_id)) as is_account_locked
    from public.directory_ratings dr
    where dr.target_type = v_target_type
      and dr.target_id = v_target_id
      and (
          (v_verified_user_id is not null and dr.rater_user_id = v_verified_user_id)
          or (v_device_id <> '' and dr.rater_device_id = v_device_id)
      )
    order by
        case when v_verified_user_id is not null and dr.rater_user_id = v_verified_user_id then 0 else 1 end asc,
        dr.updated_at desc
    limit 1;
end;
$$;

-- 17e. Submit or Update a Directory Rating RPC (Strict 1 rating per user AND 1 rating per device)
drop function if exists public.submit_directory_rating(text, text, text, text, integer, text, uuid, text, text);
create or replace function public.submit_directory_rating(
    p_device_id text,
    p_rater_name text,
    p_target_type text,
    p_target_id text,
    p_rating integer,
    p_comment text default '',
    p_user_id uuid default null,
    p_session_token text default null,
    p_target_label text default ''
)
returns table (
    rating_id uuid,
    target_type text,
    target_id text,
    rater_device_id text,
    rater_name text,
    rater_role text,
    rating integer,
    comment text,
    avg_rating double precision,
    rating_count integer,
    updated_at timestamptz,
    is_updated boolean
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_device_id text := trim(coalesce(p_device_id, ''));
    v_rater_name text := left(trim(coalesce(p_rater_name, '')), 80);
    v_target_type text := upper(trim(coalesce(p_target_type, '')));
    v_target_id text := trim(coalesce(p_target_id, ''));
    v_comment text := left(trim(coalesce(p_comment, '')), 500);
    v_target_label text := left(trim(coalesce(p_target_label, '')), 160);
    v_rater_role text := 'GUEST';
    v_verified_user_id uuid := null;
    v_has_devices boolean := false;
    v_authorized boolean := false;
    v_target_owner_id uuid := null;
    v_device_row_id uuid := null;
    v_device_row_user_id uuid := null;
    v_user_row_id uuid := null;
    v_saved_id uuid;
    v_saved_updated_at timestamptz;
    v_is_updated boolean := false;
    v_avg double precision := 0.0;
    v_count integer := 0;
begin
    if length(v_device_id) < 6 or length(v_device_id) > 128 then
        raise exception 'A valid device ID is required to submit a rating.';
    end if;

    if length(v_rater_name) < 2 then
        raise exception 'Your name is required before submitting a rating (at least 2 characters).';
    end if;

    if v_target_type not in ('PROVIDER', 'SELLER', 'PRODUCT') then
        raise exception 'Invalid rating target type. Expected PROVIDER, SELLER, or PRODUCT.';
    end if;

    if v_target_id = '' then
        raise exception 'A target identifier is required.';
    end if;

    if p_rating is null or p_rating < 1 or p_rating > 5 then
        raise exception 'Rating must be between 1 and 5 stars.';
    end if;

    -- Optional authenticated session check (upgrades rater_role from GUEST to actual role)
    if p_user_id is not null and trim(coalesce(p_session_token, '')) <> '' then
        select exists(select 1 from public.subscriber_devices where user_id = p_user_id) into v_has_devices;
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
                select 1
                from public.artisan_accounts a
                where a.id = p_user_id
                  and a.session_token = p_session_token
                  and a.is_active = true
            ) into v_authorized;
        end if;

        if not v_authorized then
            raise exception 'Unauthorized session. Please sign in again to rate as a verified member.';
        end if;

        select a.id, a.role
        into v_verified_user_id, v_rater_role
        from public.artisan_accounts a
        where a.id = p_user_id;
    end if;

    -- Verify target exists and prevent self-rating for authenticated members
    if v_target_type in ('PROVIDER', 'SELLER') then
        begin
            v_target_owner_id := v_target_id::uuid;
        exception when others then
            raise exception 'Invalid provider or seller ID.';
        end;

        select coalesce(nullif(v_target_label, ''), nullif(trim(a.business_name), ''), a.full_name)
        into v_target_label
        from public.artisan_accounts a
        where a.id = v_target_owner_id
          and a.is_active = true
          and (
              (v_target_type = 'PROVIDER' and a.role in ('ARTISAN', 'SITE_ENGINEER'))
              or (v_target_type = 'SELLER' and a.role = 'SELLER')
          );

        if v_target_label is null then
            raise exception 'Target account was not found in the directory.';
        end if;

        if v_verified_user_id is not null and v_verified_user_id = v_target_owner_id then
            raise exception 'You cannot rate your own profile or shop.';
        end if;
    else
        select sp.seller_user_id, coalesce(nullif(v_target_label, ''), sp.name)
        into v_target_owner_id, v_target_label
        from public.seller_products sp
        where sp.product_uid = v_target_id;

        if v_target_owner_id is null then
            raise exception 'Target material/product was not found in the catalog.';
        end if;

        if v_verified_user_id is not null and v_verified_user_id = v_target_owner_id then
            raise exception 'You cannot rate your own product listing.';
        end if;
    end if;

    -- Bind/update device_id -> required display name
    insert into public.device_rater_profiles (device_id, display_name, user_id, last_role, created_at, updated_at)
    values (v_device_id, v_rater_name, v_verified_user_id, coalesce(v_rater_role, 'GUEST'), now(), now())
    on conflict (device_id) do update
    set display_name = excluded.display_name,
        user_id = coalesce(excluded.user_id, public.device_rater_profiles.user_id),
        last_role = case when excluded.last_role <> 'GUEST' then excluded.last_role else public.device_rater_profiles.last_role end,
        updated_at = now();

    -- Look up existing rating by this device AND (if signed in) by this user across any device
    select dr.id, dr.rater_user_id
    into v_device_row_id, v_device_row_user_id
    from public.directory_ratings dr
    where dr.rater_device_id = v_device_id
      and dr.target_type = v_target_type
      and dr.target_id = v_target_id
    limit 1;

    if v_verified_user_id is not null then
        select dr.id
        into v_user_row_id
        from public.directory_ratings dr
        where dr.rater_user_id = v_verified_user_id
          and dr.target_type = v_target_type
          and dr.target_id = v_target_id
        limit 1;
    end if;

    -- Prevent guest or another account from overwriting an account-owned rating on the same device
    if v_device_row_id is not null and v_device_row_user_id is not null then
        if v_verified_user_id is null then
            raise exception 'This device already rated this item with a signed-in account. Sign in to update your single rating.';
        elsif v_device_row_user_id <> v_verified_user_id then
            raise exception 'This device already submitted a rating under another account.';
        end if;
    end if;

    -- Case A: Signed-in user already rated this target (same or different device) -> update their single row
    if v_user_row_id is not null then
        if v_device_row_id is not null and v_device_row_id <> v_user_row_id then
            -- Merge away an unlinked guest row on the current device so only 1 row exists for this user & device
            delete from public.directory_ratings where id = v_device_row_id;
        end if;

        update public.directory_ratings
        set rater_device_id = v_device_id,
            rater_name = v_rater_name,
            rater_role = coalesce(v_rater_role, rater_role),
            target_label = case when v_target_label <> '' then v_target_label else target_label end,
            rating = p_rating,
            comment = v_comment,
            updated_at = now()
        where id = v_user_row_id
        returning id, public.directory_ratings.updated_at into v_saved_id, v_saved_updated_at;
        v_is_updated := true;

    -- Case B: Device already rated this target -> update that single row (and claim for user if signed in)
    elsif v_device_row_id is not null then
        update public.directory_ratings
        set rater_user_id = coalesce(v_verified_user_id, rater_user_id),
            rater_name = v_rater_name,
            rater_role = case when v_rater_role <> 'GUEST' then v_rater_role else rater_role end,
            target_label = case when v_target_label <> '' then v_target_label else target_label end,
            rating = p_rating,
            comment = v_comment,
            updated_at = now()
        where id = v_device_row_id
        returning id, public.directory_ratings.updated_at into v_saved_id, v_saved_updated_at;
        v_is_updated := true;

    -- Case C: First rating for this target by both user and device
    else
        insert into public.directory_ratings (
            rater_device_id, rater_user_id, rater_name, rater_role,
            target_type, target_id, target_label, rating, comment, created_at, updated_at
        )
        values (
            v_device_id, v_verified_user_id, v_rater_name, coalesce(v_rater_role, 'GUEST'),
            v_target_type, v_target_id, coalesce(v_target_label, ''), p_rating, v_comment, now(), now()
        )
        returning id, public.directory_ratings.updated_at into v_saved_id, v_saved_updated_at;
        v_is_updated := false;
    end if;

    select coalesce(round(avg(dr.rating)::numeric, 2)::double precision, 0.0),
           count(*)::integer
    into v_avg, v_count
    from public.directory_ratings dr
    where dr.target_type = v_target_type
      and dr.target_id = v_target_id;

    return query
    select v_saved_id,
           v_target_type,
           v_target_id,
           v_device_id,
           v_rater_name,
           coalesce(v_rater_role, 'GUEST'),
           p_rating,
           v_comment,
           v_avg,
           v_count,
           v_saved_updated_at,
           v_is_updated;
end;
$$;

-- 17f. List Ratings & Reviews for a Provider, Seller/Shop, or Product RPC
drop function if exists public.list_directory_ratings(text, text, integer);
create or replace function public.list_directory_ratings(
    p_target_type text,
    p_target_id text,
    p_limit integer default 30
)
returns table (
    id uuid,
    target_type text,
    target_id text,
    rater_name text,
    rater_role text,
    rater_device_hint text,
    rating integer,
    comment text,
    avg_rating double precision,
    rating_count integer,
    updated_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    with stats as (
        select coalesce(round(avg(dr.rating)::numeric, 2)::double precision, 0.0) as avg_rating,
               count(*)::integer as rating_count
        from public.directory_ratings dr
        where dr.target_type = upper(trim(coalesce(p_target_type, '')))
          and dr.target_id = trim(coalesce(p_target_id, ''))
    )
    select dr.id,
           dr.target_type,
           dr.target_id,
           dr.rater_name,
           dr.rater_role,
           left(dr.rater_device_id, 6) as rater_device_hint,
           dr.rating,
           dr.comment,
           stats.avg_rating,
           stats.rating_count,
           dr.updated_at
    from public.directory_ratings dr
    cross join stats
    where dr.target_type = upper(trim(coalesce(p_target_type, '')))
      and dr.target_id = trim(coalesce(p_target_id, ''))
    order by dr.updated_at desc
    limit greatest(1, least(coalesce(p_limit, 30), 100));
$$;

-- 18. Public Directory RPC: Active Artisans, Site Engineers & Sellers (with rating aggregates)
-- NEVER exposes password_hash, session_token, admin_notes, or custom_plan_price_ngn.
drop function if exists public.public_directory_providers(text, text, text, text, text, text);
create or replace function public.public_directory_providers(
    p_role text default null,
    p_state text default null,
    p_lga text default null,
    p_market_or_plaza text default null,
    p_category text default null,
    p_search text default null
)
returns table (
    id uuid,
    role text,
    full_name text,
    attendant_name text,
    business_name text,
    shop_number text,
    business_phone text,
    contact_numbers text,
    contact_email text,
    business_address text,
    state text,
    lga text,
    market_or_plaza text,
    allowed_verticals text,
    product_categories text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz,
    product_count integer,
    available_product_count integer,
    avg_rating double precision,
    rating_count integer,
    plan_tier text,
    logo_url text,
    whatsapp_number text,
    updated_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    select a.id,
           a.role,
           a.full_name,
           a.attendant_name,
           a.business_name,
           a.shop_number,
           a.business_phone,
           a.contact_numbers,
           a.contact_email,
           a.business_address,
           a.state,
           a.lga,
           a.market_or_plaza,
           case when a.role = 'SELLER' then '' else a.allowed_verticals end as allowed_verticals,
           a.product_categories,
           a.latitude,
           a.longitude,
           a.location_updated_at,
           (select count(*)::integer from public.seller_products sp where sp.seller_user_id = a.id) as product_count,
           (select count(*)::integer from public.seller_products sp where sp.seller_user_id = a.id and sp.is_available = true and sp.stock_quantity > 0) as available_product_count,
           coalesce((
               select round(avg(dr.rating)::numeric, 2)::double precision
               from public.directory_ratings dr
               where dr.target_type = case when a.role = 'SELLER' then 'SELLER' else 'PROVIDER' end
                 and dr.target_id = a.id::text
           ), 0.0) as avg_rating,
           coalesce((
               select count(*)::integer
               from public.directory_ratings dr
               where dr.target_type = case when a.role = 'SELLER' then 'SELLER' else 'PROVIDER' end
                 and dr.target_id = a.id::text
           ), 0) as rating_count,
           coalesce(a.plan_tier, 'FREE') as plan_tier,
           coalesce(a.logo_url, '') as logo_url,
           coalesce(nullif(trim(a.whatsapp_number), ''), coalesce(a.business_phone, '')) as whatsapp_number,
           a.updated_at
    from public.artisan_accounts a
    where a.role in ('ARTISAN', 'SITE_ENGINEER', 'SELLER')
      and a.is_active = true
      and a.subscription_end > now()
      and (
          p_role is null or trim(p_role) = '' or upper(trim(p_role)) = 'ALL'
          or (upper(trim(p_role)) = 'PRO' and a.role in ('ARTISAN', 'SITE_ENGINEER'))
          or a.role = upper(trim(p_role))
      )
      and (p_state is null or trim(p_state) = '' or lower(a.state) = lower(trim(p_state)))
      and (p_lga is null or trim(p_lga) = '' or lower(a.lga) = lower(trim(p_lga)))
      and (p_market_or_plaza is null or trim(p_market_or_plaza) = '' or a.market_or_plaza ilike '%' || trim(p_market_or_plaza) || '%')
      and (
          p_category is null or trim(p_category) = ''
          or (a.role = 'SELLER' and a.product_categories ilike '%' || trim(p_category) || '%')
          or (a.role <> 'SELLER' and a.allowed_verticals ilike '%' || trim(p_category) || '%')
      )
      and (
          p_search is null or trim(p_search) = ''
          or a.business_name ilike '%' || trim(p_search) || '%'
          or a.full_name ilike '%' || trim(p_search) || '%'
          or a.attendant_name ilike '%' || trim(p_search) || '%'
          or a.shop_number ilike '%' || trim(p_search) || '%'
          or a.business_address ilike '%' || trim(p_search) || '%'
          or a.market_or_plaza ilike '%' || trim(p_search) || '%'
          or a.lga ilike '%' || trim(p_search) || '%'
          or a.state ilike '%' || trim(p_search) || '%'
          or a.product_categories ilike '%' || trim(p_search) || '%'
          or a.allowed_verticals ilike '%' || trim(p_search) || '%'
      )
    order by
        case upper(coalesce(a.plan_tier, 'FREE'))
            when 'PREMIUM' then 0
            when 'PAID' then 1
            else 2
        end asc,
        avg_rating desc,
        rating_count desc,
        a.business_name asc,
        a.updated_at desc;
$$;

-- 19. Public Directory RPC: Active Seller Products with shop, location, rating aggregates & BEST ranking
drop function if exists public.public_directory_products(text, text, text, text, boolean, boolean, text);
drop function if exists public.public_directory_products(text, text, text, text, boolean, boolean, text, uuid);
drop function if exists public.public_directory_products(text, text, text, text, boolean, boolean, text, uuid, text);
create or replace function public.public_directory_products(
    p_state text default null,
    p_lga text default null,
    p_market_or_plaza text default null,
    p_category text default null,
    p_available_only boolean default false,
    p_negotiable_only boolean default false,
    p_search text default null,
    p_seller_user_id uuid default null,
    p_sort_by text default 'BEST'
)
returns table (
    product_uid text,
    seller_user_id uuid,
    seller_business_name text,
    attendant_name text,
    shop_number text,
    business_phone text,
    contact_numbers text,
    contact_email text,
    business_address text,
    state text,
    lga text,
    market_or_plaza text,
    latitude double precision,
    longitude double precision,
    location_updated_at timestamptz,
    name text,
    category text,
    brand_or_spec text,
    sku_code text,
    description text,
    unit_label text,
    price_ngn double precision,
    stock_quantity integer,
    is_available boolean,
    is_negotiable boolean,
    min_order_quantity integer,
    product_avg_rating double precision,
    product_rating_count integer,
    seller_avg_rating double precision,
    seller_rating_count integer,
    plan_tier text,
    seller_logo_url text,
    image_url text,
    whatsapp_number text,
    updated_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    with enriched as (
        select sp.product_uid,
               sp.seller_user_id,
               a.business_name as seller_business_name,
               a.attendant_name,
               a.shop_number,
               a.business_phone,
               a.contact_numbers,
               a.contact_email,
               a.business_address,
               a.state,
               a.lga,
               a.market_or_plaza,
               a.latitude,
               a.longitude,
               a.location_updated_at,
               sp.name,
               sp.category,
               sp.brand_or_spec,
               sp.sku_code,
               sp.description,
               sp.unit_label,
               sp.price_ngn,
               sp.stock_quantity,
               sp.is_available,
               sp.is_negotiable,
               sp.min_order_quantity,
               coalesce((
                   select round(avg(dr.rating)::numeric, 2)::double precision
                   from public.directory_ratings dr
                   where dr.target_type = 'PRODUCT'
                     and dr.target_id = sp.product_uid
               ), 0.0) as product_avg_rating,
               coalesce((
                   select count(*)::integer
                   from public.directory_ratings dr
                   where dr.target_type = 'PRODUCT'
                     and dr.target_id = sp.product_uid
               ), 0) as product_rating_count,
               coalesce((
                   select round(avg(dr.rating)::numeric, 2)::double precision
                   from public.directory_ratings dr
                   where dr.target_type = 'SELLER'
                     and dr.target_id = a.id::text
               ), 0.0) as seller_avg_rating,
               coalesce((
                   select count(*)::integer
                   from public.directory_ratings dr
                   where dr.target_type = 'SELLER'
                     and dr.target_id = a.id::text
               ), 0) as seller_rating_count,
               coalesce(a.plan_tier, 'FREE') as plan_tier,
               coalesce(a.logo_url, '') as seller_logo_url,
               coalesce(sp.image_url, '') as image_url,
               coalesce(nullif(trim(a.whatsapp_number), ''), coalesce(a.business_phone, '')) as whatsapp_number,
               sp.updated_at
        from public.seller_products sp
        join public.artisan_accounts a on a.id = sp.seller_user_id
        where a.role = 'SELLER'
          and a.is_active = true
          and a.subscription_end > now()
          and (p_seller_user_id is null or sp.seller_user_id = p_seller_user_id)
          and (p_state is null or trim(p_state) = '' or lower(a.state) = lower(trim(p_state)))
          and (p_lga is null or trim(p_lga) = '' or lower(a.lga) = lower(trim(p_lga)))
          and (p_market_or_plaza is null or trim(p_market_or_plaza) = '' or a.market_or_plaza ilike '%' || trim(p_market_or_plaza) || '%')
          and (p_category is null or trim(p_category) = '' or lower(sp.category) = lower(trim(p_category)))
          and (not coalesce(p_available_only, false) or (sp.is_available = true and sp.stock_quantity > 0))
          and (not coalesce(p_negotiable_only, false) or sp.is_negotiable = true)
          and (
              p_search is null or trim(p_search) = ''
              or sp.name ilike '%' || trim(p_search) || '%'
              or sp.brand_or_spec ilike '%' || trim(p_search) || '%'
              or sp.sku_code ilike '%' || trim(p_search) || '%'
              or sp.description ilike '%' || trim(p_search) || '%'
              or sp.category ilike '%' || trim(p_search) || '%'
              or a.business_name ilike '%' || trim(p_search) || '%'
              or a.market_or_plaza ilike '%' || trim(p_search) || '%'
          )
    )
    select e.*
    from enriched e
    order by
        case upper(coalesce(e.plan_tier, 'FREE'))
            when 'PREMIUM' then 0
            when 'PAID' then 1
            else 2
        end asc,
        (e.is_available and e.stock_quantity > 0) desc,
        case
            when upper(trim(coalesce(p_sort_by, 'BEST'))) = 'CHEAPEST' then e.price_ngn
            else 0
        end asc,
        case
            when upper(trim(coalesce(p_sort_by, 'BEST'))) = 'NEWEST' then extract(epoch from e.updated_at)
            else 0
        end desc,
        case
            when e.product_rating_count > 0 then e.product_avg_rating
            else e.seller_avg_rating
        end desc,
        case
            when upper(trim(coalesce(p_sort_by, 'BEST'))) in ('BEST', 'HIGHEST_RATED') then e.price_ngn
            else 0
        end asc,
        (case when e.product_rating_count > 0 then e.product_rating_count else e.seller_rating_count end) desc,
        e.name asc;
$$;

-- 20. Public Directory RPC: Distinct locations populated by active providers
create or replace function public.public_directory_locations(
    p_state text default null,
    p_lga text default null
)
returns table (
    state text,
    lga text,
    market_or_plaza text,
    provider_count integer
)
language sql
security definer
set search_path = public, extensions
as $$
    select a.state,
           a.lga,
           a.market_or_plaza,
           count(*)::integer as provider_count
    from public.artisan_accounts a
    where a.role in ('ARTISAN', 'SITE_ENGINEER', 'SELLER')
      and a.is_active = true
      and a.subscription_end > now()
      and (trim(a.state) <> '' or trim(a.lga) <> '' or trim(a.market_or_plaza) <> '')
      and (p_state is null or trim(p_state) = '' or lower(a.state) = lower(trim(p_state)))
      and (p_lga is null or trim(p_lga) = '' or lower(a.lga) = lower(trim(p_lga)))
    group by a.state, a.lga, a.market_or_plaza
    order by a.state asc, a.lga asc, a.market_or_plaza asc;
$$;

grant execute on function public.has_any_admin() to anon, authenticated;
grant execute on function public.bootstrap_first_admin(text, text, text, text, text, text, text, text, text, text, text, text, text, double precision, double precision) to anon, authenticated;
grant execute on function public.login_user(text, text, text, text) to anon, authenticated;
grant execute on function public.refresh_my_profile(uuid, text) to anon, authenticated;
grant execute on function public.update_my_branding(uuid, text, text, text, text, text, text, text, text, text, text, text, text, text, double precision, double precision, boolean) to anon, authenticated;
grant execute on function public.change_my_password(uuid, text, text, text) to anon, authenticated;
grant execute on function public.admin_list_users(uuid, text) to anon, authenticated;
grant execute on function public.admin_create_user(uuid, text, text, text, text, text, text, text, text, timestamptz, integer, text, integer, double precision, text, text, integer, text, text, text, text, text, text, text, text, double precision, double precision) to anon, authenticated;
grant execute on function public.admin_update_subscription(uuid, text, uuid, timestamptz, integer, boolean, text, boolean, integer, text, text, text, text, text, integer, double precision, boolean, text, text, integer, text, text, text, text, text, text, text, text, double precision, double precision, boolean) to anon, authenticated;
grant execute on function public.admin_reset_user_password(uuid, text, uuid, text) to anon, authenticated;
grant execute on function public.admin_revoke_user_devices(uuid, text, uuid) to anon, authenticated;
grant execute on function public.increment_my_quote_usage(uuid, text, integer, text, text) to anon, authenticated;
grant execute on function public.get_subscription_payment_settings() to anon, authenticated;
grant execute on function public.admin_update_subscription_settings(uuid, text, text, text, text, text, text, text, double precision, double precision, double precision, integer, text, integer, double precision, text, integer) to anon, authenticated;
grant execute on function public.list_my_seller_products(uuid, text) to anon, authenticated;
grant execute on function public.upsert_my_seller_product(uuid, text, text, text, text, text, text, text, text, double precision, integer, boolean, boolean, integer) to anon, authenticated;
grant execute on function public.delete_my_seller_product(uuid, text, text) to anon, authenticated;
grant execute on function public.get_device_rater_profile(text) to anon, authenticated;
grant execute on function public.get_my_directory_rating(text, text, text, uuid, text) to anon, authenticated;
grant execute on function public.submit_directory_rating(text, text, text, text, integer, text, uuid, text, text) to anon, authenticated;
grant execute on function public.list_directory_ratings(text, text, integer) to anon, authenticated;
grant execute on function public.public_directory_providers(text, text, text, text, text, text) to anon, authenticated;
grant execute on function public.public_directory_products(text, text, text, text, boolean, boolean, text, uuid, text) to anon, authenticated;
grant execute on function public.public_directory_locations(text, text) to anon, authenticated;

-- ============================================================================
-- 21. PEER-TO-PEER TOOL LEASE & SALE (Artisans & Site Engineers)
-- ============================================================================
create table if not exists public.tool_listings (
    id uuid primary key default gen_random_uuid(),
    listing_uid text not null unique,
    owner_user_id uuid not null references public.artisan_accounts(id) on delete cascade,
    tool_name text not null,
    category text not null default 'Tools & Hardware',
    listing_type text not null default 'LEASE' check (listing_type in ('LEASE', 'SALE', 'LEASE_OR_SALE')),
    tool_condition text not null default 'GOOD' check (tool_condition in ('NEW', 'LIKE_NEW', 'GOOD', 'FAIR')),
    lease_rate_ngn double precision not null default 0 check (lease_rate_ngn >= 0),
    lease_period text not null default 'DAY' check (lease_period in ('HOUR', 'DAY', 'WEEK', 'MONTH')),
    sale_price_ngn double precision not null default 0 check (sale_price_ngn >= 0),
    deposit_ngn double precision not null default 0 check (deposit_ngn >= 0),
    quantity_available integer not null default 1 check (quantity_available >= 0),
    is_available boolean not null default true,
    is_negotiable boolean not null default false,
    description text not null default '',
    location_state text not null default '',
    location_lga text not null default '',
    location_area text not null default '',
    contact_phone text not null default '',
    image_url text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

alter table public.tool_listings add column if not exists image_url text not null default '';

create index if not exists idx_tool_listings_owner on public.tool_listings (owner_user_id, updated_at desc);
create index if not exists idx_tool_listings_public_filter on public.tool_listings (is_available, listing_type, location_state, location_lga);
create index if not exists idx_tool_listings_category on public.tool_listings (category, is_available);

alter table public.tool_listings enable row level security;
revoke all on public.tool_listings from anon, authenticated;

-- 21a. List my own tool listings (authenticated Artisan/Engineer/Admin session)
drop function if exists public.list_my_tool_listings(uuid, text);
create or replace function public.list_my_tool_listings(
    p_user_id uuid,
    p_session_token text
)
returns table (
    listing_uid text,
    owner_user_id uuid,
    tool_name text,
    category text,
    listing_type text,
    tool_condition text,
    lease_rate_ngn double precision,
    lease_period text,
    sale_price_ngn double precision,
    deposit_ngn double precision,
    quantity_available integer,
    is_available boolean,
    is_negotiable boolean,
    description text,
    location_state text,
    location_lga text,
    location_area text,
    contact_phone text,
    created_at timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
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

    return query
    select t.listing_uid, t.owner_user_id, t.tool_name, t.category,
           t.listing_type, t.tool_condition, t.lease_rate_ngn, t.lease_period,
           t.sale_price_ngn, t.deposit_ngn, t.quantity_available, t.is_available,
           t.is_negotiable, t.description, t.location_state, t.location_lga,
           t.location_area, t.contact_phone, t.created_at, t.updated_at
    from public.tool_listings t
    where t.owner_user_id = p_user_id
    order by t.updated_at desc, t.tool_name asc;
end;
$$;

-- 21b. Create or update a peer-to-peer tool listing (Artisan / Site Engineer / Admin only)
drop function if exists public.upsert_tool_listing(uuid, text, text, text, text, text, text, double precision, text, double precision, double precision, integer, boolean, boolean, text, text, text, text, text);
create or replace function public.upsert_tool_listing(
    p_user_id uuid,
    p_session_token text,
    p_listing_uid text,
    p_tool_name text,
    p_category text default 'Tools & Hardware',
    p_listing_type text default 'LEASE',
    p_tool_condition text default 'GOOD',
    p_lease_rate_ngn double precision default 0,
    p_lease_period text default 'DAY',
    p_sale_price_ngn double precision default 0,
    p_deposit_ngn double precision default 0,
    p_quantity_available integer default 1,
    p_is_available boolean default true,
    p_is_negotiable boolean default false,
    p_description text default '',
    p_location_state text default '',
    p_location_lga text default '',
    p_location_area text default '',
    p_contact_phone text default ''
)
returns table (
    listing_uid text,
    owner_user_id uuid,
    tool_name text,
    category text,
    listing_type text,
    tool_condition text,
    lease_rate_ngn double precision,
    lease_period text,
    sale_price_ngn double precision,
    deposit_ngn double precision,
    quantity_available integer,
    is_available boolean,
    is_negotiable boolean,
    description text,
    location_state text,
    location_lga text,
    location_area text,
    contact_phone text,
    created_at timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_has_devices boolean := false;
    v_authorized boolean := false;
    v_role text := '';
    v_plan_tier text := 'FREE';
    v_sub_start timestamptz := now();
    v_sub_end timestamptz := now();
    v_uid text;
    v_name text;
    v_type text;
    v_cond text;
    v_period text;
begin
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;

    if v_has_devices then
        select a.role, upper(coalesce(a.plan_tier, 'FREE')), a.subscription_start, a.subscription_end
        into v_role, v_plan_tier, v_sub_start, v_sub_end
        from public.artisan_accounts a
        join public.subscriber_devices sd on sd.user_id = a.id
        where a.id = p_user_id
          and a.is_active = true
          and sd.session_token = p_session_token
          and sd.is_revoked = false
        limit 1;
        v_authorized := v_role is not null;
    else
        select a.role, upper(coalesce(a.plan_tier, 'FREE')), a.subscription_start, a.subscription_end
        into v_role, v_plan_tier, v_sub_start, v_sub_end
        from public.artisan_accounts a
        where a.id = p_user_id
          and a.session_token = p_session_token
          and a.is_active = true
        limit 1;
        v_authorized := v_role is not null;
    end if;

    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;
    if upper(coalesce(v_role, '')) not in ('ARTISAN', 'SITE_ENGINEER', 'ADMIN') then
        raise exception 'Only Artisans and Site Engineers can publish peer-to-peer tool listings.';
    end if;
    if upper(coalesce(v_role, '')) <> 'ADMIN'
       and v_plan_tier not in ('PAID', 'PREMIUM')
       and (v_sub_start is null or now() > (v_sub_start + interval '30 days')) then
        raise exception 'Upgrade to Pro to list your own tools/materials for lease after your 1-month free trial.';
    end if;

    v_uid := trim(coalesce(p_listing_uid, ''));
    if v_uid = '' then
        v_uid := gen_random_uuid()::text;
    end if;
    v_name := trim(coalesce(p_tool_name, ''));
    if v_name = '' then
        raise exception 'Tool name is required.';
    end if;

    v_type := upper(trim(coalesce(p_listing_type, 'LEASE')));
    if v_type not in ('LEASE', 'SALE', 'LEASE_OR_SALE') then
        v_type := 'LEASE';
    end if;

    v_cond := upper(trim(coalesce(p_tool_condition, 'GOOD')));
    if v_cond not in ('NEW', 'LIKE_NEW', 'GOOD', 'FAIR') then
        v_cond := 'GOOD';
    end if;

    v_period := upper(trim(coalesce(p_lease_period, 'DAY')));
    if v_period not in ('HOUR', 'DAY', 'WEEK', 'MONTH') then
        v_period := 'DAY';
    end if;

    insert into public.tool_listings as t (
        listing_uid, owner_user_id, tool_name, category, listing_type, tool_condition,
        lease_rate_ngn, lease_period, sale_price_ngn, deposit_ngn, quantity_available,
        is_available, is_negotiable, description, location_state, location_lga,
        location_area, contact_phone, created_at, updated_at
    )
    values (
        v_uid, p_user_id, v_name,
        coalesce(nullif(trim(p_category), ''), 'Tools & Hardware'),
        v_type, v_cond,
        greatest(0, coalesce(p_lease_rate_ngn, 0)),
        v_period,
        greatest(0, coalesce(p_sale_price_ngn, 0)),
        greatest(0, coalesce(p_deposit_ngn, 0)),
        greatest(0, coalesce(p_quantity_available, 1)),
        coalesce(p_is_available, true),
        coalesce(p_is_negotiable, false),
        trim(coalesce(p_description, '')),
        trim(coalesce(p_location_state, '')),
        trim(coalesce(p_location_lga, '')),
        trim(coalesce(p_location_area, '')),
        trim(coalesce(p_contact_phone, '')),
        now(), now()
    )
    on conflict (listing_uid) do update
    set tool_name = excluded.tool_name,
        category = excluded.category,
        listing_type = excluded.listing_type,
        tool_condition = excluded.tool_condition,
        lease_rate_ngn = excluded.lease_rate_ngn,
        lease_period = excluded.lease_period,
        sale_price_ngn = excluded.sale_price_ngn,
        deposit_ngn = excluded.deposit_ngn,
        quantity_available = excluded.quantity_available,
        is_available = excluded.is_available,
        is_negotiable = excluded.is_negotiable,
        description = excluded.description,
        location_state = excluded.location_state,
        location_lga = excluded.location_lga,
        location_area = excluded.location_area,
        contact_phone = excluded.contact_phone,
        updated_at = now()
    where t.owner_user_id = p_user_id;

    return query
    select t.listing_uid, t.owner_user_id, t.tool_name, t.category,
           t.listing_type, t.tool_condition, t.lease_rate_ngn, t.lease_period,
           t.sale_price_ngn, t.deposit_ngn, t.quantity_available, t.is_available,
           t.is_negotiable, t.description, t.location_state, t.location_lga,
           t.location_area, t.contact_phone, t.created_at, t.updated_at
    from public.tool_listings t
    where t.listing_uid = v_uid
      and t.owner_user_id = p_user_id;
end;
$$;

-- 21c. Delete my own tool listing
drop function if exists public.delete_tool_listing(uuid, text, text);
create or replace function public.delete_tool_listing(
    p_user_id uuid,
    p_session_token text,
    p_listing_uid text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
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

    delete from public.tool_listings
    where listing_uid = trim(coalesce(p_listing_uid, ''))
      and owner_user_id = p_user_id;

    return true;
end;
$$;

-- 21d. Public Browse Peer-to-Peer Tool Listings (no sensitive fields exposed)
drop function if exists public.public_browse_tool_listings(text, text, text, text, boolean, text);
create or replace function public.public_browse_tool_listings(
    p_listing_type text default null,
    p_category text default null,
    p_state text default null,
    p_lga text default null,
    p_available_only boolean default true,
    p_search text default null
)
returns table (
    listing_uid text,
    owner_user_id uuid,
    owner_business_name text,
    owner_full_name text,
    owner_role text,
    owner_phone text,
    owner_email text,
    owner_market_or_plaza text,
    owner_latitude double precision,
    owner_longitude double precision,
    tool_name text,
    category text,
    listing_type text,
    tool_condition text,
    lease_rate_ngn double precision,
    lease_period text,
    sale_price_ngn double precision,
    deposit_ngn double precision,
    quantity_available integer,
    is_available boolean,
    is_negotiable boolean,
    description text,
    location_state text,
    location_lga text,
    location_area text,
    contact_phone text,
    plan_tier text,
    owner_logo_url text,
    image_url text,
    owner_whatsapp text,
    updated_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    select t.listing_uid,
           t.owner_user_id,
           a.business_name as owner_business_name,
           a.full_name as owner_full_name,
           a.role as owner_role,
           coalesce(nullif(trim(t.contact_phone), ''), a.business_phone) as owner_phone,
           a.contact_email as owner_email,
           a.market_or_plaza as owner_market_or_plaza,
           a.latitude as owner_latitude,
           a.longitude as owner_longitude,
           t.tool_name,
           t.category,
           t.listing_type,
           t.tool_condition,
           t.lease_rate_ngn,
           t.lease_period,
           t.sale_price_ngn,
           t.deposit_ngn,
           t.quantity_available,
           t.is_available,
           t.is_negotiable,
           t.description,
           coalesce(nullif(trim(t.location_state), ''), a.state) as location_state,
           coalesce(nullif(trim(t.location_lga), ''), a.lga) as location_lga,
           coalesce(nullif(trim(t.location_area), ''), a.market_or_plaza) as location_area,
           coalesce(nullif(trim(t.contact_phone), ''), a.business_phone) as contact_phone,
           coalesce(a.plan_tier, 'FREE') as plan_tier,
           coalesce(a.logo_url, '') as owner_logo_url,
           coalesce(t.image_url, '') as image_url,
           coalesce(nullif(trim(a.whatsapp_number), ''), coalesce(nullif(trim(t.contact_phone), ''), a.business_phone)) as owner_whatsapp,
           t.updated_at
    from public.tool_listings t
    join public.artisan_accounts a on a.id = t.owner_user_id
    where a.is_active = true
      and a.subscription_end > now()
      and (not coalesce(p_available_only, true) or (t.is_available = true and t.quantity_available > 0))
      and (
          p_listing_type is null or trim(p_listing_type) = '' or upper(trim(p_listing_type)) = 'ALL'
          or t.listing_type = upper(trim(p_listing_type))
          or t.listing_type = 'LEASE_OR_SALE'
      )
      and (p_category is null or trim(p_category) = '' or lower(t.category) = lower(trim(p_category)))
      and (
          p_state is null or trim(p_state) = ''
          or lower(coalesce(nullif(trim(t.location_state), ''), a.state)) = lower(trim(p_state))
      )
      and (
          p_lga is null or trim(p_lga) = ''
          or lower(coalesce(nullif(trim(t.location_lga), ''), a.lga)) = lower(trim(p_lga))
      )
      and (
          p_search is null or trim(p_search) = ''
          or t.tool_name ilike '%' || trim(p_search) || '%'
          or t.category ilike '%' || trim(p_search) || '%'
          or t.description ilike '%' || trim(p_search) || '%'
          or t.location_area ilike '%' || trim(p_search) || '%'
          or a.business_name ilike '%' || trim(p_search) || '%'
          or a.full_name ilike '%' || trim(p_search) || '%'
      )
    order by
        case upper(coalesce(a.plan_tier, 'FREE'))
            when 'PREMIUM' then 0
            when 'PAID' then 1
            else 2
        end asc,
        (t.is_available and t.quantity_available > 0) desc,
        t.updated_at desc,
        t.tool_name asc;
$$;

grant execute on function public.list_my_tool_listings(uuid, text) to anon, authenticated;
grant execute on function public.upsert_tool_listing(uuid, text, text, text, text, text, text, double precision, text, double precision, double precision, integer, boolean, boolean, text, text, text, text, text) to anon, authenticated;
grant execute on function public.delete_tool_listing(uuid, text, text) to anon, authenticated;
grant execute on function public.public_browse_tool_listings(text, text, text, text, boolean, text) to anon, authenticated;

-- ============================================================================
-- 22. SITESABI: PLAN TIERS, DUAL STORAGE (R2 + CLOUDINARY ADVERTS) & TARGETED ADVERTS
-- ============================================================================
create table if not exists public.advert_subscriptions (
    advert_uid text primary key,
    owner_user_id uuid references public.artisan_accounts(id) on delete set null,
    business_name text not null,
    title text not null,
    subtitle text not null default '',
    placement text not null default 'ALL' check (placement in ('ALL', 'HOME_HERO', 'SERVICE_PLACE', 'MATERIALS_PLACE', 'TOOL_MARKET')),
    ad_tier text not null default 'ALL_USERS' check (ad_tier in ('VERTICAL_GUEST', 'TARGETED_LOCAL', 'ALL_USERS')),
    target_audience text not null default 'ALL' check (target_audience in ('ALL', 'UNREGISTERED', 'ARTISAN', 'SITE_ENGINEER', 'SELLER', 'CLIENT')),
    target_vertical text not null default '',
    target_state text not null default '',
    target_lga text not null default '',
    target_place text not null default '',
    banner_image_url text not null default '',
    target_url text not null default '',
    contact_phone text not null default '',
    contact_whatsapp text not null default '',
    plan_price_ngn double precision not null default 0 check (plan_price_ngn >= 0),
    start_at timestamptz not null default now(),
    end_at timestamptz not null default (now() + interval '30 days'),
    priority integer not null default 0,
    is_active boolean not null default true,
    notes text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Safe idempotent upgrades for tiered & targeted adverts + WhatsApp
alter table public.advert_subscriptions add column if not exists ad_tier text not null default 'ALL_USERS';
alter table public.advert_subscriptions add column if not exists target_audience text not null default 'ALL';
alter table public.advert_subscriptions add column if not exists target_vertical text not null default '';
alter table public.advert_subscriptions add column if not exists target_state text not null default '';
alter table public.advert_subscriptions add column if not exists target_lga text not null default '';
alter table public.advert_subscriptions add column if not exists target_place text not null default '';
alter table public.advert_subscriptions add column if not exists contact_whatsapp text not null default '';
alter table public.advert_subscriptions drop constraint if exists advert_subscriptions_ad_tier_check;
alter table public.advert_subscriptions add constraint advert_subscriptions_ad_tier_check check (ad_tier in ('VERTICAL_GUEST', 'TARGETED_LOCAL', 'ALL_USERS'));
alter table public.advert_subscriptions drop constraint if exists advert_subscriptions_target_audience_check;
alter table public.advert_subscriptions add constraint advert_subscriptions_target_audience_check check (target_audience in ('ALL', 'UNREGISTERED', 'ARTISAN', 'SITE_ENGINEER', 'SELLER', 'CLIENT'));

create index if not exists idx_advert_subscriptions_active on public.advert_subscriptions (is_active, placement, ad_tier, start_at, end_at, priority desc);

alter table public.advert_subscriptions enable row level security;
revoke all on public.advert_subscriptions from anon, authenticated;

-- 22a. Admin: Set user subscription tier (FREE, PAID, PREMIUM)
drop function if exists public.admin_set_user_plan_tier(uuid, text, uuid, text);
create or replace function public.admin_set_user_plan_tier(
    p_admin_id uuid,
    p_session_token text,
    p_target_user_id uuid,
    p_plan_tier text
)
returns text
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_tier text := upper(trim(coalesce(p_plan_tier, 'FREE')));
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
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: Admin access required.';
    end if;

    if v_tier not in ('FREE', 'PAID', 'PREMIUM') then
        raise exception 'Invalid plan tier. Choose FREE, PAID, or PREMIUM.';
    end if;

    update public.artisan_accounts
    set plan_tier = v_tier,
        updated_at = now()
    where id = p_target_user_id;

    return v_tier;
end;
$$;

-- 22a-ii. Authenticated user: Update WhatsApp contact number (used for all WhatsApp/Call actions)
drop function if exists public.update_my_whatsapp_number(uuid, text, text);
create or replace function public.update_my_whatsapp_number(
    p_user_id uuid,
    p_session_token text,
    p_whatsapp_number text
)
returns text
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_wa text := trim(coalesce(p_whatsapp_number, ''));
begin
    if not exists(
        select 1 from public.artisan_accounts a
        where a.id = p_user_id
          and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized session.';
    end if;

    update public.artisan_accounts
    set whatsapp_number = left(v_wa, 32),
        updated_at = now()
    where id = p_user_id;

    return left(v_wa, 32);
end;
$$;

-- 22b. Authenticated user: Update business/shop logo URL (Cloudflare R2 — SUBSCRIPTION LOCKED)
drop function if exists public.update_my_logo(uuid, text, text);
create or replace function public.update_my_logo(
    p_user_id uuid,
    p_session_token text,
    p_logo_url text
)
returns text
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_url text := trim(coalesce(p_logo_url, ''));
    v_authorized boolean := false;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;

    v_authorized := (
        v_user.session_token = p_session_token
        or exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        )
    );
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    if v_url <> '' and v_url !~* '^https?://' then
        raise exception 'Logo URL must start with https:// or http://';
    end if;

    if v_url <> '' and v_user.role <> 'ADMIN' then
        if v_user.subscription_end <= now() then
            raise exception 'Subscription expired. Renew your plan to upload shop or profile images.';
        end if;
        if v_user.role = 'SELLER' and upper(coalesce(v_user.plan_tier, 'FREE')) not in ('PAID', 'PREMIUM') then
            raise exception 'Upgrade to Featured Shop to upload shop or logo images.';
        end if;
        if v_user.role in ('ARTISAN', 'SITE_ENGINEER')
           and upper(coalesce(v_user.plan_tier, 'FREE')) not in ('PAID', 'PREMIUM')
           and (v_user.subscription_start is null or now() > (v_user.subscription_start + interval '30 days')) then
            raise exception 'Upgrade to Pro to edit your display picture or logo after the 1-month (30-day) trial.';
        end if;
    end if;

    update public.artisan_accounts
    set logo_url = v_url,
        updated_at = now()
    where id = p_user_id;

    return v_url;
end;
$$;

-- 22c. Seller: Update product image URL (Cloudflare R2 — SUBSCRIPTION LOCKED for Featured Shop)
drop function if exists public.update_seller_product_image(uuid, text, text, text);
create or replace function public.update_seller_product_image(
    p_user_id uuid,
    p_session_token text,
    p_product_uid text,
    p_image_url text
)
returns text
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_url text := trim(coalesce(p_image_url, ''));
    v_authorized boolean := false;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;

    v_authorized := (
        v_user.session_token = p_session_token
        or exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        )
    );
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    if v_url <> '' and v_url !~* '^https?://' then
        raise exception 'Product image URL must start with https:// or http://';
    end if;

    if v_url <> '' and v_user.role <> 'ADMIN' then
        if v_user.subscription_end <= now() then
            raise exception 'Subscription expired. Renew your plan to upload product images.';
        end if;
        if upper(coalesce(v_user.plan_tier, 'FREE')) not in ('PAID', 'PREMIUM') then
            raise exception 'Upgrade to Featured Shop to upload product photos.';
        end if;
    end if;

    update public.seller_products
    set image_url = v_url,
        updated_at = now()
    where product_uid = trim(coalesce(p_product_uid, ''))
      and seller_user_id = p_user_id;

    return v_url;
end;
$$;

-- 22d. Artisan/Engineer: Update tool listing photo URL (Cloudflare R2 — SUBSCRIPTION LOCKED)
drop function if exists public.update_tool_listing_image(uuid, text, text, text);
create or replace function public.update_tool_listing_image(
    p_user_id uuid,
    p_session_token text,
    p_listing_uid text,
    p_image_url text
)
returns text
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_url text := trim(coalesce(p_image_url, ''));
    v_authorized boolean := false;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;

    v_authorized := (
        v_user.session_token = p_session_token
        or exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        )
    );
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    if v_url <> '' and v_url !~* '^https?://' then
        raise exception 'Tool image URL must start with https:// or http://';
    end if;

    if v_url <> '' and v_user.role <> 'ADMIN' then
        if v_user.subscription_end <= now() then
            raise exception 'Subscription expired. Renew your plan to upload tool photos.';
        end if;
        if upper(coalesce(v_user.plan_tier, 'FREE')) not in ('PAID', 'PREMIUM')
           and (v_user.subscription_start is null or now() > (v_user.subscription_start + interval '30 days')) then
            raise exception 'Upgrade to Pro to upload tool listing photos after the 1-month (30-day) trial.';
        end if;
    end if;

    update public.tool_listings
    set image_url = v_url,
        updated_at = now()
    where listing_uid = trim(coalesce(p_listing_uid, ''))
      and owner_user_id = p_user_id;

    return v_url;
end;
$$;

-- 22e. Admin: List all advert subscriptions (with tier & audience targeting)
drop function if exists public.admin_list_adverts(uuid, text);
create or replace function public.admin_list_adverts(
    p_admin_id uuid,
    p_session_token text
)
returns table (
    advert_uid text,
    owner_user_id uuid,
    business_name text,
    title text,
    subtitle text,
    placement text,
    ad_tier text,
    target_audience text,
    target_vertical text,
    target_state text,
    target_lga text,
    target_place text,
    banner_image_url text,
    target_url text,
    contact_phone text,
    contact_whatsapp text,
    plan_price_ngn double precision,
    start_at timestamptz,
    end_at timestamptz,
    priority integer,
    is_active boolean,
    notes text,
    created_at timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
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
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: Admin access required.';
    end if;

    return query
    select ad.advert_uid, ad.owner_user_id, ad.business_name, ad.title, ad.subtitle,
           ad.placement, coalesce(ad.ad_tier, 'ALL_USERS'), coalesce(ad.target_audience, 'ALL'),
           coalesce(ad.target_vertical, ''), coalesce(ad.target_state, ''),
           coalesce(ad.target_lga, ''), coalesce(ad.target_place, ''),
           ad.banner_image_url, ad.target_url, ad.contact_phone,
           coalesce(nullif(trim(ad.contact_whatsapp), ''), coalesce(ad.contact_phone, '')),
           ad.plan_price_ngn, ad.start_at, ad.end_at, ad.priority, ad.is_active,
           ad.notes, ad.created_at, ad.updated_at
    from public.advert_subscriptions ad
    order by ad.is_active desc, ad.priority desc, ad.updated_at desc;
end;
$$;

-- 22f. Admin: Create or update a tiered & targeted advert subscription
drop function if exists public.admin_upsert_advert(uuid, text, text, uuid, text, text, text, text, text, text, text, double precision, text, text, integer, boolean, text);
drop function if exists public.admin_upsert_advert(uuid, text, text, uuid, text, text, text, text, text, text, text, double precision, text, text, integer, boolean, text, text, text, text, text, text, text, text);
create or replace function public.admin_upsert_advert(
    p_admin_id uuid,
    p_session_token text,
    p_advert_uid text,
    p_owner_user_id uuid default null,
    p_business_name text default '',
    p_title text default '',
    p_subtitle text default '',
    p_placement text default 'ALL',
    p_banner_image_url text default '',
    p_target_url text default '',
    p_contact_phone text default '',
    p_plan_price_ngn double precision default 0,
    p_start_iso text default null,
    p_end_iso text default null,
    p_priority integer default 0,
    p_is_active boolean default true,
    p_notes text default '',
    p_ad_tier text default 'ALL_USERS',
    p_target_audience text default 'ALL',
    p_target_vertical text default '',
    p_target_state text default '',
    p_target_lga text default '',
    p_target_place text default '',
    p_contact_whatsapp text default ''
)
returns table (
    advert_uid text,
    owner_user_id uuid,
    business_name text,
    title text,
    subtitle text,
    placement text,
    ad_tier text,
    target_audience text,
    target_vertical text,
    target_state text,
    target_lga text,
    target_place text,
    banner_image_url text,
    target_url text,
    contact_phone text,
    contact_whatsapp text,
    plan_price_ngn double precision,
    start_at timestamptz,
    end_at timestamptz,
    priority integer,
    is_active boolean,
    notes text,
    created_at timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_uid text := coalesce(nullif(trim(p_advert_uid), ''), gen_random_uuid()::text);
    v_place text := upper(trim(coalesce(p_placement, 'ALL')));
    v_tier text := upper(trim(coalesce(p_ad_tier, 'ALL_USERS')));
    v_audience text := upper(trim(coalesce(p_target_audience, 'ALL')));
    v_start timestamptz := coalesce(nullif(trim(p_start_iso), '')::timestamptz, now());
    v_end timestamptz := coalesce(nullif(trim(p_end_iso), '')::timestamptz, now() + interval '30 days');
    v_banner text := trim(coalesce(p_banner_image_url, ''));
    v_target text := trim(coalesce(p_target_url, ''));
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
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: Admin access required.';
    end if;

    if trim(coalesce(p_business_name, '')) = '' or trim(coalesce(p_title, '')) = '' then
        raise exception 'Business name and advert title are required.';
    end if;

    if v_place not in ('ALL', 'HOME_HERO', 'SERVICE_PLACE', 'MATERIALS_PLACE', 'TOOL_MARKET') then
        v_place := 'ALL';
    end if;
    if v_tier not in ('VERTICAL_GUEST', 'TARGETED_LOCAL', 'ALL_USERS') then
        v_tier := 'ALL_USERS';
    end if;
    if v_audience not in ('ALL', 'UNREGISTERED', 'ARTISAN', 'SITE_ENGINEER', 'SELLER', 'CLIENT') then
        v_audience := 'ALL';
    end if;
    if v_tier = 'VERTICAL_GUEST' then
        v_audience := 'UNREGISTERED';
    end if;

    if v_banner <> '' and v_banner !~* '^https?://' then
        raise exception 'Banner image URL must start with https:// or http://';
    end if;
    if v_target <> '' and v_target !~* '^https?://' then
        raise exception 'Target URL must start with https:// or http://';
    end if;

    insert into public.advert_subscriptions as ad (
        advert_uid, owner_user_id, business_name, title, subtitle, placement,
        ad_tier, target_audience, target_vertical, target_state, target_lga, target_place,
        banner_image_url, target_url, contact_phone, contact_whatsapp, plan_price_ngn,
        start_at, end_at, priority, is_active, notes, created_at, updated_at
    )
    values (
        v_uid, p_owner_user_id, trim(p_business_name), trim(p_title), trim(coalesce(p_subtitle, '')),
        v_place, v_tier, v_audience,
        trim(coalesce(p_target_vertical, '')),
        trim(coalesce(p_target_state, '')),
        trim(coalesce(p_target_lga, '')),
        trim(coalesce(p_target_place, '')),
        v_banner, v_target, trim(coalesce(p_contact_phone, '')),
        coalesce(nullif(trim(p_contact_whatsapp), ''), trim(coalesce(p_contact_phone, ''))),
        greatest(0, coalesce(p_plan_price_ngn, 0)),
        v_start, v_end, coalesce(p_priority, 0), coalesce(p_is_active, true),
        trim(coalesce(p_notes, '')), now(), now()
    )
    on conflict (advert_uid) do update
    set owner_user_id = excluded.owner_user_id,
        business_name = excluded.business_name,
        title = excluded.title,
        subtitle = excluded.subtitle,
        placement = excluded.placement,
        ad_tier = excluded.ad_tier,
        target_audience = excluded.target_audience,
        target_vertical = excluded.target_vertical,
        target_state = excluded.target_state,
        target_lga = excluded.target_lga,
        target_place = excluded.target_place,
        banner_image_url = excluded.banner_image_url,
        target_url = excluded.target_url,
        contact_phone = excluded.contact_phone,
        contact_whatsapp = excluded.contact_whatsapp,
        plan_price_ngn = excluded.plan_price_ngn,
        start_at = excluded.start_at,
        end_at = excluded.end_at,
        priority = excluded.priority,
        is_active = excluded.is_active,
        notes = excluded.notes,
        updated_at = now();

    return query
    select ad.advert_uid, ad.owner_user_id, ad.business_name, ad.title, ad.subtitle,
           ad.placement, coalesce(ad.ad_tier, 'ALL_USERS'), coalesce(ad.target_audience, 'ALL'),
           coalesce(ad.target_vertical, ''), coalesce(ad.target_state, ''),
           coalesce(ad.target_lga, ''), coalesce(ad.target_place, ''),
           ad.banner_image_url, ad.target_url, ad.contact_phone,
           coalesce(nullif(trim(ad.contact_whatsapp), ''), coalesce(ad.contact_phone, '')),
           ad.plan_price_ngn, ad.start_at, ad.end_at, ad.priority, ad.is_active,
           ad.notes, ad.created_at, ad.updated_at
    from public.advert_subscriptions ad
    where ad.advert_uid = v_uid;
end;
$$;

-- 22g. Admin: Delete an advert subscription
drop function if exists public.admin_delete_advert(uuid, text, text);
create or replace function public.admin_delete_advert(
    p_admin_id uuid,
    p_session_token text,
    p_advert_uid text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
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
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) then
        raise exception 'Unauthorized: Admin access required.';
    end if;

    delete from public.advert_subscriptions
    where advert_uid = trim(coalesce(p_advert_uid, ''));

    return true;
end;
$$;

-- 22h. Public: List active, non-expired adverts filtered by placement, tier, audience, vertical & location
drop function if exists public.public_list_active_adverts(text);
drop function if exists public.public_list_active_adverts(text, boolean, text, text, text, text, text);
create or replace function public.public_list_active_adverts(
    p_placement text default null,
    p_is_registered boolean default false,
    p_viewer_role text default null,
    p_vertical text default null,
    p_state text default null,
    p_lga text default null,
    p_place text default null
)
returns table (
    advert_uid text,
    business_name text,
    title text,
    subtitle text,
    placement text,
    ad_tier text,
    target_audience text,
    target_vertical text,
    target_state text,
    target_lga text,
    target_place text,
    banner_image_url text,
    target_url text,
    contact_phone text,
    contact_whatsapp text,
    priority integer,
    end_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    select ad.advert_uid, ad.business_name, ad.title, ad.subtitle, ad.placement,
           coalesce(ad.ad_tier, 'ALL_USERS') as ad_tier,
           coalesce(ad.target_audience, 'ALL') as target_audience,
           coalesce(ad.target_vertical, '') as target_vertical,
           coalesce(ad.target_state, '') as target_state,
           coalesce(ad.target_lga, '') as target_lga,
           coalesce(ad.target_place, '') as target_place,
           ad.banner_image_url, ad.target_url, ad.contact_phone,
           coalesce(nullif(trim(ad.contact_whatsapp), ''), coalesce(ad.contact_phone, '')) as contact_whatsapp,
           ad.priority, ad.end_at
    from public.advert_subscriptions ad
    where ad.is_active = true
      and ad.start_at <= now()
      and ad.end_at > now()
      and (
          p_placement is null or trim(p_placement) = '' or upper(trim(p_placement)) = 'ALL'
          or ad.placement = 'ALL'
          or ad.placement = upper(trim(p_placement))
      )
      -- Audience / registration tier check
      and (
          ad.ad_tier = 'ALL_USERS' and ad.target_audience = 'ALL'
          or (ad.target_audience = 'UNREGISTERED' and not coalesce(p_is_registered, false))
          or (ad.target_audience = 'CLIENT' and (not coalesce(p_is_registered, false) or upper(coalesce(p_viewer_role, '')) = 'CLIENT'))
          or (ad.target_audience in ('ARTISAN', 'SITE_ENGINEER', 'SELLER') and upper(coalesce(p_viewer_role, '')) = ad.target_audience)
          or (ad.target_audience = 'ALL' and ad.ad_tier <> 'VERTICAL_GUEST')
          or (ad.ad_tier = 'VERTICAL_GUEST' and not coalesce(p_is_registered, false))
      )
      -- Vertical check (blank = all verticals)
      and (
          coalesce(trim(ad.target_vertical), '') = ''
          or upper(trim(ad.target_vertical)) = 'ALL'
          or p_vertical is null or trim(p_vertical) = ''
          or lower(trim(ad.target_vertical)) = lower(trim(p_vertical))
      )
      -- State / LGA / Place location check (blank = nationwide)
      and (
          coalesce(trim(ad.target_state), '') = ''
          or (p_state is not null and trim(p_state) <> '' and lower(trim(ad.target_state)) = lower(trim(p_state)))
      )
      and (
          coalesce(trim(ad.target_lga), '') = ''
          or (p_lga is not null and trim(p_lga) <> '' and lower(trim(ad.target_lga)) = lower(trim(p_lga)))
      )
      and (
          coalesce(trim(ad.target_place), '') = ''
          or (p_place is not null and trim(p_place) <> '' and lower(trim(p_place)) like '%' || lower(trim(ad.target_place)) || '%')
      )
    order by
        case coalesce(ad.ad_tier, 'ALL_USERS')
            when 'ALL_USERS' then 0
            when 'TARGETED_LOCAL' then 1
            else 2
        end asc,
        ad.priority desc,
        ad.updated_at desc;
$$;

grant execute on function public.admin_set_user_plan_tier(uuid, text, uuid, text) to anon, authenticated;
grant execute on function public.update_my_whatsapp_number(uuid, text, text) to anon, authenticated;
grant execute on function public.update_my_logo(uuid, text, text) to anon, authenticated;
grant execute on function public.update_seller_product_image(uuid, text, text, text) to anon, authenticated;
grant execute on function public.update_tool_listing_image(uuid, text, text, text) to anon, authenticated;
grant execute on function public.admin_list_adverts(uuid, text) to anon, authenticated;
grant execute on function public.admin_upsert_advert(uuid, text, text, uuid, text, text, text, text, text, text, text, double precision, text, text, integer, boolean, text, text, text, text, text, text, text, text) to anon, authenticated;
grant execute on function public.admin_delete_advert(uuid, text, text) to anon, authenticated;
grant execute on function public.public_list_active_adverts(text, boolean, text, text, text, text, text) to anon, authenticated;

-- ============================================================================
-- 23. SITESABI: ROLE-BASED PLANS (PRO & FEATURED SHOP) — NO INSTANT REPLIES
--     All direct communication happens via WhatsApp or Phone Call ONLY.
--     - Artisans & Site Engineers:
--         FREE (after 1-month / 30-day trial): Public profile, browse prices, 2 active quotes/mo,
--           browse/rent tools, NO custom R2 image uploads after trial
--         PAID (Pro) / PREMIUM (Pro Top): Verified Pro badge, price-change alerts, unlimited quotes
--           + custom logo/PDF export, priority search placement, list tools for lease, R2 image uploads
--     - Building-Material Shop Owners (Sellers):
--         FREE (Forever): Map pin & shop profile, unlimited live manual price updates, reviews,
--           standard search, NO R2 shop/product image uploads
--         PAID (Featured Shop) / PREMIUM (Featured Top): Highlighted map pin, bulk CSV price import,
--           pinned top search priority, Flash Deals promotions, R2 shop/product image uploads
-- ============================================================================

-- 23a. Remove legacy instant/direct reply RPC & columns (WhatsApp & Call ONLY)
drop function if exists public.reply_to_directory_rating(uuid, text, uuid, text);
alter table if exists public.directory_ratings
    drop column if exists reply_text,
    drop column if exists reply_by_user_id,
    drop column if exists replied_at;

-- Recreate list_directory_ratings WITHOUT instant reply fields
drop function if exists public.list_directory_ratings(text, text, integer);
create or replace function public.list_directory_ratings(
    p_target_type text,
    p_target_id text,
    p_limit integer default 30
)
returns table (
    id uuid,
    target_type text,
    target_id text,
    rater_name text,
    rater_role text,
    rater_device_hint text,
    rating integer,
    comment text,
    avg_rating double precision,
    rating_count integer,
    updated_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    with stats as (
        select coalesce(round(avg(dr.rating)::numeric, 2)::double precision, 0.0) as avg_rating,
               count(*)::integer as rating_count
        from public.directory_ratings dr
        where dr.target_type = upper(trim(coalesce(p_target_type, '')))
          and dr.target_id = trim(coalesce(p_target_id, ''))
    )
    select dr.id,
           dr.target_type,
           dr.target_id,
           dr.rater_name,
           dr.rater_role,
           left(dr.rater_device_id, 6) as rater_device_hint,
           dr.rating,
           dr.comment,
           stats.avg_rating,
           stats.rating_count,
           dr.updated_at
    from public.directory_ratings dr
    cross join stats
    where dr.target_type = upper(trim(coalesce(p_target_type, '')))
      and dr.target_id = trim(coalesce(p_target_id, ''))
    order by dr.updated_at desc
    limit greatest(1, least(coalesce(p_limit, 30), 100));
$$;

-- 23c. Material Price Change Events & Pro Price-Change Alerts
create table if not exists public.material_price_change_events (
    id uuid primary key default gen_random_uuid(),
    product_uid text not null,
    seller_user_id uuid not null references public.artisan_accounts(id) on delete cascade,
    seller_business_name text not null default '',
    product_name text not null,
    category text not null default 'General Building Materials',
    state text not null default '',
    lga text not null default '',
    old_price_ngn double precision not null default 0,
    new_price_ngn double precision not null default 0,
    unit_label text not null default 'piece',
    changed_at timestamptz not null default now()
);

create index if not exists idx_price_change_events_lookup
    on public.material_price_change_events (lower(category), lower(state), changed_at desc);

alter table public.material_price_change_events enable row level security;

create table if not exists public.material_price_alerts (
    id uuid primary key default gen_random_uuid(),
    alert_uid text not null unique,
    user_id uuid not null references public.artisan_accounts(id) on delete cascade,
    material_keyword text not null default '',
    category text not null default '',
    state text not null default '',
    lga text not null default '',
    target_max_price_ngn double precision,
    is_active boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_price_alerts_user
    on public.material_price_alerts (user_id, is_active);

alter table public.material_price_alerts enable row level security;

-- Helper: Recreate upsert_my_seller_product to also record price-change events
create or replace function public.upsert_my_seller_product(
    p_user_id uuid,
    p_session_token text,
    p_product_uid text,
    p_name text,
    p_category text default 'General Building Materials',
    p_brand_or_spec text default '',
    p_sku_code text default '',
    p_description text default '',
    p_unit_label text default 'piece',
    p_price_ngn double precision default 0,
    p_stock_quantity integer default 0,
    p_is_available boolean default true,
    p_is_negotiable boolean default false,
    p_min_order_quantity integer default 1
)
returns table (
    product_uid text,
    seller_user_id uuid,
    name text,
    category text,
    brand_or_spec text,
    sku_code text,
    description text,
    unit_label text,
    price_ngn double precision,
    stock_quantity integer,
    is_available boolean,
    is_negotiable boolean,
    min_order_quantity integer,
    created_at timestamptz,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
    v_clean_uid text;
    v_clean_name text;
    v_old_price double precision;
    v_new_price double precision;
    v_cat text;
    v_unit text;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;

    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;
    if v_user.role not in ('SELLER', 'ADMIN') then
        raise exception 'Only Seller accounts can publish shop products.';
    end if;
    if v_user.role <> 'ADMIN' and v_user.subscription_end <= now() then
        raise exception 'Subscription expired. Contact SiteSabi Admin to re-subscribe.';
    end if;

    v_clean_uid := trim(coalesce(p_product_uid, ''));
    v_clean_name := trim(coalesce(p_name, ''));
    if v_clean_uid = '' or v_clean_name = '' then
        raise exception 'Product ID and name are required.';
    end if;

    if exists(
        select 1 from public.seller_products sp
        where sp.product_uid = v_clean_uid and sp.seller_user_id <> p_user_id
    ) then
        raise exception 'Product ID belongs to another seller.';
    end if;

    select sp.price_ngn into v_old_price
    from public.seller_products sp
    where sp.product_uid = v_clean_uid and sp.seller_user_id = p_user_id;

    v_new_price := greatest(0, coalesce(p_price_ngn, 0));
    v_cat := coalesce(nullif(trim(p_category), ''), 'General Building Materials');
    v_unit := coalesce(nullif(trim(p_unit_label), ''), 'piece');

    insert into public.seller_products as sp (
        product_uid, seller_user_id, name, category, brand_or_spec,
        sku_code, description, unit_label, price_ngn, stock_quantity,
        is_available, is_negotiable, min_order_quantity, created_at, updated_at
    )
    values (
        v_clean_uid, p_user_id, v_clean_name, v_cat,
        coalesce(trim(p_brand_or_spec), ''),
        coalesce(trim(p_sku_code), ''),
        coalesce(trim(p_description), ''),
        v_unit, v_new_price,
        greatest(0, coalesce(p_stock_quantity, 0)),
        coalesce(p_is_available, true),
        coalesce(p_is_negotiable, false),
        greatest(1, coalesce(p_min_order_quantity, 1)),
        now(), now()
    )
    on conflict (product_uid) do update
    set name = excluded.name,
        category = excluded.category,
        brand_or_spec = excluded.brand_or_spec,
        sku_code = excluded.sku_code,
        description = excluded.description,
        unit_label = excluded.unit_label,
        price_ngn = excluded.price_ngn,
        stock_quantity = excluded.stock_quantity,
        is_available = excluded.is_available,
        is_negotiable = excluded.is_negotiable,
        min_order_quantity = excluded.min_order_quantity,
        updated_at = now();

    if v_old_price is not null and abs(v_new_price - v_old_price) >= 1 then
        insert into public.material_price_change_events (
            product_uid, seller_user_id, seller_business_name, product_name,
            category, state, lga, old_price_ngn, new_price_ngn, unit_label, changed_at
        )
        values (
            v_clean_uid, p_user_id, coalesce(v_user.business_name, ''), v_clean_name,
            v_cat, coalesce(v_user.state, ''), coalesce(v_user.lga, ''),
            v_old_price, v_new_price, v_unit, now()
        );
    end if;

    return query
    select p.product_uid, p.seller_user_id, p.name, p.category,
           p.brand_or_spec, p.sku_code, p.description, p.unit_label,
           p.price_ngn, p.stock_quantity, p.is_available, p.is_negotiable,
           p.min_order_quantity, p.created_at, p.updated_at
    from public.seller_products p
    where p.product_uid = v_clean_uid and p.seller_user_id = p_user_id;
end;
$$;

-- 23d. Featured Shop / Admin: Bulk CSV/JSON Price Import (up to 200 items)
create or replace function public.bulk_upsert_seller_products(
    p_user_id uuid,
    p_session_token text,
    p_items jsonb
)
returns table (
    imported_count integer,
    updated_count integer,
    price_changes_logged integer
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
    v_item jsonb;
    v_uid text;
    v_name text;
    v_cat text;
    v_unit text;
    v_brand text;
    v_sku text;
    v_price double precision;
    v_qty integer;
    v_avail boolean;
    v_neg boolean;
    v_old_price double precision;
    v_imported integer := 0;
    v_updated integer := 0;
    v_changes integer := 0;
    v_total integer := 0;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;

    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;
    if v_user.role not in ('SELLER', 'ADMIN') then
        raise exception 'Only Seller accounts can bulk import prices.';
    end if;
    if v_user.role <> 'ADMIN' and upper(coalesce(v_user.plan_tier, 'FREE')) not in ('PAID', 'PREMIUM') then
        raise exception 'Upgrade to Featured Shop to use bulk CSV price import.';
    end if;
    if p_items is null or jsonb_typeof(p_items) <> 'array' then
        raise exception 'Items payload must be a JSON array.';
    end if;

    v_total := jsonb_array_length(p_items);
    if v_total > 200 then
        raise exception 'Bulk import supports up to 200 items per batch.';
    end if;

    for v_item in select * from jsonb_array_elements(p_items) loop
        v_name := trim(coalesce(v_item->>'name', ''));
        if v_name = '' then
            continue;
        end if;
        v_uid := trim(coalesce(v_item->>'product_uid', ''));
        v_sku := trim(coalesce(v_item->>'sku_code', ''));
        if v_uid = '' and v_sku <> '' then
            select sp.product_uid into v_uid
            from public.seller_products sp
            where sp.seller_user_id = p_user_id and lower(sp.sku_code) = lower(v_sku)
            limit 1;
        end if;
        if v_uid = '' then
            select sp.product_uid into v_uid
            from public.seller_products sp
            where sp.seller_user_id = p_user_id and lower(sp.name) = lower(v_name)
            limit 1;
        end if;
        if v_uid = '' then
            v_uid := gen_random_uuid()::text;
        end if;

        if exists(
            select 1 from public.seller_products sp
            where sp.product_uid = v_uid and sp.seller_user_id <> p_user_id
        ) then
            continue;
        end if;

        v_cat := coalesce(nullif(trim(v_item->>'category'), ''), 'General Building Materials');
        v_unit := coalesce(nullif(trim(v_item->>'unit_label'), ''), 'piece');
        v_brand := coalesce(trim(v_item->>'brand_or_spec'), '');
        v_price := greatest(0, coalesce(nullif(trim(v_item->>'price_ngn'), '')::double precision, 0));
        v_qty := greatest(0, coalesce(nullif(trim(v_item->>'stock_quantity'), '')::integer, 0));
        v_avail := coalesce(nullif(trim(v_item->>'is_available'), '')::boolean, true);
        v_neg := coalesce(nullif(trim(v_item->>'is_negotiable'), '')::boolean, false);

        v_old_price := null;
        select sp.price_ngn into v_old_price
        from public.seller_products sp
        where sp.product_uid = v_uid and sp.seller_user_id = p_user_id;

        if v_old_price is null then
            insert into public.seller_products (
                product_uid, seller_user_id, name, category, brand_or_spec,
                sku_code, description, unit_label, price_ngn, stock_quantity,
                is_available, is_negotiable, min_order_quantity, created_at, updated_at
            )
            values (
                v_uid, p_user_id, v_name, v_cat, v_brand, v_sku,
                coalesce(trim(v_item->>'description'), ''),
                v_unit, v_price, v_qty, v_avail, v_neg, 1, now(), now()
            );
            v_imported := v_imported + 1;
        else
            update public.seller_products as sp
            set name = v_name,
                category = v_cat,
                brand_or_spec = v_brand,
                sku_code = case when v_sku <> '' then v_sku else sp.sku_code end,
                unit_label = v_unit,
                price_ngn = v_price,
                stock_quantity = v_qty,
                is_available = v_avail,
                is_negotiable = v_neg,
                updated_at = now()
            where sp.product_uid = v_uid and sp.seller_user_id = p_user_id;
            v_updated := v_updated + 1;

            if abs(v_price - v_old_price) >= 1 then
                insert into public.material_price_change_events (
                    product_uid, seller_user_id, seller_business_name, product_name,
                    category, state, lga, old_price_ngn, new_price_ngn, unit_label, changed_at
                )
                values (
                    v_uid, p_user_id, coalesce(v_user.business_name, ''), v_name,
                    v_cat, coalesce(v_user.state, ''), coalesce(v_user.lga, ''),
                    v_old_price, v_price, v_unit, now()
                );
                v_changes := v_changes + 1;
            end if;
        end if;
    end loop;

    return query select v_imported, v_updated, v_changes;
end;
$$;

-- 23e. Pro Artisan/Engineer Price-Change Alerts RPCs
create or replace function public.upsert_price_alert(
    p_user_id uuid,
    p_session_token text,
    p_alert_uid text,
    p_material_keyword text,
    p_category text default '',
    p_state text default '',
    p_lga text default '',
    p_target_max_price_ngn double precision default null,
    p_is_active boolean default true
)
returns table (
    alert_uid text,
    material_keyword text,
    category text,
    state text,
    lga text,
    target_max_price_ngn double precision,
    is_active boolean,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
    v_uid text;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;
    if v_user.role <> 'ADMIN'
       and upper(coalesce(v_user.plan_tier, 'FREE')) not in ('PAID', 'PREMIUM')
       and (v_user.subscription_start is null or now() > (v_user.subscription_start + interval '30 days')) then
        raise exception 'Upgrade to Pro to receive live material price-change alerts.';
    end if;

    v_uid := coalesce(nullif(trim(p_alert_uid), ''), gen_random_uuid()::text);
    if trim(coalesce(p_material_keyword, '')) = '' and trim(coalesce(p_category, '')) = '' then
        raise exception 'Enter a material keyword or category for your alert.';
    end if;

    if exists(select 1 from public.material_price_alerts m where m.alert_uid = v_uid and m.user_id <> p_user_id) then
        raise exception 'Alert ID belongs to another user.';
    end if;

    insert into public.material_price_alerts as m (
        alert_uid, user_id, material_keyword, category, state, lga,
        target_max_price_ngn, is_active, created_at, updated_at
    )
    values (
        v_uid, p_user_id,
        trim(coalesce(p_material_keyword, '')),
        trim(coalesce(p_category, '')),
        trim(coalesce(p_state, '')),
        trim(coalesce(p_lga, '')),
        p_target_max_price_ngn,
        coalesce(p_is_active, true),
        now(), now()
    )
    on conflict (alert_uid) do update
    set material_keyword = excluded.material_keyword,
        category = excluded.category,
        state = excluded.state,
        lga = excluded.lga,
        target_max_price_ngn = excluded.target_max_price_ngn,
        is_active = excluded.is_active,
        updated_at = now();

    return query
    select m.alert_uid, m.material_keyword, m.category, m.state, m.lga,
           m.target_max_price_ngn, m.is_active, m.updated_at
    from public.material_price_alerts m
    where m.alert_uid = v_uid and m.user_id = p_user_id;
end;
$$;

create or replace function public.list_my_price_alerts(
    p_user_id uuid,
    p_session_token text
)
returns table (
    alert_uid text,
    material_keyword text,
    category text,
    state text,
    lga text,
    target_max_price_ngn double precision,
    is_active boolean,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    return query
    select m.alert_uid, m.material_keyword, m.category, m.state, m.lga,
           m.target_max_price_ngn, m.is_active, m.updated_at
    from public.material_price_alerts m
    where m.user_id = p_user_id
    order by m.updated_at desc;
end;
$$;

create or replace function public.delete_price_alert(
    p_user_id uuid,
    p_session_token text,
    p_alert_uid text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    delete from public.material_price_alerts
    where alert_uid = trim(coalesce(p_alert_uid, '')) and user_id = p_user_id;
    return true;
end;
$$;

create or replace function public.list_matching_price_changes(
    p_user_id uuid,
    p_session_token text,
    p_limit integer default 30
)
returns table (
    id uuid,
    product_uid text,
    seller_user_id uuid,
    seller_business_name text,
    product_name text,
    category text,
    state text,
    lga text,
    old_price_ngn double precision,
    new_price_ngn double precision,
    unit_label text,
    changed_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;
    if v_user.role <> 'ADMIN'
       and upper(coalesce(v_user.plan_tier, 'FREE')) not in ('PAID', 'PREMIUM')
       and (v_user.subscription_start is null or now() > (v_user.subscription_start + interval '30 days')) then
        raise exception 'Upgrade to Pro to view live material price-change alerts.';
    end if;

    return query
    select distinct on (ev.id)
           ev.id, ev.product_uid, ev.seller_user_id, ev.seller_business_name,
           ev.product_name, ev.category, ev.state, ev.lga,
           ev.old_price_ngn, ev.new_price_ngn, ev.unit_label, ev.changed_at
    from public.material_price_change_events ev
    join public.material_price_alerts al
      on al.user_id = p_user_id and al.is_active = true
    where (al.material_keyword = '' or ev.product_name ilike '%' || al.material_keyword || '%' or ev.category ilike '%' || al.material_keyword || '%')
      and (al.category = '' or lower(ev.category) = lower(al.category))
      and (al.state = '' or lower(ev.state) = lower(al.state))
      and (al.lga = '' or lower(ev.lga) = lower(al.lga))
      and (al.target_max_price_ngn is null or ev.new_price_ngn <= al.target_max_price_ngn)
    order by ev.id, ev.changed_at desc
    limit greatest(1, least(coalesce(p_limit, 30), 100));
end;
$$;

-- 23f. Featured Shop Flash Deals (cement/rod promos & timed offers)
create table if not exists public.flash_deals (
    id uuid primary key default gen_random_uuid(),
    deal_uid text not null unique,
    seller_user_id uuid not null references public.artisan_accounts(id) on delete cascade,
    title text not null,
    category text not null default 'General Building Materials',
    original_price_ngn double precision not null default 0,
    promo_price_ngn double precision not null default 0,
    unit_label text not null default 'unit',
    description text not null default '',
    image_url text not null default '',
    start_at timestamptz not null default now(),
    end_at timestamptz not null default (now() + interval '7 days'),
    is_active boolean not null default true,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_flash_deals_active
    on public.flash_deals (is_active, end_at desc);

alter table public.flash_deals enable row level security;

create or replace function public.upsert_flash_deal(
    p_user_id uuid,
    p_session_token text,
    p_deal_uid text,
    p_title text,
    p_category text default 'General Building Materials',
    p_original_price_ngn double precision default 0,
    p_promo_price_ngn double precision default 0,
    p_unit_label text default 'unit',
    p_description text default '',
    p_image_url text default '',
    p_duration_days integer default 7,
    p_is_active boolean default true
)
returns table (
    deal_uid text,
    seller_user_id uuid,
    title text,
    category text,
    original_price_ngn double precision,
    promo_price_ngn double precision,
    unit_label text,
    description text,
    image_url text,
    start_at timestamptz,
    end_at timestamptz,
    is_active boolean,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
    v_uid text;
    v_title text;
    v_days integer;
    v_img text;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;
    if v_user.role not in ('SELLER', 'ADMIN') then
        raise exception 'Only Seller shops can post Flash Deals.';
    end if;
    if v_user.role <> 'ADMIN' and upper(coalesce(v_user.plan_tier, 'FREE')) not in ('PAID', 'PREMIUM') then
        raise exception 'Upgrade to Featured Shop to post Flash Deals.';
    end if;

    v_title := trim(coalesce(p_title, ''));
    if v_title = '' then
        raise exception 'Flash Deal title is required.';
    end if;
    v_uid := coalesce(nullif(trim(p_deal_uid), ''), gen_random_uuid()::text);
    if exists(select 1 from public.flash_deals fd where fd.deal_uid = v_uid and fd.seller_user_id <> p_user_id and v_user.role <> 'ADMIN') then
        raise exception 'Flash Deal ID belongs to another shop.';
    end if;

    v_days := greatest(1, least(coalesce(p_duration_days, 7), 90));
    v_img := trim(coalesce(p_image_url, ''));
    if v_img <> '' and not (v_img ilike 'https://%' or v_img ilike 'http://%') then
        raise exception 'Image URL must use HTTPS.';
    end if;

    insert into public.flash_deals as fd (
        deal_uid, seller_user_id, title, category, original_price_ngn, promo_price_ngn,
        unit_label, description, image_url, start_at, end_at, is_active, created_at, updated_at
    )
    values (
        v_uid, p_user_id, v_title,
        coalesce(nullif(trim(p_category), ''), 'General Building Materials'),
        greatest(0, coalesce(p_original_price_ngn, 0)),
        greatest(0, coalesce(p_promo_price_ngn, 0)),
        coalesce(nullif(trim(p_unit_label), ''), 'unit'),
        trim(coalesce(p_description, '')),
        v_img,
        now(),
        now() + make_interval(days => v_days),
        coalesce(p_is_active, true),
        now(), now()
    )
    on conflict (deal_uid) do update
    set title = excluded.title,
        category = excluded.category,
        original_price_ngn = excluded.original_price_ngn,
        promo_price_ngn = excluded.promo_price_ngn,
        unit_label = excluded.unit_label,
        description = excluded.description,
        image_url = excluded.image_url,
        end_at = excluded.end_at,
        is_active = excluded.is_active,
        updated_at = now();

    return query
    select fd.deal_uid, fd.seller_user_id, fd.title, fd.category,
           fd.original_price_ngn, fd.promo_price_ngn, fd.unit_label,
           fd.description, fd.image_url, fd.start_at, fd.end_at,
           fd.is_active, fd.updated_at
    from public.flash_deals fd
    where fd.deal_uid = v_uid;
end;
$$;

create or replace function public.list_my_flash_deals(
    p_user_id uuid,
    p_session_token text
)
returns table (
    deal_uid text,
    seller_user_id uuid,
    title text,
    category text,
    original_price_ngn double precision,
    promo_price_ngn double precision,
    unit_label text,
    description text,
    image_url text,
    start_at timestamptz,
    end_at timestamptz,
    is_active boolean,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    return query
    select fd.deal_uid, fd.seller_user_id, fd.title, fd.category,
           fd.original_price_ngn, fd.promo_price_ngn, fd.unit_label,
           fd.description, fd.image_url, fd.start_at, fd.end_at,
           fd.is_active, fd.updated_at
    from public.flash_deals fd
    where (v_user.role = 'ADMIN' or fd.seller_user_id = p_user_id)
    order by fd.updated_at desc;
end;
$$;

create or replace function public.delete_flash_deal(
    p_user_id uuid,
    p_session_token text,
    p_deal_uid text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user public.artisan_accounts%rowtype;
    v_has_devices boolean := false;
    v_authorized boolean := false;
begin
    select a.* into v_user from public.artisan_accounts a where a.id = p_user_id;
    if not found or not v_user.is_active then
        raise exception 'Account is suspended or not found.';
    end if;
    select exists(select 1 from public.subscriber_devices sd where sd.user_id = p_user_id)
    into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    delete from public.flash_deals fd
    where fd.deal_uid = trim(coalesce(p_deal_uid, ''))
      and (v_user.role = 'ADMIN' or fd.seller_user_id = p_user_id);
    return true;
end;
$$;

create or replace function public.public_list_active_flash_deals(
    p_state text default null,
    p_category text default null,
    p_seller_user_id uuid default null
)
returns table (
    deal_uid text,
    seller_user_id uuid,
    seller_business_name text,
    seller_phone text,
    seller_whatsapp text,
    state text,
    lga text,
    market_or_plaza text,
    plan_tier text,
    seller_logo_url text,
    title text,
    category text,
    original_price_ngn double precision,
    promo_price_ngn double precision,
    unit_label text,
    description text,
    image_url text,
    end_at timestamptz,
    updated_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    select fd.deal_uid,
           fd.seller_user_id,
           a.business_name as seller_business_name,
           a.business_phone as seller_phone,
           coalesce(nullif(trim(a.whatsapp_number), ''), coalesce(a.business_phone, '')) as seller_whatsapp,
           a.state,
           a.lga,
           a.market_or_plaza,
           coalesce(a.plan_tier, 'FREE') as plan_tier,
           coalesce(a.logo_url, '') as seller_logo_url,
           fd.title,
           fd.category,
           fd.original_price_ngn,
           fd.promo_price_ngn,
           fd.unit_label,
           fd.description,
           fd.image_url,
           fd.end_at,
           fd.updated_at
    from public.flash_deals fd
    join public.artisan_accounts a on a.id = fd.seller_user_id
    where fd.is_active = true
      and fd.start_at <= now()
      and fd.end_at > now()
      and a.is_active = true
      and a.subscription_end > now()
      and (p_seller_user_id is null or fd.seller_user_id = p_seller_user_id)
      and (p_state is null or trim(p_state) = '' or lower(a.state) = lower(trim(p_state)))
      and (p_category is null or trim(p_category) = '' or lower(fd.category) = lower(trim(p_category)))
    order by
        case upper(coalesce(a.plan_tier, 'FREE'))
            when 'PREMIUM' then 0
            when 'PAID' then 1
            else 2
        end asc,
        fd.updated_at desc;
$$;

grant execute on function public.list_directory_ratings(text, text, integer) to anon, authenticated;
grant execute on function public.upsert_my_seller_product(uuid, text, text, text, text, text, text, text, text, double precision, integer, boolean, boolean, integer) to anon, authenticated;
grant execute on function public.bulk_upsert_seller_products(uuid, text, jsonb) to anon, authenticated;
grant execute on function public.upsert_price_alert(uuid, text, text, text, text, text, text, double precision, boolean) to anon, authenticated;
grant execute on function public.list_my_price_alerts(uuid, text) to anon, authenticated;
grant execute on function public.delete_price_alert(uuid, text, text) to anon, authenticated;
grant execute on function public.list_matching_price_changes(uuid, text, integer) to anon, authenticated;
grant execute on function public.upsert_flash_deal(uuid, text, text, text, text, double precision, double precision, text, text, text, integer, boolean) to anon, authenticated;
grant execute on function public.list_my_flash_deals(uuid, text) to anon, authenticated;
grant execute on function public.delete_flash_deal(uuid, text, text) to anon, authenticated;
grant execute on function public.public_list_active_flash_deals(text, text, uuid) to anon, authenticated;

-- ============================================================================
-- 24. ADMIN-CONFIGURABLE SUBSCRIPTION PLANS, PORTFOLIO SAMPLES (BLUR ON FREEMIUM),
--     INVESTOR-GRADE ABOUT US CMS & ADVERT SUBSCRIPTION PACKAGES
-- ============================================================================

-- 24a. Update existing empty platform contact defaults to official SiteSabi numbers
update public.platform_subscription_settings
set owner_contact_phone = case when trim(coalesce(owner_contact_phone, '')) = '' then '07019923947' else owner_contact_phone end,
    owner_whatsapp_number = case when trim(coalesce(owner_whatsapp_number, '')) = '' then '07043979846' else owner_whatsapp_number end
where id = 1;

-- 24b. Admin-Configurable Subscription Plans Matrix
create table if not exists public.subscription_plans (
    plan_uid text primary key,
    role_group text not null default 'ARTISAN_ENGINEER' check (role_group in ('ARTISAN_ENGINEER', 'SELLER', 'ALL')),
    plan_tier text not null default 'FREE' check (plan_tier in ('FREE', 'PAID', 'PREMIUM')),
    plan_name text not null,
    tagline text not null default '',
    price_ngn double precision not null default 0 check (price_ngn >= 0),
    duration_days integer not null default 30 check (duration_days >= 1),
    max_quotes integer not null default 2,
    max_devices integer not null default 1 check (max_devices >= 1),
    can_edit_dp boolean not null default false,
    sample_image_slots integer not null default 0 check (sample_image_slots >= 0),
    can_bulk_csv boolean not null default false,
    can_flash_deals boolean not null default false,
    can_price_alerts boolean not null default false,
    can_list_tools boolean not null default false,
    search_priority_boost integer not null default 0,
    verified_badge boolean not null default false,
    custom_pdf_logo boolean not null default false,
    benefits_text text not null default '',
    is_trial_plan boolean not null default false,
    is_default_free boolean not null default false,
    is_active boolean not null default true,
    sort_order integer not null default 0,
    updated_at timestamptz not null default now()
);

alter table public.subscription_plans enable row level security;
revoke all on public.subscription_plans from anon, authenticated;

insert into public.subscription_plans (
    plan_uid, role_group, plan_tier, plan_name, tagline, price_ngn, duration_days,
    max_quotes, max_devices, can_edit_dp, sample_image_slots, can_bulk_csv,
    can_flash_deals, can_price_alerts, can_list_tools, search_priority_boost,
    verified_badge, custom_pdf_logo, benefits_text, is_trial_plan, is_default_free, is_active, sort_order
) values
(
    'artisan-trial-30d', 'ARTISAN_ENGINEER', 'PAID', '1-Month Free Trial (All Paid Features)',
    'Try every Pro feature free for 30 days — auto-falls back to Freemium after trial.',
    0, 30, -1, 2, true, 10, false, false, true, true, 10, true, true,
    E'All paid Artisan & Engineer features unlocked for 30 days\nUnlimited quotations (Materials+Labor, Labor Only, Materials Only)\nEdit Display Picture + up to 10 unblurred work sample photos\nLive material price-change alerts & list tools for lease\nAuto-falls back to Forever Free (Freemium) after 30 days',
    true, false, true, 0
),
(
    'artisan-freemium', 'ARTISAN_ENGINEER', 'FREE', 'Freemium (Forever Free)',
    'Stay searchable forever after your 1-month trial — DP stays visible, no edit button.',
    0, 3650, 2, 1, false, 0, false, false, false, false, 0, false, false,
    E'Public Service Space profile & client ratings\nDisplay Picture stays visible (Edit DP locked on Freemium)\nPreviously uploaded work samples remain stored (blurred until renewal)\nUp to 2 active quotes / month\nBrowse live prices & rent tools from others',
    false, true, true, 1
),
(
    'artisan-pro', 'ARTISAN_ENGINEER', 'PAID', 'Pro Artisan & Engineer',
    'Priority search, unlimited quotes, DP editing & unblurred portfolio samples.',
    3500, 30, -1, 2, true, 10, false, false, true, true, 10, true, true,
    E'Verified Pro Badge + priority placement above Free listings\nUnlimited quotes + custom business logo & PDF export\nEdit Display Picture anytime + 10 unblurred work sample slots\nReal-time material price-change alerts\nList your own tools & equipment for lease or sale',
    false, false, true, 2
),
(
    'artisan-premium', 'ARTISAN_ENGINEER', 'PREMIUM', 'Premium Top Ranked',
    'Pinned FIRST in search lists before all other factors, plus maximum sample slots.',
    8500, 30, -1, 4, true, 24, false, false, true, true, 100, true, true,
    E'ALWAYS ranked FIRST in Service Space search results\nAll Pro features + 24 unblurred work sample gallery slots\nEdit Display Picture & branding across up to 4 devices\nTop-tier Verified Badge + direct WhatsApp samples & hire CTA\nDedicated Admin onboarding support via WhatsApp',
    false, false, true, 3
),
(
    'seller-free', 'SELLER', 'FREE', 'Free Shop (Forever)',
    'List your building materials shop on the map forever — zero monthly fee.',
    0, 3650, -1, 1, false, 0, false, false, false, false, 0, false, false,
    E'Standard map pin & Materials Market shop profile\nUnlimited individual live price updates\nDisplay Picture stays visible (Edit DP locked on Freemium)\nPreviously uploaded sample/catalog images stay blurred until renewal\nDirect client WhatsApp & Call contact buttons',
    false, true, true, 10
),
(
    'seller-featured', 'SELLER', 'PAID', 'Featured Shop',
    'Highlighted pin, bulk CSV price imports, Flash Deals & unblurred catalog photos.',
    5000, 30, -1, 2, true, 12, true, true, true, false, 20, true, true,
    E'Highlighted map pin & priority placement above Free shops\nEdit shop Display Picture + 12 unblurred catalog/sample slots\nBulk CSV price list import (up to 200 items at once)\nPost time-limited Flash Deals (cement, rods, roofing promos)\nVerified Featured Shop badge + WhatsApp catalog CTA',
    false, false, true, 11
),
(
    'seller-premium', 'SELLER', 'PREMIUM', 'Premium Flagship Shop',
    'Pinned #1 in local category & materials searches with maximum visibility.',
    12000, 30, -1, 4, true, 30, true, true, true, false, 100, true, true,
    E'ALWAYS ranked FIRST in Materials Market category searches\nEdit Display Picture + 30 unblurred catalog & showroom slots\nBulk CSV price updates + unlimited Flash Deals\nUse up to 4 shop attendant devices simultaneously\nDirect Admin spotlight & promo coordination on WhatsApp',
    false, false, true, 12
)
on conflict (plan_uid) do nothing;

create or replace function public.list_subscription_plans(
    p_include_inactive boolean default false
)
returns setof public.subscription_plans
language sql
security definer
set search_path = public, extensions
as $$
    select * from public.subscription_plans
    where (coalesce(p_include_inactive, false) = true or is_active = true)
    order by role_group asc, sort_order asc, price_ngn asc;
$$;

create or replace function public.admin_upsert_subscription_plan(
    p_admin_id uuid,
    p_session_token text,
    p_plan_uid text,
    p_role_group text,
    p_plan_tier text,
    p_plan_name text,
    p_tagline text default '',
    p_price_ngn double precision default 0,
    p_duration_days integer default 30,
    p_max_quotes integer default -1,
    p_max_devices integer default 1,
    p_can_edit_dp boolean default false,
    p_sample_image_slots integer default 0,
    p_can_bulk_csv boolean default false,
    p_can_flash_deals boolean default false,
    p_can_price_alerts boolean default false,
    p_can_list_tools boolean default false,
    p_search_priority_boost integer default 0,
    p_verified_badge boolean default false,
    p_custom_pdf_logo boolean default false,
    p_benefits_text text default '',
    p_is_trial_plan boolean default false,
    p_is_default_free boolean default false,
    p_is_active boolean default true,
    p_sort_order integer default 0
)
returns setof public.subscription_plans
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_is_admin boolean := false;
    v_uid text := trim(coalesce(p_plan_uid, ''));
begin
    select exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id
          and a.role = 'ADMIN'
          and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) into v_is_admin;
    if not v_is_admin then
        raise exception 'Admin authorization required.';
    end if;
    if v_uid = '' then
        v_uid := 'plan-' || replace(gen_random_uuid()::text, '-', '');
    end if;

    insert into public.subscription_plans as sp (
        plan_uid, role_group, plan_tier, plan_name, tagline, price_ngn, duration_days,
        max_quotes, max_devices, can_edit_dp, sample_image_slots, can_bulk_csv,
        can_flash_deals, can_price_alerts, can_list_tools, search_priority_boost,
        verified_badge, custom_pdf_logo, benefits_text, is_trial_plan, is_default_free,
        is_active, sort_order, updated_at
    ) values (
        v_uid,
        case when upper(trim(coalesce(p_role_group, ''))) in ('ARTISAN_ENGINEER', 'SELLER', 'ALL') then upper(trim(p_role_group)) else 'ARTISAN_ENGINEER' end,
        case when upper(trim(coalesce(p_plan_tier, ''))) in ('FREE', 'PAID', 'PREMIUM') then upper(trim(p_plan_tier)) else 'FREE' end,
        trim(coalesce(p_plan_name, 'SiteSabi Plan')),
        trim(coalesce(p_tagline, '')),
        greatest(0, coalesce(p_price_ngn, 0)),
        greatest(1, coalesce(p_duration_days, 30)),
        coalesce(p_max_quotes, -1),
        greatest(1, coalesce(p_max_devices, 1)),
        coalesce(p_can_edit_dp, false),
        greatest(0, coalesce(p_sample_image_slots, 0)),
        coalesce(p_can_bulk_csv, false),
        coalesce(p_can_flash_deals, false),
        coalesce(p_can_price_alerts, false),
        coalesce(p_can_list_tools, false),
        coalesce(p_search_priority_boost, 0),
        coalesce(p_verified_badge, false),
        coalesce(p_custom_pdf_logo, false),
        coalesce(p_benefits_text, ''),
        coalesce(p_is_trial_plan, false),
        coalesce(p_is_default_free, false),
        coalesce(p_is_active, true),
        coalesce(p_sort_order, 0),
        now()
    )
    on conflict (plan_uid) do update set
        role_group = excluded.role_group,
        plan_tier = excluded.plan_tier,
        plan_name = excluded.plan_name,
        tagline = excluded.tagline,
        price_ngn = excluded.price_ngn,
        duration_days = excluded.duration_days,
        max_quotes = excluded.max_quotes,
        max_devices = excluded.max_devices,
        can_edit_dp = excluded.can_edit_dp,
        sample_image_slots = excluded.sample_image_slots,
        can_bulk_csv = excluded.can_bulk_csv,
        can_flash_deals = excluded.can_flash_deals,
        can_price_alerts = excluded.can_price_alerts,
        can_list_tools = excluded.can_list_tools,
        search_priority_boost = excluded.search_priority_boost,
        verified_badge = excluded.verified_badge,
        custom_pdf_logo = excluded.custom_pdf_logo,
        benefits_text = excluded.benefits_text,
        is_trial_plan = excluded.is_trial_plan,
        is_default_free = excluded.is_default_free,
        is_active = excluded.is_active,
        sort_order = excluded.sort_order,
        updated_at = now();

    return query select * from public.subscription_plans where plan_uid = v_uid;
end;
$$;

create or replace function public.admin_delete_subscription_plan(
    p_admin_id uuid,
    p_session_token text,
    p_plan_uid text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_is_admin boolean := false;
begin
    select exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id and a.role = 'ADMIN' and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) into v_is_admin;
    if not v_is_admin then
        raise exception 'Admin authorization required.';
    end if;
    delete from public.subscription_plans where plan_uid = trim(coalesce(p_plan_uid, ''));
    return true;
end;
$$;

-- 24c. Portfolio / Work Sample Images (Retained FOREVER; BLURRED on Freemium fallback)
create table if not exists public.portfolio_samples (
    sample_uid text primary key,
    owner_user_id uuid not null references public.artisan_accounts(id) on delete cascade,
    title text not null default '',
    category text not null default 'WORK_SAMPLE',
    image_url text not null,
    caption text not null default '',
    sort_order integer not null default 0,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);
create index if not exists idx_portfolio_samples_owner on public.portfolio_samples (owner_user_id, sort_order asc, updated_at desc);

alter table public.portfolio_samples enable row level security;
revoke all on public.portfolio_samples from anon, authenticated;

create or replace function public.list_public_portfolio_samples(
    p_owner_user_id uuid
)
returns table (
    sample_uid text,
    owner_user_id uuid,
    title text,
    category text,
    image_url text,
    caption text,
    is_blurred boolean,
    sort_order integer,
    updated_at timestamptz
)
language sql
security definer
set search_path = public, extensions
as $$
    select ps.sample_uid,
           ps.owner_user_id,
           ps.title,
           ps.category,
           ps.image_url,
           ps.caption,
           not (
               a.role = 'ADMIN'
               or (a.subscription_end > now() and upper(coalesce(a.plan_tier, 'FREE')) in ('PAID', 'PREMIUM'))
               or (a.subscription_start is not null and now() <= (a.subscription_start + interval '30 days') and a.subscription_end > now())
           ) as is_blurred,
           ps.sort_order,
           ps.updated_at
    from public.portfolio_samples ps
    join public.artisan_accounts a on a.id = ps.owner_user_id
    where ps.owner_user_id = p_owner_user_id
      and a.is_active = true
    order by ps.sort_order asc, ps.updated_at desc;
$$;

create or replace function public.list_my_portfolio_samples(
    p_user_id uuid,
    p_session_token text
)
returns table (
    sample_uid text,
    owner_user_id uuid,
    title text,
    category text,
    image_url text,
    caption text,
    is_blurred boolean,
    sort_order integer,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user record;
    v_authorized boolean := false;
    v_has_devices boolean := false;
    v_blurred boolean := true;
begin
    select * into v_user from public.artisan_accounts where id = p_user_id and is_active = true;
    if not found then
        raise exception 'Account not found.';
    end if;
    select exists(select 1 from public.subscriber_devices where user_id = p_user_id) into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then
        raise exception 'Unauthorized session.';
    end if;

    v_blurred := not (
        v_user.role = 'ADMIN'
        or (v_user.subscription_end > now() and upper(coalesce(v_user.plan_tier, 'FREE')) in ('PAID', 'PREMIUM'))
        or (v_user.subscription_start is not null and now() <= (v_user.subscription_start + interval '30 days') and v_user.subscription_end > now())
    );

    return query
    select ps.sample_uid, ps.owner_user_id, ps.title, ps.category, ps.image_url,
           ps.caption, v_blurred as is_blurred, ps.sort_order, ps.updated_at
    from public.portfolio_samples ps
    where ps.owner_user_id = p_user_id
    order by ps.sort_order asc, ps.updated_at desc;
end;
$$;

create or replace function public.add_portfolio_sample(
    p_user_id uuid,
    p_session_token text,
    p_title text,
    p_image_url text,
    p_category text default 'WORK_SAMPLE',
    p_caption text default ''
)
returns table (
    sample_uid text,
    owner_user_id uuid,
    title text,
    category text,
    image_url text,
    caption text,
    is_blurred boolean,
    sort_order integer,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user record;
    v_authorized boolean := false;
    v_has_devices boolean := false;
    v_active_paid boolean := false;
    v_uid text := 'smp-' || replace(gen_random_uuid()::text, '-', '');
    v_count integer := 0;
    v_limit integer := 10;
begin
    select * into v_user from public.artisan_accounts where id = p_user_id and is_active = true;
    if not found then raise exception 'Account not found.'; end if;
    select exists(select 1 from public.subscriber_devices where user_id = p_user_id) into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then raise exception 'Unauthorized session.'; end if;

    v_active_paid := (
        v_user.role = 'ADMIN'
        or (v_user.subscription_end > now() and upper(coalesce(v_user.plan_tier, 'FREE')) in ('PAID', 'PREMIUM'))
        or (v_user.subscription_start is not null and now() <= (v_user.subscription_start + interval '30 days') and v_user.subscription_end > now())
    );
    if not v_active_paid then
        raise exception 'Upgrade or renew your subscription to add new work sample images. Existing samples remain stored and blurred until renewal.';
    end if;

    if v_user.role = 'ADMIN' then
        v_limit := 100;
    elsif upper(coalesce(v_user.plan_tier, 'FREE')) = 'PREMIUM' then
        v_limit := 30;
    else
        v_limit := 12;
    end if;

    select count(*)::integer into v_count from public.portfolio_samples where owner_user_id = p_user_id;
    if v_count >= v_limit then
        raise exception 'Sample image slot limit reached (%/%). Upgrade your plan for more slots.', v_count, v_limit;
    end if;

    if trim(coalesce(p_image_url, '')) = '' then
        raise exception 'Image URL is required.';
    end if;

    insert into public.portfolio_samples (
        sample_uid, owner_user_id, title, category, image_url, caption, sort_order, created_at, updated_at
    ) values (
        v_uid, p_user_id, left(trim(coalesce(p_title, 'Work Sample')), 120),
        upper(left(trim(coalesce(p_category, 'WORK_SAMPLE')), 40)),
        trim(p_image_url), left(trim(coalesce(p_caption, '')), 400), v_count, now(), now()
    );

    return query
    select ps.sample_uid, ps.owner_user_id, ps.title, ps.category, ps.image_url,
           ps.caption, false as is_blurred, ps.sort_order, ps.updated_at
    from public.portfolio_samples ps where ps.sample_uid = v_uid;
end;
$$;

create or replace function public.delete_portfolio_sample(
    p_user_id uuid,
    p_session_token text,
    p_sample_uid text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_user record;
    v_authorized boolean := false;
    v_has_devices boolean := false;
begin
    select * into v_user from public.artisan_accounts where id = p_user_id and is_active = true;
    if not found then raise exception 'Account not found.'; end if;
    select exists(select 1 from public.subscriber_devices where user_id = p_user_id) into v_has_devices;
    if v_has_devices then
        select exists(
            select 1 from public.subscriber_devices sd
            where sd.user_id = p_user_id and sd.session_token = p_session_token and sd.is_revoked = false
        ) into v_authorized;
    else
        v_authorized := (v_user.session_token = p_session_token);
    end if;
    if not v_authorized then raise exception 'Unauthorized session.'; end if;

    delete from public.portfolio_samples ps
    where ps.sample_uid = trim(coalesce(p_sample_uid, ''))
      and (v_user.role = 'ADMIN' or ps.owner_user_id = p_user_id);
    return true;
end;
$$;

-- 24d. Investor-Grade, Fully Admin-Editable About Us CMS
create table if not exists public.about_page_content (
    id integer primary key default 1 check (id = 1),
    company_name text not null default 'SiteSabi',
    hero_headline text not null,
    hero_subheadline text not null,
    mission text not null,
    vision text not null,
    executive_story text not null,
    market_opportunity text not null,
    goals_json text not null default '[]',
    core_values_json text not null default '[]',
    metrics_json text not null default '[]',
    team_json text not null default '[]',
    investor_pitch text not null,
    partner_cta_headline text not null,
    partner_cta_body text not null,
    official_whatsapp text not null default '07043979846',
    official_phone text not null default '07019923947',
    official_email text not null default '',
    headquarters text not null default 'Nigeria',
    updated_at timestamptz not null default now()
);

alter table public.about_page_content enable row level security;
revoke all on public.about_page_content from anon, authenticated;

insert into public.about_page_content (
    id, company_name, hero_headline, hero_subheadline, mission, vision, executive_story,
    market_opportunity, goals_json, core_values_json, metrics_json, team_json,
    investor_pitch, partner_cta_headline, partner_cta_body,
    official_whatsapp, official_phone, official_email, headquarters
) values (
    1,
    'SiteSabi',
    'Building Africa''s Most Trusted Digital Construction & Materials Operating System',
    'Connecting verified artisans, site engineers, building-material markets, and property owners with transparent BOQ quoting, live local pricing, and zero-friction WhatsApp commerce.',
    'To digitize every construction site, trade workshop, and building-material plaza in Nigeria and across Africa — giving skilled professionals precision quoting tools and giving homeowners, developers, and diaspora clients transparent access to trusted talent and live material prices.',
    'To become the default trust, discovery, and procurement layer powering multi-billion-dollar residential, commercial, and infrastructure construction across emerging markets.',
    E'Construction in Nigeria is a multi-trillion-naira backbone economy, yet most projects still lose 18%–35% of budgets to opaque quotations, unverified tradesmen, fragmented material pricing, and zero digital record-keeping.\n\nSiteSabi solves this at the ground level — built specifically for how real Nigerian construction works. Our offline-first Android app empowers artisans and site engineers across 25+ trades to generate stage-by-stage bills of quantities (Materials + Labor, Labor Only, or Materials Only) in minutes, complete with branded PDF exports and real local price lookups. Simultaneously, our fast Web PWA connects property owners directly to ranked local professionals, material markets, equipment leases, and live flash deals via instant WhatsApp & call flows — eliminating middleman friction and fake listings.',
    'Across Nigeria''s 36 states & FCT, millions of active residential builds, renovations, and commercial developments rely on informal networks. By combining a zero-cost Freemium growth magnet for material shops with a 1-month full-access trial for artisans and engineers, SiteSabi captures both supply and demand sides simultaneously — monetizing cleanly through tiered subscriptions, Top-Ranked search placements, and geo-targeted advert campaigns (by State, LGA, Market, and Trade Vertical).',
    '[{"title":"Scale to 100,000+ Verified Pros & Shops","detail":"Onboard artisans, COREN/NIOB-aligned engineers, and material plazas across all 36 states & FCT."},{"title":"Live National Material Price Index","detail":"Expand crowdsourced & shop-verified daily prices for cement, steel rods, roofing, solar, tiles, and finishing materials."},{"title":"Diaspora & Enterprise Project Assurance","detail":"Enable remote landlords and institutional developers to verify quotes, inspect blurred-to-verified portfolios, and hire safely."},{"title":"Embedded Financing & Bulk Logistics","detail":"Lay the digital foundation for trusted material-credit partnerships and hyper-local tipper/delivery coordination."}]',
    '[{"title":"Radical Transparency","detail":"Every quote is broken down by stage, unit price, and mode (Materials+Labor, Labor Only, or Materials Only)."},{"title":"Offline-First Reliability","detail":"Built for active construction sites — works without data and syncs effortlessly when online."},{"title":"Merit + Verification","detail":"Ratings, real work samples, and clear tier badges help quality professionals stand out fairly."},{"title":"Direct Human Commerce","detail":"Zero forced chatbot barriers — clients call or open flow-specific WhatsApp chats straight with verified pros."}]',
    '[{"label":"Supported Trades","value":"25+"},{"label":"Quote Modes","value":"3 Full Modes"},{"label":"Trial Onboarding","value":"1 Month Free"},{"label":"Geo Reach","value":"36 States + FCT"}]',
    '[{"name":"Mohammed Hayatudeen Yusuf (mhyusuf)","rank":"Founder & Chief Executive Officer","bio":"Visionary builder behind SiteSabi. Passionate about transforming Nigeria''s construction and building-materials economy with practical, offline-first mobile engineering, transparent costing, and direct market trust.","photoUrl":"founder_mhyusuf","isFounder":true}]',
    E'Why Partner With or Invest in SiteSabi Now:\n• Capital-Efficient Dual Architecture: Engineered on ultra-lean cloud infrastructure (Supabase + Turso + Cloudflare R2 zero-egress storage + Cloudinary Free for ad banners), keeping operating costs remarkably low while scaling nationwide.\n• Sticky Utility Drives Organic Discovery: Unlike empty directory apps, artisans and engineers use SiteSabi daily to prepare real client quotes and PDFs — naturally powering supply and demand growth.\n• Multiple Clear Revenue Streams: Recurring Artisan/Engineer Pro & Premium plans, Featured/Premium Building-Material Shop subscriptions, and hyper-targeted Advert tiers segmented by Audience, State, LGA, Market, and Vertical.\n• Real Enforcement & Zero Leak: Subscription limits, automated Freemium fallback, DP edit locks, and blurred portfolio retention turn every active user into a high-converting renewal lead.\n\nWhether you are an angel investor, venture partner, building-material distributor, real-estate developer, trade association, or strategic individual — we invite you to join us in modernizing African construction.',
    'Ready to Partner, Invest, or Scale With SiteSabi?',
    'Reach the Founder directly on WhatsApp or phone to request our partnership brief, live traction walkthrough, or state-level rollout collaboration.',
    '07043979846',
    '07019923947',
    '',
    'Nigeria'
) on conflict (id) do nothing;

create or replace function public.get_about_page_content()
returns setof public.about_page_content
language sql
security definer
set search_path = public, extensions
as $$
    select * from public.about_page_content where id = 1;
$$;

create or replace function public.admin_update_about_page_content(
    p_admin_id uuid,
    p_session_token text,
    p_company_name text,
    p_hero_headline text,
    p_hero_subheadline text,
    p_mission text,
    p_vision text,
    p_executive_story text,
    p_market_opportunity text,
    p_goals_json text,
    p_core_values_json text,
    p_metrics_json text,
    p_team_json text,
    p_investor_pitch text,
    p_partner_cta_headline text,
    p_partner_cta_body text,
    p_official_whatsapp text,
    p_official_phone text,
    p_official_email text default '',
    p_headquarters text default 'Nigeria'
)
returns setof public.about_page_content
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_is_admin boolean := false;
begin
    select exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id and a.role = 'ADMIN' and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) into v_is_admin;
    if not v_is_admin then
        raise exception 'Admin authorization required.';
    end if;

    insert into public.about_page_content (
        id, company_name, hero_headline, hero_subheadline, mission, vision, executive_story,
        market_opportunity, goals_json, core_values_json, metrics_json, team_json,
        investor_pitch, partner_cta_headline, partner_cta_body,
        official_whatsapp, official_phone, official_email, headquarters, updated_at
    ) values (
        1,
        coalesce(nullif(trim(p_company_name), ''), 'SiteSabi'),
        trim(coalesce(p_hero_headline, '')),
        trim(coalesce(p_hero_subheadline, '')),
        trim(coalesce(p_mission, '')),
        trim(coalesce(p_vision, '')),
        trim(coalesce(p_executive_story, '')),
        trim(coalesce(p_market_opportunity, '')),
        coalesce(nullif(trim(p_goals_json), ''), '[]'),
        coalesce(nullif(trim(p_core_values_json), ''), '[]'),
        coalesce(nullif(trim(p_metrics_json), ''), '[]'),
        coalesce(nullif(trim(p_team_json), ''), '[]'),
        trim(coalesce(p_investor_pitch, '')),
        trim(coalesce(p_partner_cta_headline, '')),
        trim(coalesce(p_partner_cta_body, '')),
        coalesce(nullif(trim(p_official_whatsapp), ''), '07043979846'),
        coalesce(nullif(trim(p_official_phone), ''), '07019923947'),
        trim(coalesce(p_official_email, '')),
        coalesce(nullif(trim(p_headquarters), ''), 'Nigeria'),
        now()
    )
    on conflict (id) do update set
        company_name = excluded.company_name,
        hero_headline = excluded.hero_headline,
        hero_subheadline = excluded.hero_subheadline,
        mission = excluded.mission,
        vision = excluded.vision,
        executive_story = excluded.executive_story,
        market_opportunity = excluded.market_opportunity,
        goals_json = excluded.goals_json,
        core_values_json = excluded.core_values_json,
        metrics_json = excluded.metrics_json,
        team_json = excluded.team_json,
        investor_pitch = excluded.investor_pitch,
        partner_cta_headline = excluded.partner_cta_headline,
        partner_cta_body = excluded.partner_cta_body,
        official_whatsapp = excluded.official_whatsapp,
        official_phone = excluded.official_phone,
        official_email = excluded.official_email,
        headquarters = excluded.headquarters,
        updated_at = now();

    return query select * from public.about_page_content where id = 1;
end;
$$;

-- 24e. Admin-Configurable Multi-Take Advert Subscription Packages
create table if not exists public.advert_packages (
    package_uid text primary key,
    package_name text not null,
    ad_tier text not null default 'ALL_USERS' check (ad_tier in ('VERTICAL_GUEST', 'TARGETED_LOCAL', 'ALL_USERS')),
    target_audience text not null default 'ALL' check (target_audience in ('ALL', 'UNREGISTERED', 'CLIENT', 'ARTISAN', 'SITE_ENGINEER', 'SELLER')),
    scope_type text not null default 'STATE' check (scope_type in ('MARKET', 'LGA', 'STATE', 'NATIONAL')),
    target_vertical text not null default 'ALL',
    description text not null default '',
    price_ngn double precision not null default 0 check (price_ngn >= 0),
    duration_days integer not null default 30 check (duration_days >= 1),
    max_slots integer not null default 1 check (max_slots >= 1),
    benefits_text text not null default '',
    is_active boolean not null default true,
    sort_order integer not null default 0,
    updated_at timestamptz not null default now()
);

alter table public.advert_packages enable row level security;
revoke all on public.advert_packages from anon, authenticated;

insert into public.advert_packages (
    package_uid, package_name, ad_tier, target_audience, scope_type, target_vertical,
    description, price_ngn, duration_days, max_slots, benefits_text, is_active, sort_order
) values
(
    'ad-guest-vertical', 'Guest Vertical Spotlight', 'VERTICAL_GUEST', 'UNREGISTERED', 'STATE', 'SINGLE_VERTICAL',
    'Reach unregistered visitors actively browsing a single chosen trade vertical in your State.',
    15000, 30, 1,
    E'Shown to guest visitors browsing your chosen vertical\nCloudinary-optimized high-speed banner display\nDirect WhatsApp & Call CTA to your sales line\nIdeal for focused trade promotions & clearance sales',
    true, 1
),
(
    'ad-guest-all-verticals', 'Guest All-Verticals Takeover', 'VERTICAL_GUEST', 'UNREGISTERED', 'STATE', 'ALL',
    'Capture every unregistered client browsing any vertical across your chosen State.',
    28000, 30, 2,
    E'Appears across ALL verticals for unregistered browsers\nHigh top-of-funnel homeowner & developer reach\nGeo-scoped to your State with optional LGA focus',
    true, 2
),
(
    'ad-market-local', 'Market / Plaza Hyper-Local Ad', 'TARGETED_LOCAL', 'CLIENT', 'MARKET', 'ALL',
    'Dominate buyers searching inside a specific building-material market or plaza.',
    18000, 30, 1,
    E'Targets active shoppers by exact Market / Plaza & LGA\nBest for cement, rods, tiles, plumbing & electrical plazas\nInstant WhatsApp catalog inquiry button',
    true, 3
),
(
    'ad-pros-trade', 'Artisans & Engineers Pro Network', 'TARGETED_LOCAL', 'ARTISAN', 'LGA', 'SINGLE_VERTICAL',
    'Sell tools, consumables, or wholesale materials directly to active artisans & engineers.',
    22000, 30, 1,
    E'Shown exclusively to signed-in Artisans & Site Engineers\nFilter by State, LGA & specific trade vertical\nGreat for power tools, PPE, formwork & wholesale stock',
    true, 4
),
(
    'ad-sellers-b2b', 'Shop Owners B2B Supply Campaign', 'TARGETED_LOCAL', 'SELLER', 'STATE', 'ALL',
    'Distributors & manufacturers: reach building-material shop owners looking to restock.',
    35000, 30, 2,
    E'Exclusive B2B reach to registered Shop Owners\nState-wide or multi-LGA targeting\nDirect wholesale WhatsApp ordering flow',
    true, 5
),
(
    'ad-all-national', 'All-Users National Spotlight', 'ALL_USERS', 'ALL', 'NATIONAL', 'ALL',
    'Maximum brand dominance across every user type, every vertical, and every Nigerian state.',
    75000, 30, 3,
    E'Reaches Clients, Artisans, Engineers, Shop Owners & Guests\nHome Hero + Service Space + Materials Market + Tool Lease\nPriority rotation & dedicated campaign setup on WhatsApp',
    true, 6
)
on conflict (package_uid) do nothing;

create or replace function public.list_advert_packages(
    p_include_inactive boolean default false
)
returns setof public.advert_packages
language sql
security definer
set search_path = public, extensions
as $$
    select * from public.advert_packages
    where (coalesce(p_include_inactive, false) = true or is_active = true)
    order by sort_order asc, price_ngn asc;
$$;

create or replace function public.admin_upsert_advert_package(
    p_admin_id uuid,
    p_session_token text,
    p_package_uid text,
    p_package_name text,
    p_ad_tier text default 'ALL_USERS',
    p_target_audience text default 'ALL',
    p_scope_type text default 'STATE',
    p_target_vertical text default 'ALL',
    p_description text default '',
    p_price_ngn double precision default 0,
    p_duration_days integer default 30,
    p_max_slots integer default 1,
    p_benefits_text text default '',
    p_is_active boolean default true,
    p_sort_order integer default 0
)
returns setof public.advert_packages
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_is_admin boolean := false;
    v_uid text := trim(coalesce(p_package_uid, ''));
begin
    select exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id and a.role = 'ADMIN' and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) into v_is_admin;
    if not v_is_admin then
        raise exception 'Admin authorization required.';
    end if;
    if v_uid = '' then
        v_uid := 'adpkg-' || replace(gen_random_uuid()::text, '-', '');
    end if;

    insert into public.advert_packages (
        package_uid, package_name, ad_tier, target_audience, scope_type, target_vertical,
        description, price_ngn, duration_days, max_slots, benefits_text, is_active, sort_order, updated_at
    ) values (
        v_uid,
        trim(coalesce(p_package_name, 'Advert Package')),
        case when upper(trim(coalesce(p_ad_tier, ''))) in ('VERTICAL_GUEST', 'TARGETED_LOCAL', 'ALL_USERS') then upper(trim(p_ad_tier)) else 'ALL_USERS' end,
        case when upper(trim(coalesce(p_target_audience, ''))) in ('ALL', 'UNREGISTERED', 'CLIENT', 'ARTISAN', 'SITE_ENGINEER', 'SELLER') then upper(trim(p_target_audience)) else 'ALL' end,
        case when upper(trim(coalesce(p_scope_type, ''))) in ('MARKET', 'LGA', 'STATE', 'NATIONAL') then upper(trim(p_scope_type)) else 'STATE' end,
        coalesce(nullif(trim(p_target_vertical), ''), 'ALL'),
        trim(coalesce(p_description, '')),
        greatest(0, coalesce(p_price_ngn, 0)),
        greatest(1, coalesce(p_duration_days, 30)),
        greatest(1, coalesce(p_max_slots, 1)),
        coalesce(p_benefits_text, ''),
        coalesce(p_is_active, true),
        coalesce(p_sort_order, 0),
        now()
    )
    on conflict (package_uid) do update set
        package_name = excluded.package_name,
        ad_tier = excluded.ad_tier,
        target_audience = excluded.target_audience,
        scope_type = excluded.scope_type,
        target_vertical = excluded.target_vertical,
        description = excluded.description,
        price_ngn = excluded.price_ngn,
        duration_days = excluded.duration_days,
        max_slots = excluded.max_slots,
        benefits_text = excluded.benefits_text,
        is_active = excluded.is_active,
        sort_order = excluded.sort_order,
        updated_at = now();

    return query select * from public.advert_packages where package_uid = v_uid;
end;
$$;

create or replace function public.admin_delete_advert_package(
    p_admin_id uuid,
    p_session_token text,
    p_package_uid text
)
returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_is_admin boolean := false;
begin
    select exists(
        select 1 from public.artisan_accounts a
        where a.id = p_admin_id and a.role = 'ADMIN' and a.is_active = true
          and (
              a.session_token = p_session_token
              or exists(
                  select 1 from public.subscriber_devices sd
                  where sd.user_id = a.id and sd.session_token = p_session_token and sd.is_revoked = false
              )
          )
    ) into v_is_admin;
    if not v_is_admin then
        raise exception 'Admin authorization required.';
    end if;
    delete from public.advert_packages where package_uid = trim(coalesce(p_package_uid, ''));
    return true;
end;
$$;

grant execute on function public.list_subscription_plans(boolean) to anon, authenticated;
grant execute on function public.admin_upsert_subscription_plan(uuid, text, text, text, text, text, text, double precision, integer, integer, integer, boolean, integer, boolean, boolean, boolean, boolean, integer, boolean, boolean, text, boolean, boolean, boolean, integer) to anon, authenticated;
grant execute on function public.admin_delete_subscription_plan(uuid, text, text) to anon, authenticated;
grant execute on function public.list_public_portfolio_samples(uuid) to anon, authenticated;
grant execute on function public.list_my_portfolio_samples(uuid, text) to anon, authenticated;
grant execute on function public.add_portfolio_sample(uuid, text, text, text, text, text) to anon, authenticated;
grant execute on function public.delete_portfolio_sample(uuid, text, text) to anon, authenticated;
grant execute on function public.get_about_page_content() to anon, authenticated;
grant execute on function public.admin_update_about_page_content(uuid, text, text, text, text, text, text, text, text, text, text, text, text, text, text, text, text, text, text, text) to anon, authenticated;
grant execute on function public.list_advert_packages(boolean) to anon, authenticated;
grant execute on function public.admin_upsert_advert_package(uuid, text, text, text, text, text, text, text, text, double precision, integer, integer, text, boolean, integer) to anon, authenticated;
grant execute on function public.admin_delete_advert_package(uuid, text, text) to anon, authenticated;

-- Ensure PostgREST immediately refreshes its API schema cache
notify pgrst, 'reload schema';
