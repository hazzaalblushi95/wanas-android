-- بند ٢٩٨ (gifts): إصلاح تريجر trg_gift_to_earning
-- التريجر private.gift_to_earning() بيكتب (creator_id, source, amount, note, gift_id)
-- في creator_earnings، والعمود gift_id ماكانش موجود → كل insert في gifts كان بيرجع 42703.
alter table public.creator_earnings
  add column if not exists gift_id uuid references public.gifts(id) on delete set null;
