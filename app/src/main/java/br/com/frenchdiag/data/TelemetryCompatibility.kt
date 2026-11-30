package br.com.frenchdiag.data

/** A narrow, response-driven compatibility rule; the original catalog remains unchanged. */
object TelemetryCompatibility {
    fun decode(profile:String,param:PsaParam,canonical:String,time:Long,softwareVersion:Int?=null):Reading? {
        if(profile==Tpms.PROFILE)return Tpms.decode(param,canonical,time)
        if(param.label==AutomaticTransmission.SELECTOR)return AutomaticTransmission.decode(profile,param,canonical,time)
        val definition=if(compactAdvance(profile,param,canonical))param.copy(end=10)else param
        return PsaDecoder.decode(definition,canonical,time,softwareVersion)
    }
    fun compactAdvance(profile:String,param:PsaParam,canonical:String):Boolean {
        if(profile!="MED17_4_4v2" || param.start!=8 || param.end!=12 || param.scale!=.375 || param.offset!= -36 || param.transform!=0)return false
        val commands=mapOf("Cyl.1Adv" to "22D60A","Cyl.2Adv" to "22D60B","Cyl.3Adv" to "22D60C","Cyl.4Adv" to "22D60D")
        if(commands[param.label]!=param.command)return false
        // Exactly service 62 + the matching two-byte DID + one data byte, not a missing arbitrary byte.
        return canonical.length==10 && canonical.startsWith("0462"+param.command.drop(2))
    }
}

object TelemetryCoverage {
    fun validCount(profile:PsaProfile,readings:Map<String,Reading>,now:Long):Int = profile.usable.distinctBy{it.label}.count{p->
        val r=readings[p.label]
        r!=null && now-r.time in 0..59999 && if(p.kind=="text")r.display.isNotBlank() && r.display!="—" else r.value?.isFinite()==true
    }
    fun total(profile:PsaProfile)=profile.usable.distinctBy{it.label}.size
}
