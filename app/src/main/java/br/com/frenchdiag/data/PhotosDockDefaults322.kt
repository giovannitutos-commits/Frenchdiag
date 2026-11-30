package br.com.frenchdiag.data
/** Apply the requested new dock once; later user choices are preserved. */
internal fun applyPhotosDock322(prefs:android.content.SharedPreferences){
 if(prefs.getBoolean("photos_dock_323",false))return
 val appearance=AppearanceCodec.decode(prefs.getString("appAppearance",null)).copy(dockStyle="PHOTOS",dockCompact=true,dockLabels=true)
 prefs.edit().putString("appAppearance",AppearanceCodec.encode(appearance)).putBoolean("photos_dock_323",true).commit()
}
