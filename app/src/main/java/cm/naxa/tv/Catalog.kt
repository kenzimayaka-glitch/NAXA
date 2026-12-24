package cm.naxa.tv

data class Programme(val name:String,val kind:String,val url:String,val until:Long,val id:String="",val open:Boolean=false)
fun List<Programme>.available(tab:Int, query:String, now:Long) = filter {
    it.kind in listOf("replay","tv","radio") && it.until > now &&
    it.url.startsWith("https://") && it.name.contains(query.trim(),true) &&
    (tab==0 || it.kind==listOf("","replay","tv","radio").getOrNull(tab))
}
