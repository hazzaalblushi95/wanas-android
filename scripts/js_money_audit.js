(function () {
  var sql = [
    "with money_cols as (",
    "  select c.table_name, c.column_name, c.data_type",
    "  from information_schema.columns c",
    "  where c.table_schema = 'public'",
    "    and c.column_name ~* '(amount|balance|points|credit|price|wallet|egp|token|earning|total)'",
    "    and c.data_type in ('numeric','integer','bigint','double precision','real','money')",
    "), pol as (",
    "  select tablename, bool_or(cmd='INSERT') as ci, bool_or(cmd='UPDATE') as cu",
    "  from pg_policies where schemaname='public' and 'authenticated' = any(roles) group by tablename",
    "), chk as (",
    "  select conrelid::regclass::text as tbl, pg_get_constraintdef(oid) as def",
    "  from pg_constraint where contype='c' and connamespace='public'::regnamespace",
    ")",
    "select jsonb_pretty(jsonb_agg(jsonb_build_object(",
    "  'tbl', m.table_name, 'col', m.column_name, 'type', m.data_type,",
    "  'ins', coalesce(p.ci,false), 'upd', coalesce(p.cu,false),",
    "  'checks', coalesce((select string_agg(k.def,'; ') from chk k where k.tbl = m.table_name),'-')",
    " ) order by 1,2))::text as out",
    "from money_cols m left join pol p on p.tablename = m.table_name;"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN"; }
  b[0].click();
  return "SET+CLICKED";
})()
