(function () {
  var sql = [
    "select c.relname as tbl, c.relrowsecurity as rls,",
    " string_agg(a.attname || ':' || format_type(a.atttypid, a.atttypmod) || case when a.attnotnull then '!' else '' end, ', ' order by a.attnum) as cols",
    "from pg_class c",
    "join pg_namespace n on n.oid = c.relnamespace",
    "join pg_attribute a on a.attrelid = c.oid and a.attnum > 0 and not a.attisdropped",
    "where n.nspname = 'public'",
    "  and c.relname in ('creator_earnings','gifts','medals','content_reports','user_public_prefs','stories','follows','majlis_members','blocks','comments')",
    "group by 1,2 order by 1;"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  return "SET len=" + m.getValue().length;
})()
