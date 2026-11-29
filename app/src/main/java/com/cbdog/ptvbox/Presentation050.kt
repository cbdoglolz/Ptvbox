package com.cbdog.ptvbox

import androidx.compose.runtime.*
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/** Derived artwork/ratings cache; stable work, favorites and progress identities are never rewritten. */
data class Presentation050(val poster:String="",val backdrop:String="",val logo:String="",val ratings:Map<String,Work?> = emptyMap()) {
 fun json()=JSONObject().put("poster",poster).put("backdrop",backdrop).put("logo",logo).put("ratings",JSONObject().apply{ratings.forEach{(p,w)->put(p,w?.json()?:JSONObject.NULL)}})
 companion object {
  fun from(j:JSONObject):Presentation050 {val r=j.optJSONObject("ratings")?:JSONObject();return Presentation050(j.optString("poster"),j.optString("backdrop"),j.optString("logo"),r.keys().asSequence().associateWith{p->r.optJSONObject(p)?.let(Work::from)})}
  fun image(j:JSONObject,type:String,chineseOnly:Boolean):String {val rows=j.optJSONArray(type)?.objects().orEmpty().filter{it.optString("file_path").startsWith('/')};val chinese=rows.filter{it.optString("iso_639_1")=="zh"};val pool=chinese.ifEmpty{if(chineseOnly)emptyList()else rows.filter{it.optString("iso_639_1") in listOf("en","null","")}};return pool.sortedWith(compareByDescending<JSONObject>{it.optDouble("vote_average")}.thenByDescending{it.optInt("width")}).firstOrNull()?.optString("file_path")?.let{"https://image.tmdb.org/t/p/${if(type=="logos")"w500"else if(type=="posters")"w342"else"w1280"}${if(type=="logos"&&it.endsWith(".svg"))it.removeSuffix(".svg")+".png"else it}"}.orEmpty() }
 }
}

/** Per-work keyed Compose state so updating one work never invalidates unrelated poster cards. */
class PresentationStore104 {
 private val items=ConcurrentHashMap<String,MutableState<Presentation050?>>()
 private val ratings=ConcurrentHashMap<String,MutableState<Map<String,Work?>?>>()
 private val listeners=java.util.concurrent.CopyOnWriteArrayList<(String)->Unit>()
 fun addListener(l:(String)->Unit){listeners.add(l)}
 fun removeListener(l:(String)->Unit){listeners.remove(l)}
 private fun notifyKey(key:String){for(l in listeners)l(key)}
 private fun itemSlot(key:String)=items.computeIfAbsent(key){mutableStateOf(null)}
 private fun ratingSlot(key:String)=ratings.computeIfAbsent(key){mutableStateOf(null)}
 fun presentationState(key:String):State<Presentation050?> = itemSlot(key)
 fun ratingsState(key:String):State<Map<String,Work?>?> = ratingSlot(key)
 fun peekPresentation(key:String):Presentation050? = items[key]?.value
 fun peekRatings(key:String):Map<String,Work?>? = ratings[key]?.value
 fun updatePresentation(key:String,value:Presentation050){
  val pSlot=itemSlot(key);val changedP=pSlot.value!=value;if(changedP)pSlot.value=value
  val rSlot=ratingSlot(key);val changedR=rSlot.value!=value.ratings;if(changedR)rSlot.value=value.ratings
  if(changedP||changedR)notifyKey(key)
 }
 fun updateRatings(key:String,value:Map<String,Work?>){
  val rSlot=ratingSlot(key);if(rSlot.value!=value){rSlot.value=value;notifyKey(key)}
 }
 fun mergeRatings(key:String,entries:Map<String,Work?>){
  val rSlot=ratingSlot(key);val next=rSlot.value.orEmpty()+entries
  if(rSlot.value!=next){rSlot.value=next;notifyKey(key)}
 }
 fun removePresentation(key:String){items[key]?.value=null}
 fun snapshotPresentations():Map<String,Presentation050> = items.entries.mapNotNull{(k,v)->v.value?.let{k to it}}.toMap()
 fun snapshotRatings():Map<String,Map<String,Work?>> = ratings.entries.mapNotNull{(k,v)->v.value?.let{k to it}}.toMap()
 fun replacePresentations(map:Map<String,Presentation050>){items.keys.filter{it !in map}.forEach{items[it]?.value=null};map.forEach{(k,v)->updatePresentation(k,v)}}
 fun replaceRatings(map:Map<String,Map<String,Work?>>){ratings.keys.filter{it !in map}.forEach{ratings[it]?.value=null};map.forEach{(k,v)->updateRatings(k,v)}}
}

class PresentationQueue050(private val model:PtvModel){
 private data class RequestItem(val work:Work,val generation:Int)
 private val lock=Any()
 private val pending=LinkedHashSet<String>()
 private val backlog=ArrayDeque<RequestItem>()
 private val signal=Channel<Unit>(Channel.CONFLATED)
 private val generation=AtomicInteger(0)
 private val writeCount=AtomicInteger(0)
 @Volatile private var tableReady=false

 init {
  repeat(2){
   model.viewModelScope.launch{
    for(_sig in signal){
     while(true){
      val next=pollNext()?:break
      val key=next.work.ratingViewKey
      try{
       if(next.generation==generation.get())resolve(next.work,next.generation)
      }catch(e:CancellationException){throw e}catch(_:Exception){}finally{
       synchronized(lock){pending.remove(key)}
      }
     }
    }
   }
  }
 }

 fun advanceGeneration(){
  generation.incrementAndGet()
  synchronized(lock){
   backlog.clear()
   pending.clear()
  }
 }

 fun request(w:Work,priority:Boolean=false){
  if(w.provider.startsWith("site_")||w.provider=="live")return
  val key=w.ratingViewKey
  val gen=generation.get()
  var enqueued=false
  synchronized(lock){
   if(pending.add(key)){
    val item=RequestItem(w,gen)
    if(priority)backlog.addFirst(item)else backlog.addLast(item)
    while(backlog.size>64){
     val dropped=backlog.removeLast()
     pending.remove(dropped.work.ratingViewKey)
    }
    enqueued=true
   }
  }
  if(enqueued)signal.trySend(Unit)
 }

 private fun pollNext():RequestItem? = synchronized(lock){
  val currentGen=generation.get()
  while(backlog.isNotEmpty()){
   val item=backlog.removeFirst()
   if(item.generation==currentGen)return item
   pending.remove(item.work.ratingViewKey)
  }
  null
 }

 private fun signature(w:Work)="match102|${w.title}|${w.original}|${w.aliases.joinToString("|").hashCode()}|${w.year}|${w.season}|"+listOf(model.tmdbConfigured.toString(),"douban","tmdb").joinToString("|"){p->if(p in listOf("douban","tmdb"))model.db.prefs.getString(model.metadata.ratingStorageKey(w,p),"").orEmpty()else p}

 private fun table(){
  if(tableReady)return
  synchronized(this){
   if(!tableReady){
    model.db.writableDatabase.execSQL("CREATE TABLE IF NOT EXISTS presentation_v5(k TEXT PRIMARY KEY,j TEXT NOT NULL,stamp INTEGER NOT NULL,signature TEXT NOT NULL)")
    tableReady=true
   }
  }
 }

 suspend fun invalidate(w:Work){
  withContext(Dispatchers.IO){table();model.db.writableDatabase.delete("presentation_v5","k=?",arrayOf(w.ratingViewKey))}
  withContext(Dispatchers.Main){model.presentationStore.removePresentation(w.ratingViewKey)}
  request(w,priority=true)
 }

 private suspend fun apply(w:Work,value:Presentation050,gen:Int){
  if(gen!=generation.get())return
  withContext(Dispatchers.Main){
   if(gen==generation.get())model.presentationStore.updatePresentation(w.ratingViewKey,value)
  }
 }

 private suspend fun resolve(w:Work,gen:Int){
  if(gen!=generation.get())return
  val sig=signature(w)
  val cached=withContext(Dispatchers.IO){
   table()
   model.db.readableDatabase.rawQuery("SELECT j,stamp,signature FROM presentation_v5 WHERE k=?",arrayOf(w.ratingViewKey)).use{c->
    if(c.moveToFirst())Triple(Presentation050.from(JSONObject(c.getString(0))),c.getLong(1),c.getString(2)==sig)else null
   }
  }
  if(gen!=generation.get())return
  if(cached!=null){
   val retained=cached.first.copy(ratings=cached.first.ratings.mapValues{(p,v)->val manual=model.db.prefs.getString(model.metadata.ratingStorageKey(w,p),null);if(p=="tmdb"&&!model.tmdbConfigured||manual=="none"||manual!=null&&manual!=v?.id)null else v})
   apply(w,retained,gen)
   val hasDouban=retained.ratings["douban"]!=null||model.db.prefs.getString(model.metadata.ratingStorageKey(w,"douban"),null)=="none"
   if(cached.third&&hasDouban&&cached.first.ratings.values.filterNotNull().any{it.people.isNotEmpty()&&it.genres.isNotEmpty()})return
  }
  val ratings=(cached?.first?.ratings.orEmpty().filterValues{it!=null}).toMutableMap()
  var source=w;var poster=cached?.first?.poster.orEmpty();var backdrop=cached?.first?.backdrop.orEmpty();var logo=cached?.first?.logo.orEmpty()
  var fetchedImages=false
  withTimeout(30000){
   suspend fun artwork(tm:Work?){
    if(tm==null||!model.tmdbConfigured||gen!=generation.get())return
    try{
     val j=withContext(Dispatchers.IO){model.metadata.tmdb("${tm.kind}/${tm.id}/images",mapOf("include_image_language" to "zh,en,null"))}
     poster=Presentation050.image(j,"posters",true).ifBlank{poster}
     logo=Presentation050.image(j,"logos",false).ifBlank{logo}
     backdrop=Presentation050.image(j,"backdrops",false).ifBlank{backdrop}
     fetchedImages=true
    }catch(e:CancellationException){throw e}catch(_:Exception){}
   }
   if(model.tmdbConfigured&&gen==generation.get()){
    val tm=try{withContext(Dispatchers.IO){model.metadata.ratingWork(source,"tmdb")}}catch(e:CancellationException){throw e}catch(_:Exception){ratings["tmdb"]}
    if(tm!=null){ratings["tmdb"]=tm;source=source.enriched(tm);artwork(tm)}
   }
   if(gen!=generation.get())return@withTimeout
   for(p in listOf("douban")){
    val own=p==w.provider&&!model.db.prefs.contains(model.metadata.ratingStorageKey(w,p))
    val value=try{withContext(Dispatchers.IO){if(own){if(w.people.isEmpty()||w.overview.isBlank()||w.genres.isEmpty()||w.aliases.isEmpty()&&w.original.isBlank())runCatching{model.metadata.details(w)}.getOrDefault(w)else w}else model.metadata.ratingWork(source,p)}}catch(e:CancellationException){throw e}catch(_:Exception){ratings[p]}
    ratings[p]=value;if(value!=null)source=source.enriched(value)
   }
   if(gen!=generation.get())return@withTimeout
   val cacheSig=signature(w)
   if(ratings.any{(p,value)->val id=model.db.prefs.getString(model.metadata.ratingStorageKey(w,p),null);id!=null&&id!=(value?.id?:"none")}){request(w);return@withTimeout}
   val tm=ratings["tmdb"]
   if(!fetchedImages&&tm!=null&&model.tmdbConfigured)artwork(tm)
   val value=Presentation050(poster,backdrop,logo,ratings)
   if(signature(w)!=cacheSig){request(w);return@withTimeout}
   withContext(Dispatchers.IO){
    table()
    val values=android.content.ContentValues().apply{put("k",w.ratingViewKey);put("j",value.json().toString());put("stamp",System.currentTimeMillis());put("signature",cacheSig)}
    model.db.writableDatabase.insertWithOnConflict("presentation_v5",null,values,android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
    if(writeCount.incrementAndGet()%40==0)CacheBudget101.trimPresentation(model.db.writableDatabase)
   }
   apply(w,value,gen)
  }
 }
}

@Composable fun presented050(m:PtvModel,w:Work,priority:Boolean=false):Pair<Work,Presentation050?> {
 val art by m.presentationStore.presentationState(w.ratingViewKey)
 if(art==null){
  LaunchedEffect(w.ratingViewKey,m.tmdbConfigured){
   if(!priority)delay(160)
   m.artworkQueue.request(w,priority)
  }
 }
 val chineseTitle=if(InfoChinese056.isLikelyChinese(w.title))w.title else listOfNotNull(art?.ratings?.get("douban")?.title,art?.ratings?.get("tmdb")?.title).firstOrNull{InfoChinese056.hasHan(it)&&(InfoChinese056.isLikelyChinese(it)||w.title.any{ch->ch in '\u3040'..'\u30ff'})}?:w.aliases.firstOrNull{InfoChinese056.isLikelyChinese(it)}?:w.title
 return w.copy(title=chineseTitle,poster=art?.poster?.ifBlank{w.poster}?:w.poster,backdrop=art?.backdrop?.ifBlank{w.backdrop}?:w.backdrop) to art
}
