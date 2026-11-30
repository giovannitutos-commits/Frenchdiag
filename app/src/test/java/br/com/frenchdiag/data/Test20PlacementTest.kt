package br.com.frenchdiag.data
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import br.com.frenchdiag.FrenchDiagApplication
import br.com.frenchdiag.car.CarRuntime
@RunWith(RobolectricTestRunner::class)
@Config(application=br.com.frenchdiag.car.CarTestApplication::class,sdk=[34])
class Test20PlacementTest {
 @Test fun layoutsRoundTripBothPlacementsAndMigrateOlderFiles(){
  val s=DashboardState(shift=ShiftSettings(enabled=true,portraitRpm=RpmPlacement("left",true),landscapeRpm=RpmPlacement("right",false)))
  val encoded=LayoutFileCodec.encode(LayoutFileCodec.snapshot(s))
  assertEquals(s.shift,LayoutFileCodec.decode(encoded).shift)
  val legacy=org.json.JSONObject(encoded);legacy.getJSONObject("shift").remove("portraitRpm");legacy.getJSONObject("shift").remove("landscapeRpm")
  val migrated=LayoutFileCodec.decode(legacy.toString()).shift
  assertEquals(RpmPlacement(),migrated.portraitRpm);assertEquals(RpmPlacement(),migrated.landscapeRpm)
  val invalid=org.json.JSONObject(encoded);invalid.getJSONObject("shift").getJSONObject("portraitRpm").put("alignment","outside")
  try{LayoutFileCodec.decode(invalid.toString());fail("invalid position accepted")}catch(_:IllegalArgumentException){}
 }
 @Test fun modelPersistsOrientationPositionsAcrossRecreationAndLayoutImport(){
  val app=RuntimeEnvironment.getApplication() as FrenchDiagApplication
  app.getSharedPreferences("settings",0).edit().clear().commit()
  val first=CarRuntime(app);val p=RpmPlacement("left",true);val l=RpmPlacement("right",false)
  first.model.configureShift(ShiftSettings(enabled=true,portraitRpm=p,landscapeRpm=l))
  first.close()
  val second=CarRuntime(app)
  try {
   assertEquals(p,second.model.state.value.shift.portraitRpm);assertEquals(l,second.model.state.value.shift.landscapeRpm)
   val layout=second.model.savedLayout();second.model.configureShift(ShiftSettings())
   second.model.applySavedLayout(layout)
   assertEquals(p,second.model.state.value.shift.portraitRpm);assertEquals(l,second.model.state.value.shift.landscapeRpm)
  }finally{second.close()}
  val third=CarRuntime(app);try{assertEquals(p,third.model.state.value.shift.rpmPlacement(false));assertEquals(l,third.model.state.value.shift.rpmPlacement(true))}finally{third.close()}
 }
}
