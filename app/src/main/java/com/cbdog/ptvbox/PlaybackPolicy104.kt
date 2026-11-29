package com.cbdog.ptvbox

internal data class NextEpisode104(val session:String,val name:String,val number:Int?,val image:String,val title:String)

/** A recommendation is not a next episode: only the current ordered episode catalogue is eligible. */
internal object PlaybackPolicy104 {
    const val PREVIEW_MS=15_000L
    fun end(duration:Long,skip:Boolean,headSeconds:Int,tailSeconds:Int):Long {
        val tail=tailSeconds.coerceAtLeast(0)*1000L;val head=headSeconds.coerceAtLeast(0)*1000L
        return if(skip&&tail>0&&duration>tail+head)duration-tail else duration
    }
    fun session(work:Work?,episode:String)=work?.let{"${it.key}|${it.season}|$episode"}.orEmpty()
    fun next(work:Work?,episode:String,names:List<String>,series:SeriesMeta?=null):NextEpisode104? {
        if(work==null||work.kind!="tv"||work.provider=="live")return null
        val index=names.indexOfFirst{Identity.sameEpisode(it,episode)}
        if(index<0)return null
        val name=names.getOrNull(index+1)?:return null
        if(Identity.sameEpisode(name,episode))return null
        val number=Identity.episode(name)
        val meta=series?.episodes?.firstOrNull{it.season==work.season&&it.number==number}
        if(meta?.pending==true)return null
        return NextEpisode104(session(work,episode),name,number,meta?.still?.ifBlank{null}?:work.backdrop.ifBlank{work.poster},meta?.title.orEmpty())
    }
    fun remaining(position:Long,duration:Long)=if(duration>0)(duration-position).coerceAtLeast(0)else Long.MAX_VALUE
    fun inWindow(position:Long,duration:Long)=duration>0&&position>=0&&remaining(position,duration)<=PREVIEW_MS
    fun completed(position:Long,duration:Long)=if(duration>0)((PREVIEW_MS-remaining(position,duration)).toFloat()/PREVIEW_MS).coerceIn(0f,1f)else 0f
    fun seconds(position:Long,duration:Long)=((remaining(position,duration).coerceAtMost(PREVIEW_MS)+999)/1000).toInt()
    fun pollDelay(position:Long,duration:Long,speed:Float):Long {
        val until=remaining(position,duration)-PREVIEW_MS
        return if(until>0)(until/speed.coerceAtLeast(.1f)).toLong().coerceIn(16,1000)else 250L
    }
}
