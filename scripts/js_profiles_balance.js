(function () {
  var sql = [
    "select string_agg(column_name, ', ' order by ordinal_position) as balance_cols",
    "from information_schema.columns",
    "where table_schema='public' and table_name='profiles'",
    " and (column_name ilike '%balance%' or column_name ilike '%point%' or column_name ilike '%credit%' or column_name ilike '%wallet%' or column_name ilike '%egp%' or column_name ilike '%earning%' or column_name ilike '%gift%');"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN"; }
  b[0].click();
  return "SET+CLICKED";
})()
