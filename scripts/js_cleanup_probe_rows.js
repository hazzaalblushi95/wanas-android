(function () {
  var sql = [
    "delete from public.content_reports where id = '18b6c449-ec74-42cf-8adb-ccbc4cc8979b' and reporter_id = 'e6489338-db73-4651-a717-da6781814cc8';",
    "delete from public.user_public_prefs where user_id = 'e6489338-db73-4651-a717-da6781814cc8' and prefs = '{}'::jsonb;",
    "select (select count(*) from public.content_reports where id = '18b6c449-ec74-42cf-8adb-ccbc4cc8979b') as cr_left,",
    "       (select count(*) from public.user_public_prefs where user_id = 'e6489338-db73-4651-a717-da6781814cc8') as upp_left,",
    "       (select count(*) from public.medals where medal = 'ci_probe') as medal_left,",
    "       (select count(*) from public.stories where media_url like '%ci-probe-305%') as story_left,",
    "       (select count(*) from public.comments where body like 'ci-probe-%') as comment_left;"
  ].join("\n");
  var m = window.monaco && window.monaco.editor.getModels()[0];
  if (!m) { return "NO_MONACO"; }
  m.setValue(sql);
  var b = [].slice.call(document.querySelectorAll("button")).filter(function (x) { return /Run Ctrl/.test(x.textContent || ""); });
  if (!b.length) { return "NO_RUN"; }
  b[0].click();
  return "SET+CLICKED";
})()
