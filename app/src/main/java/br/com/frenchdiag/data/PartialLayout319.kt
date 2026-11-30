package br.com.frenchdiag.data

enum class LayoutPart { POSITIONS, SIZES, APPEARANCE }
fun restorePanelPart(c:PanelConfig,part:LayoutPart):PanelConfig = when(part){
 LayoutPart.POSITIONS->c.copy(shiftPosition=-1)
 LayoutPart.SIZES->c.copy(sizes=emptyMap(),textSizes=emptyMap(),spans=emptyMap(),sizeLocks=emptySet(),fontSize=16)
 LayoutPart.APPEARANCE->c.copy(styles=emptyMap(),dense=true,shortLabels=true,showUnits=true,showExtrema=true,extremaVisible=emptyMap())
}
fun restoreMeterPart(c:MeterSettings,part:LayoutPart,landscape:Boolean):MeterSettings {
 val board=c.forOrientation324(landscape)
 val slots=board.slots.mapIndexed{i,s->when(part){
 LayoutPart.POSITIONS->s.withPlacement(s.placement(i,board.slots.size,landscape).let{old->defaultMeterPlacement(i,board.slots.size,landscape).copy(width=old.width,height=old.height)},landscape).let{if(landscape)it.copy(minLandscape=null,maxLandscape=null,minX=0f,minY=.94f,maxX=1f,maxY=.94f)else it.copy(minPortrait=null,maxPortrait=null,minX=0f,minY=.94f,maxX=1f,maxY=.94f)}
 LayoutPart.SIZES->s.withPlacement(s.placement(i,board.slots.size,landscape).copy(width=defaultMeterPlacement(i,board.slots.size,landscape).width,height=defaultMeterPlacement(i,board.slots.size,landscape).height),landscape).copy(size=1f,valueSp=0,titleSp=14,unitSp=13,extremaSp=10,iconScale=1f,imageScale=1f,scaleSize=1f,thickness=1f)
 LayoutPart.APPEARANCE->MeterSlot(s.parameter).copy(showVacuum=s.showVacuum,vacuumReferenceMbar=s.vacuumReferenceMbar,portraitPlacement=s.portraitPlacement,landscapePlacement=s.landscapePlacement,minPortrait=s.minPortrait,maxPortrait=s.maxPortrait,minLandscape=s.minLandscape,maxLandscape=s.maxLandscape,size=s.size,valueSp=s.valueSp,titleSp=s.titleSp,unitSp=s.unitSp,extremaSp=s.extremaSp,min=s.min,max=s.max,colors=s.colors,maxColor=s.maxColor,imageData=s.imageData,custom=s.custom)
 }}
 return c.withOrientation324(board.copy(slots=slots),landscape)
}
