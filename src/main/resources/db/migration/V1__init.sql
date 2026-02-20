create sequence if not exists links_id_seq
    increment by 1
    start with 100000;

create table if not exists links
(
    id              bigint primary key default nextval('links_id_seq'),
    code            varchar(32) not null unique,
    long_url        text        not null,
    created_at      timestamptz not null,
    created_by      varchar(64),
    expires_at      timestamptz,
    disabled_at     timestamptz,
    redirect_status smallint    not null check (redirect_status in (301, 302, 307, 308)),
    is_custom       boolean     not null default false,
    metadata        jsonb
);

create index if not exists idx_links_expires_at on links (expires_at);

create table if not exists link_stats
(
    link_id         bigint primary key references links (id) on delete cascade,
    clicks_total    bigint      not null default 0,
    last_clicked_at timestamptz
);

create table if not exists idempotency_keys
(
    idempotency_key varchar(128) primary key,
    request_hash    varchar(64) not null,
    link_id         bigint references links (id) on delete cascade,
    created_at      timestamptz not null default now()
);
