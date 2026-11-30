package br.com.frenchdiag.ui
import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import br.com.frenchdiag.MainActivity
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34],qualifiers="pt-rBR-w393dp-h852dp-port-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Introduction317Test {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 private fun capture(name:String){rule.waitForIdle();rule.runOnIdle{
  val v=android.view.inspector.WindowInspector.getGlobalWindowViews().last{it.isShown && it.width>0}
  val b=android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888);v.draw(android.graphics.Canvas(b));val f=java.io.File(System.getProperty("screenshotDir"),name);f.parentFile?.mkdirs();f.outputStream().use{b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)};b.recycle()
 }}
 @Test fun firstRunIncludesGuideContentsAndInteractiveMapFindsCluster(){
  val pages=introductionPages(true);assertEquals(15,pages.size)
  introSteps.forEach{topic->assertTrue("Missing guide topic ${topic.title}",pages.any{it.content==topic})}
  rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals("Bem-vindo ao FrenchDiag");capture("intro317-welcome.png")
  rule.onNodeWithTag("intro_next").performClick()
  rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals("Conecte o carro");capture("intro317-connect.png")
  rule.onNodeWithTag("intro_destination_1").performScrollTo().performClick()
  rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals("Monte seu Cluster");capture("intro317-cluster.png")
  rule.onNodeWithTag("intro_next").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
 }
 @Test fun savedFirstRunStepSurvivesActivityRecreation(){
  rule.onNodeWithTag("intro_next").performClick()
  rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals("Conecte o carro")
  rule.activityRule.scenario.recreate()
  rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals("Conecte o carro")
 }
 @Test fun skipAndFinishPersistAndCompletedOlderUsersAreNotForcedBack(){
  val prefs=rule.activity.getSharedPreferences("welcome",0)
  rule.runOnIdle{prefs.edit().clear().commit()}
  var finished=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){IntroScreen(firstRun=true){IntroPreferences(rule.activity).finish();finished++}}}}
  rule.onNodeWithTag("skip_intro").performClick()
  rule.runOnIdle{assertTrue(IntroPreferences(rule.activity).complete);prefs.edit().clear().commit()}
  repeat(introductionPages(true).size){rule.onNodeWithTag("intro_next").performClick()}
  rule.runOnIdle{assertEquals(2,finished);assertTrue(IntroPreferences(rule.activity).complete);prefs.edit().putBoolean("introComplete",true).putInt("guideVersion",1).commit();assertTrue(IntroPreferences(rule.activity).complete)}
 }
 @Test fun guideKeepsDockOrderAndHasDirectTopicNavigation(){
  var finished=0
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Claro",false){IntroScreen{finished++}}}}
  val pages=introductionPages(false);assertEquals(introSteps,pages.map{it.content});assertEquals(pages.map{it.content.destination}.sorted(),pages.map{it.content.destination})
  rule.onNodeWithTag("guide_topics").performClick()
  rule.onNodeWithTag("intro_topic_3").performScrollTo().performClick()
  rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals(pages[3].content.title)
  rule.onNodeWithTag("intro_back").performClick()
  rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals(pages[2].content.title);capture("intro317-guide-light.png")
  rule.onNodeWithTag("skip_intro").performClick();assertEquals(1,finished)
 }
 @Test fun existingUsersCanReplayFullIntroductionFromTheGuide(){
  rule.runOnUiThread{rule.activity.setContent{FrenchDiagTheme("Escuro",false){IntroScreen{}}}}
  rule.onNodeWithTag("intro_replay_full").performScrollTo().performClick()
  rule.onNodeWithTag("intro_title").performScrollTo().assertTextEquals("Bem-vindo ao FrenchDiag")
  rule.onNodeWithTag("intro_progress").assertTextEquals("1 / 15")
 }
 @Test @Config(qualifiers="pt-rBR-w852dp-h393dp-land-mdpi") fun landscapeKeepsNavigationVisibleWhileContentScrolls(){
  rule.onNodeWithTag("intro_next").assertIsDisplayed().assertHeightIsAtLeast(48.dp).performClick()
  rule.onNodeWithTag("intro_route").performScrollTo().assertIsDisplayed()
  rule.onNodeWithTag("intro_next").assertIsDisplayed();capture("intro317-landscape.png")
 }
}
