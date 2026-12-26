(function () {
  var sql = [
    "select jsonb_pretty(jsonb_build_object(",
    " 'fns', (select jsonb_agg(jsonb_build_object('name',p.proname,'args',pg_get_function_identity_arguments(p.oid),'secdef',p.prosecdef,'src',left(p.prosrc,1500)) order by p.proname)",
    "          from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname in ('public','private') and p.proname ~* 'withdraw'),",
    " 'grants', (select jsonb_agg(jsonb_build_object('grantee',g.grantee,'priv',g.privilege_type) order by g.grantee,g.privilege_type)",
    "          from information_schema.role_table_grants g where g.table_schema='public' and g.table_name='withdraw_requests')",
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
