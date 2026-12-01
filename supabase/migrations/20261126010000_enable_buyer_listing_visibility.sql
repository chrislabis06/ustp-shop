begin;

grant select on public.listings to anon, authenticated;

drop policy if exists "Active listings are public" on public.listings;
create policy "Active listings are public" on public.listings
  for select to anon, authenticated
  using (
    (
      status in ('active', 'sold')
      and expires_at > now()
      and not public.is_blocked_with(owner_id)
    )
    or (select auth.uid()) = owner_id
    or public.is_admin()
  );

notify pgrst, 'reload schema';
commit;
