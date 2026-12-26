(function () {
  var sql = [
    "-- ١) مبلغ الهدية: قيم محددة بس (القيد على الكتابات الجديدة فقط)",
    "alter table public.gifts drop constraint if exists gifts_amount_allowed;",
    "alter table public.gifts add constraint gifts_amount_allowed check (amount in (1,5,10,25,50,100)) not valid;",
    "-- ٢) الهدية لازم تكون على بوست موجود",
    "alter table public.gifts drop constraint if exists gifts_post_id_fkey;",
    "alter table public.gifts add constraint gifts_post_id_fkey foreign key (post_id) references public.posts(id) on delete cascade not valid;",
    "-- ٣) تأكيد",
    "select conname, pg_get_constraintdef(oid) as def from pg_constraint",
    " where conrelid = 'public.gifts'::regclass and contype in ('c','f') order by conname;"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN"; }
  b[0].click();
  return "SET+CLICKED";
})()
