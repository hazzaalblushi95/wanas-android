(function () {
  var sql = [
    "select jsonb_pretty(jsonb_agg(j order by j->>'t', j->>'cmd'))::text as out from (",
    " select jsonb_build_object('t',tablename,'cmd',cmd,",
    "   'pol',string_agg(policyname||'['||array_to_string(roles,',')||']','; '),",
    "   'expr',string_agg(coalesce(qual,'-')||' => '||coalesce(with_check,'-'),' ; ')) as j",
    " from pg_policies",
    " where schemaname='public' and tablename in ('creator_earnings','gifts','medals','content_reports','user_public_prefs','stories','follows','majlis_members','blocks','comments')",
    " group by tablename,cmd",
    ") s;"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN"; }
  b[0].click();
  return "SET+CLICKED";
})()
