package br.com.frenchdiag.data

/** The selector and the engaged gear are independent signals. Never infer P or D from a gear number. */
object AutomaticTransmission {
    const val SELECTOR="AutoSelector"
    private val optionalProfiles=setOf("MED17_4_4","MED17_4_4v2","MEVD17_4_4")
    fun withSelector(profile:PsaProfile,enabled:Boolean=true):PsaProfile {
        if(!enabled || profile.name !in optionalProfiles || profile.usable.any{it.label==SELECTOR})return profile
        val selector=PsaParam(SELECTOR,"Automatic transmission selector (optional ECU signal)","22D4E7","",8,10,"integer","text",1.0,7,0,0,
            mapOf(0 to "P",1 to "R",2 to "N",3 to "D",6 to "M"),0,0,1)
        val params=profile.parameters.toMutableList();val index=params.indexOfFirst{it.label=="GearB"}.takeIf{it>=0} ?: 0
        params.add(index,selector);return profile.copy(parameters=params)
    }
    fun decode(profile:String,param:PsaParam,canonical:String,time:Long):Reading? {
        if(profile !in optionalProfiles || param.label!=SELECTOR || param.command!="22D4E7")return null
        val end=when {
            canonical.length==10 && canonical.startsWith("0462D4E7")->10
            canonical.length==12 && canonical.startsWith("0562D4E7")->12
            else->return null
        }
        val reading=PsaDecoder.decode(param.copy(end=end),canonical,time) ?: return null
        return if(reading.value?.toInt() in setOf(0,1,2,3,6))reading else Reading(null,"—",time)
    }
    fun unsupported(raw:String)=Obd.messages(raw).any{line->val it=if(line.length==8 && line.startsWith("03"))line.drop(2)else line;it.length==6 && it.startsWith("7F22") && it.takeLast(2) in setOf("11","12","31","7E","7F")}
    fun recognized(profile:PsaProfile,readings:Map<String,Reading>,now:Long):Boolean = profile.usable.any{p->
        if(!p.enums.values.containsAll(setOf("P","R","N","D")))false else {
            val r=readings[p.label];val value=r?.value
            if(r==null || value==null || !value.isFinite() || now-r.time !in 0..59999 || value!=value.toInt().toDouble())false else {
                val position=p.enums[value.toInt()]
                // Combined engine "Gear" fields also encode manual neutral/reverse; only P or D proves automatic there.
                if(p.label=="Gear")position in setOf("P","D") else position in setOf("P","R","N","D","M")
            }
        }
    }
    fun withoutOptionalSelector(profile:PsaProfile?)=profile?.let{p->p.copy(parameters=p.parameters.filter{it.label!=SELECTOR})}
    fun pinned(labels:List<String>,profile:PsaProfile?,enabled:Boolean):List<String> {
        if(!enabled || profile==null || labels.isEmpty())return labels
        val selector=profile.usable.firstOrNull{it.label==SELECTOR} ?: profile.usable.firstOrNull{it.enums.values.containsAll(setOf("P","R","N","D"))} ?: return labels
        if(selector.label in labels)return labels
        val index=labels.indexOfFirst{it in setOf("Gear","GearB","GearPos")}
        if(index<0)return labels
        return labels.toMutableList().apply{add(index,selector.label)}
    }
}
