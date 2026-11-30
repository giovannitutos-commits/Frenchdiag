package br.com.frenchdiag.data

fun meterScaleValid(p:MeterSlot):Boolean = p.pointCount in 2..25 && p.minorTicks in 0..10 && p.segmentCount in 2..100 && (p.scalePoints.isEmpty() || (p.scalePoints.size in 2..25 && p.scalePoints.all{it.isFinite()} && p.scalePoints.zipWithNext().all{(a,b)->a<b} && p.min!=null && p.max!=null && p.scalePoints.first()>=p.min && p.scalePoints.last()<=p.max))
fun meterScaleValues(slot:MeterSlot,low:Double,high:Double):List<Double> = slot.scalePoints.ifEmpty{List(slot.pointCount){low+(high-low)*it/(slot.pointCount-1)}}
fun meterNeedleVisible(slot:MeterSlot):Boolean = slot.indicator in listOf("needle","both") || (slot.indicator=="auto" && slot.style in listOf("needle","numbered","sport","classic","rally","race_tacho","torque_rs","custom"))
fun meterFillVisible(slot:MeterSlot):Boolean = slot.indicator in listOf("fill","both") || (slot.indicator=="auto" && slot.style !in listOf("needle","numbered","sport","classic","rally","digital","text","lcd","torque_rs","custom"))
