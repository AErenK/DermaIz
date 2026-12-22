-- Dermaİz Uygulama İçi Bildirim Merkezi Tablosu
create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    title text not null,
    body text not null,
    type text not null default 'info', -- 'reviewed', 'new_case', 'reminder', 'info'
    record_id uuid null,
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

create index if not exists idx_notifications_user_created
    on public.notifications(user_id, created_at desc);

alter table public.notifications enable row level security;

create policy "Kullanıcı kendi bildirimlerini görebilir"
    on public.notifications for select
    using (auth.uid() = user_id);

create policy "Kullanıcı kendi bildirimlerini okundu yapabilir"
    on public.notifications for update
    using (auth.uid() = user_id);

create policy "Kimlik doğrulamalı bildirim ekleme"
    on public.notifications for insert
    with check (auth.role() = 'authenticated' or auth.role() = 'service_role');
