(function () {
  var sql = [
    "alter table public.creator_earnings add column if not exists gift_id uuid references public.gifts(id) on delete set null;",
    "select column_name, data_type, is_nullable from information_schema.columns",
    " where table_schema='public' and table_name='creator_earnings' order by ordinal_position;"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN"; }
  b[0].click();
  return "SET+CLICKED";
})()
