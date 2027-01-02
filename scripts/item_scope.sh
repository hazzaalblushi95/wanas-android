#!/usr/bin/env bash
# نطاق ران البند (قرار main، ٢٨/١٢): ران البند بيشغّل كلاسات البند + دخان ثابت،
# والران الكامل (السويت كله) مرة كل يوم.
#
# المصدر: scripts/current_item.txt
#   ITEM=133
#   CLASSES=app.wanas.WhoReactedTest          (أو CLASSES=full للسويت كله)
#
# INSTR_FULL=1 بيغلب الملف — ده اللي الران الليلي بيستخدمه.
#
# الدخان الثابت اللي مبيتشالش أبدًا في ران بند:
#   الدخول والبوابة والموجز واللقطات = جوب screenshots + verify-shots (مش كلاسات)
#   ٤٤dp = app.wanas.TouchTargetTest
#   LTR audit = خطوة python في جوب build
# فاللي بيتشال هو اختبارات البنود التانية بس.

ITEM_FILE="${ITEM_FILE:-scripts/current_item.txt}"

ITEM="$(grep -m1 '^ITEM=' "$ITEM_FILE" 2>/dev/null | cut -d= -f2- | tr -d '\r')"
CLASSES="$(grep -m1 '^CLASSES=' "$ITEM_FILE" 2>/dev/null | cut -d= -f2- | tr -d '\r')"
ITEM="${ITEM:-unknown}"
# فاضي أو smoke = دخان بس (TouchTargetTest). full = السويت كله. غير كده = قائمة كلاسات البند.
CLASSES="${CLASSES:-smoke}"
[ "${INSTR_FULL:-0}" = "1" ] && CLASSES="full"

SMOKE_CLASS="app.wanas.TouchTargetTest"

# السويت الكامل — المصدر الوحيد للقائمة (instrumentation.sh بيقرا منها)
FULL_CLASSES="app.wanas.TypingTest,app.wanas.ComposerTest,app.wanas.UploadQueueTest,app.wanas.OfflineQueueUiTest,app.wanas.ThanksCardTest,app.wanas.MediaQueueTest,app.wanas.VideoQualityTest,app.wanas.VideoPrepTest,app.wanas.CreatorTest,app.wanas.MedalsTest,app.wanas.ModerationTest,app.wanas.LinksTest,app.wanas.AppUpdateTest,app.wanas.MaintenanceTest,app.wanas.CrashReportTest,app.wanas.FriendsTest,app.wanas.MutedWordsTest,app.wanas.MotionTest,app.wanas.TouchTargetTest,app.wanas.SoundGuardTest,app.wanas.WhoReactedTest,app.wanas.VideoPlayerTest,app.wanas.VideoFilterTest,app.wanas.VideoActionsTest,app.wanas.VideoPullRefreshTest,app.wanas.VideoSeekTest,app.wanas.CouncilStageTest,app.wanas.IncomingCallTest,app.wanas.ChatAttachTest,app.wanas.PushTokenTest,app.wanas.ProfileExtrasTest,app.wanas.FriendsTest,app.wanas.RtlDirectionTest,app.wanas.BadgesTest,app.wanas.PinLockTest,app.wanas.NotificationSoundTest,app.wanas.VideoOptionsTest,app.wanas.RemixSheetTest,app.wanas.RemixComposerTest,app.wanas.SoundAssetsTest,app.wanas.ImageAssetsTest,app.wanas.FontAssetsTest,app.wanas.RemixComposeTest,app.wanas.ReactionBurstTest,app.wanas.ReanimatedPortTest,app.wanas.StoryEffectsTest,app.wanas.FxShaderTest,app.wanas.ReactionPickerTest,app.wanas.AiCaptionTest,app.wanas.AlertSealTest,app.wanas.AttachmentBagTest,app.wanas.AudiencePickerTest,app.wanas.CallHostTest,app.wanas.CallRoomTest,app.wanas.ChatBackdropTest,app.wanas.ChatUnlockTest,app.wanas.ChatVideoTest,app.wanas.ClipPlayerTest,app.wanas.CommentMediaTest,app.wanas.ScreenIntegrityTest,app.wanas.IconSwapTest,app.wanas.MusicComponentsTest,app.wanas.NotifStampTest,app.wanas.DownloadBarTest,app.wanas.DownloadPrivacyTest,app.wanas.EmojiPickerTest,app.wanas.FeelingsSheetTest,app.wanas.FxCanvasWireTest,app.wanas.FxOverlaysTest,app.wanas.ChatsScaleTest,app.wanas.TabRenderTest,app.wanas.GifPickerTest,app.wanas.HighlightsStripTest,app.wanas.ImageCropperTest,app.wanas.LaunchScreenTest,app.wanas.LaunchSplashTest,app.wanas.LiveRoomTest,app.wanas.LiveGuestsTest,app.wanas.LiveOverlayTest,app.wanas.MajlisRoomTest,app.wanas.MediaFiltersTest,app.wanas.MentionSuggestTest,app.wanas.MessageLockTest,app.wanas.MfaGateTest,app.wanas.ModCaseCardTest,app.wanas.ModNoticeTest,app.wanas.OnThisDayCardTest,app.wanas.ParallaxScrollViewTest,app.wanas.PollBoxTest,app.wanas.PostTagsTest,app.wanas.PostTemplatesTest,app.wanas.PrayerIconTest,app.wanas.PremiumUiTest,app.wanas.ProfilePhotoActionsTest,app.wanas.QuickVoiceCommentTest,app.wanas.QuietMoonTest"

scope_label() {
  if [ "$CLASSES" = "full" ]; then echo "full"; else echo "item"; fi
}

run_classes() {
  if [ "$CLASSES" = "full" ]; then
    echo "$FULL_CLASSES"
    return
  fi
  if [ -z "$CLASSES" ] || [ "$CLASSES" = "smoke" ]; then
    echo "$SMOKE_CLASS"
    return
  fi
  case ",$CLASSES," in
    *",$SMOKE_CLASS,"*) echo "$CLASSES" ;;
    *) echo "$CLASSES,$SMOKE_CLASS" ;;
  esac
}

# in_scope <ClassName> — هل الكلاس ده بيشتغل في الران الحالي؟
in_scope() {
  if [ "$CLASSES" = "full" ]; then return 0; fi
  local want="$1"
  case ",$(run_classes)," in
    *",$want,"*) return 0 ;;
    *) return 1 ;;
  esac
}
