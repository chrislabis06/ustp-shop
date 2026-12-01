begin;

grant select on public.listings to anon, authenticated;
grant select (id, full_name) on public.profiles to anon, authenticated;

alter table public.listings enable row level security;

do $$
declare
  old_select_policy record;
begin
  for old_select_policy in
    select policyname
    from pg_policies
    where schemaname = 'public'
      and tablename = 'listings'
      and cmd in ('SELECT', 'ALL')
  loop
    execute format('drop policy %I on public.listings', old_select_policy.policyname);
  end loop;
end;
$$;

create policy "Active listings are public" on public.listings
  for select to anon, authenticated
  using (
    (
      status = 'active'
      and expires_at > now()
      and not public.is_blocked_with(owner_id)
    )
    or (select auth.uid()) = owner_id
    or public.is_admin()
  );

notify pgrst, 'reload schema';
commit;
