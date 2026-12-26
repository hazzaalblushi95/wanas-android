(function () {
  var sql = [
    "select jsonb_pretty(jsonb_build_object(",
    " 'fns', (select jsonb_agg(jsonb_build_object('name',p.proname,'src',left(p.prosrc,600)) order by p.proname) from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='private' and p.proname in ('m_can_self_insert','can_view_post','locked_for_me','can_view_story')),",
    " 'cons', (select jsonb_agg(jsonb_build_object('tbl',conrelid::regclass::text,'type',contype,'def',pg_get_constraintdef(oid)) order by 1) from pg_constraint where contype in ('f','c') and connamespace='public'::regnamespace and conrelid::regclass::text in ('creator_earnings','gifts','medals','content_reports','user_public_prefs','stories','follows','majlis_members','blocks','comments'))",
    "))::text as out;"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN"; }
  b[0].click();
  return "SET+CLICKED";
})()
