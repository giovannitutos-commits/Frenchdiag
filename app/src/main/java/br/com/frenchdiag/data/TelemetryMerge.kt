package br.com.frenchdiag.data
/** A failed optional frame does not erase a recent successful sample or refresh its timestamp. */
fun mergeTelemetry(previous:Map<String,Reading>,incoming:Map<String,Reading>,now:Long):Map<String,Reading> {
 val next=previous.toMutableMap()
 incoming.forEach{(key,r)->val old=previous[key];val ttl=ReadingFreshness.limit(key)
  if(r.value==null && r.quality in setOf("unavailable","invalid") && old?.value?.isFinite()==true && now-old.time in 0..ttl)Unit else next[key]=r
 }
 return next.filterValues{now-it.time in 0..60000}
}
