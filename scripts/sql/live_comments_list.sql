-- live_comments_list — قايمة تعليقات بث واحد، للقراءة بس، وبث لسه شغال.
--
-- ليه دالة security definer؟ لأن قراءة التعليقات من عميل تاني محتاجة قراءة profiles
-- لصاحب التعليق، وRLS على profiles مابتسمحش بده لكل الناس. الدالة بتقرا الحاجات
-- المحدودة دي بس (٤٠ صف، أعمدة محدودة، لبث حالته live) وبترجّعها للمستخدم المسجّل.
--
-- ممنوع: anon · public. مسموح: authenticated · service_role.

create or replace function public.live_comments_list(p_session uuid)
returns table (
    id uuid,
    body text,
    created_at timestamptz,
    user_id uuid,
    display_name text,
    username text,
    avatar_url text
)
language sql
stable
security definer
set search_path = ''
as $$
    select c.id,
           c.body,
           c.created_at,
           c.user_id,
           p.display_name,
           p.username,
           p.avatar_url
    from public.live_comments c
    join public.live_sessions s on s.id = c.session_id
    left join public.profiles p on p.id = c.user_id
    where c.session_id = p_session
      and s.status = 'live'
    order by c.created_at desc
    limit 40
$$;

revoke all on function public.live_comments_list(uuid) from public, anon;
grant execute on function public.live_comments_list(uuid) to authenticated, service_role;
