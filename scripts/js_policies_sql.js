(function () {
  var sql = [
    "select tablename, cmd, string_agg(policyname || ' [' || array_to_string(roles,',') || ']' , ' ;; ') as policies,",
    " string_agg(coalesce(qual,'-') || ' => ' || coalesce(with_check,'-'), ' ;; ') as exprs",
    "from pg_policies",
    "where schemaname='public' and tablename in ('creator_earnings','gifts','medals','content_reports','user_public_prefs','stories','follows','majlis_members','blocks','comments')",
    "group by 1,2 order by 1,2;"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN len=" + m.getValue().length; }
  b[0].click();
  return "SET+CLICKED len=" + m.getValue().length;
})()
