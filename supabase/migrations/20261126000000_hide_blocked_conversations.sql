begin;

drop policy if exists "Conversation members can read conversations" on public.conversations;
create policy "Conversation members can read conversations" on public.conversations
  for select to authenticated using (
    public.is_admin() or (
      (select auth.uid()) in (buyer_id, seller_id)
      and not public.is_blocked_with(case when (select auth.uid()) = buyer_id then seller_id else buyer_id end)
    )
  );

drop policy if exists "Conversation members can read messages" on public.messages;
create policy "Conversation members can read messages" on public.messages
  for select to authenticated using (
    exists (
      select 1 from public.conversations conversation
      where conversation.id = conversation_id
        and (public.is_admin() or (
          (select auth.uid()) in (conversation.buyer_id, conversation.seller_id)
          and not public.is_blocked_with(case when (select auth.uid()) = conversation.buyer_id
            then conversation.seller_id else conversation.buyer_id end)
        ))
    )
  );

commit;
