(function () {
  var sql = [
    "select jsonb_pretty(jsonb_agg(jsonb_build_object('tbl',c.relname,'trg',t.tgname,'fn',p.proname,'def',pg_get_triggerdef(t.oid),'src',left(p.prosrc,900)) order by c.relname,t.tgname))::text as out",
    "from pg_trigger t",
    "join pg_class c on c.oid = t.tgrelid",
    "join pg_proc p on p.oid = t.tgfoid",
    "where not t.tgisinternal and c.relname in ('gifts','creator_earnings');"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN"; }
  b[0].click();
  return "SET+CLICKED";
})()
