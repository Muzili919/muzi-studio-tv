package studio.muzi.tv;
import android.app.AlarmManager;
import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import java.io.File;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlarmManager;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=22,manifest=Config.NONE)
public class HomeBootTest {
 @Test public void bootStartStaysOnUntilTheUserTurnsItOff() throws Exception {
  File dir=File.createTempFile("muzi-boot","dir");
  assertTrue(dir.delete());
  assertTrue(dir.mkdir());
  assertTrue(HomeBoot.enabled(dir));
  assertTrue(new File(dir, HomeBoot.FLAG).createNewFile());
  assertFalse(HomeBoot.enabled(dir));
 }
 @Test public void onlyRealBootBroadcastsOpenTheDesktop(){
  assertTrue(HomeBoot.bootAction(Intent.ACTION_BOOT_COMPLETED));
  assertTrue(HomeBoot.bootAction("android.intent.action.QUICKBOOT_POWERON"));
  assertTrue(HomeBoot.bootAction("com.htc.intent.action.QUICKBOOT_POWERON"));
  assertFalse(HomeBoot.bootAction("studio.muzi.tv.RELAUNCH"));
  assertFalse(HomeBoot.bootAction(null));
 }
 @Test public void api22RepeatsTheLaunchAndNewerAndroidDoesNot(){
  assertEquals(3, HomeBoot.followDelays(22).length);
  assertEquals(0, HomeBoot.followDelays(23).length);
  assertEquals(0, HomeBoot.followDelays(24).length);
 }
 @Test public void redirectListKeepsExistingServices(){
  assertEquals(HomeBoot.REDIRECT, HomeBoot.withRedirect(null));
  assertEquals(HomeBoot.REDIRECT, HomeBoot.withRedirect("  "));
  assertEquals("com.mitv.tvhome/.A:"+HomeBoot.REDIRECT, HomeBoot.withRedirect("com.mitv.tvhome/.A"));
  assertEquals(HomeBoot.REDIRECT, HomeBoot.withRedirect(HomeBoot.REDIRECT));
  assertTrue(HomeBoot.redirectListed(HomeBoot.withRedirect("com.mitv.tvhome/.A")));
 }
 @Test public void promptOnlyWhenApi22CannotBeTheHome(){
  assertTrue(HomeBoot.needsRedirectPrompt(22, true, false, false, false));
  assertFalse(HomeBoot.needsRedirectPrompt(22, true, true, false, false));
  assertFalse(HomeBoot.needsRedirectPrompt(22, true, false, true, false));
  assertFalse(HomeBoot.needsRedirectPrompt(22, false, false, false, false));
  assertFalse(HomeBoot.needsRedirectPrompt(22, true, false, false, true));
  assertFalse(HomeBoot.needsRedirectPrompt(23, true, false, false, false));
  assertFalse(HomeBoot.needsRedirectPrompt(24, true, false, false, false));
 }
 @Test public void bootOpensTheDesktopAndSchedulesFollowUps(){
  Application app=RuntimeEnvironment.getApplication();
  new File(app.getFilesDir(), HomeBoot.FLAG).delete();
  new BootReceiver().onReceive(app, new Intent(Intent.ACTION_BOOT_COMPLETED));
  Intent started=Shadows.shadowOf(app).getNextStartedActivity();
  assertEquals(app.getPackageName(), started.getComponent().getPackageName());
  assertEquals("studio.muzi.tv.MainActivity", started.getComponent().getClassName());
  AlarmManager alarms=(AlarmManager)app.getSystemService(Context.ALARM_SERVICE);
  assertEquals(3, Shadows.shadowOf(alarms).getScheduledAlarms().size());
  ShadowAlarmManager.ScheduledAlarm first=Shadows.shadowOf(alarms).getScheduledAlarms().get(0);
  assertTrue(Shadows.shadowOf(first.operation).isBroadcast());
  assertEquals(BootFollowReceiver.class.getName(), Shadows.shadowOf(first.operation).getSavedIntent().getComponent().getClassName());
 }
 @Test public void turnedOffBootDoesNothing() throws Exception {
  Application app=RuntimeEnvironment.getApplication();
  assertTrue(new File(app.getFilesDir(), HomeBoot.FLAG).createNewFile());
  new BootReceiver().onReceive(app, new Intent(Intent.ACTION_BOOT_COMPLETED));
  assertNull(Shadows.shadowOf(app).getNextStartedActivity());
  AlarmManager alarms=(AlarmManager)app.getSystemService(Context.ALARM_SERVICE);
  assertEquals(0, Shadows.shadowOf(alarms).getScheduledAlarms().size());
  new BootFollowReceiver().onReceive(app, new Intent());
  assertNull(Shadows.shadowOf(app).getNextStartedActivity());
 }
 @Test public void claimHomeUsesThisActivityWhenTheSystemAllowsTheWrite(){
  Application app=RuntimeEnvironment.getApplication();
  PackageManager pm=app.getPackageManager();
  ComponentName mine=new ComponentName(app.getPackageName(), "studio.muzi.tv.MainActivity");
  ResolveInfo info=new ResolveInfo();
  info.activityInfo=new ActivityInfo();
  info.activityInfo.packageName=mine.getPackageName();
  info.activityInfo.name=mine.getClassName();
  info.activityInfo.applicationInfo=new ApplicationInfo();
  Shadows.shadowOf(pm).addResolveInfoForIntent(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), info);
  assertTrue(HomeBoot.tryClaimHome(pm, mine));
 }
 @Test @Config(sdk=23)
 public void android6BootDoesNotScheduleFollowUps(){
  Application app=RuntimeEnvironment.getApplication();
  new File(app.getFilesDir(), HomeBoot.FLAG).delete();
  new BootReceiver().onReceive(app, new Intent(Intent.ACTION_BOOT_COMPLETED));
  assertNotNull(Shadows.shadowOf(app).getNextStartedActivity());
  AlarmManager alarms=(AlarmManager)app.getSystemService(Context.ALARM_SERVICE);
  assertEquals(0, Shadows.shadowOf(alarms).getScheduledAlarms().size());
 }
}
