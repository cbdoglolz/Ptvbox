package com.cbdog.ptvbox

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import kotlinx.coroutines.*
import org.json.*
import java.time.*

internal data class AnimeEntry056(val work:Work,val weekday:Int=0,val time:String="",val popularity:Double=0.0){
 fun json()=JSONObject().put("work",work.json()).put("weekday",weekday).put("time",time).put("popularity",popularity)
}
internal object AnimeSeason056 {
 val seasons=listOf("冬季","春季","夏季","秋季")
 fun range(year:Int,quarter:Int):Pair<LocalDate,LocalDate>{val from=LocalDate.of(year,quarter.coerceIn(0,3)*3+1,1);return from to from.plusMonths(3)}
 fun parse(raw:String):Pair<List<AnimeEntry056>,Boolean>{val page=JSONObject(raw).getJSONObject("data").getJSONObject("Page");return page.getJSONArray("media").objects().mapNotNull{j->val t=j.getJSONObject("title");val native=t.optString("native").ifBlank{t.optString("romaji")};if(native.isBlank())return@mapNotNull null
  val d=j.getJSONObject("startDate");val date=runCatching{LocalDate.of(d.getInt("year"),d.getInt("month"),d.optInt("day").coerceAtLeast(1)).toString()}.getOrDefault("")
  val times=j.optJSONObject("airingSchedule")?.optJSONArray("nodes")?.objects().orEmpty().mapNotNull{n->n.optLong("airingAt").takeIf{it>0}?.let{Instant.ofEpochSecond(it).atOffset(ZoneOffset.ofHours(8))}}
  val weekly=times.groupBy{it.dayOfWeek.value}.maxByOrNull{it.value.size};val clock=weekly?.value?.groupBy{"%02d:%02d".format(it.hour,it.minute)}?.maxByOrNull{it.value.size}?.key.orEmpty()
   val aliases=(listOf(t.optString("native"),t.optString("romaji"),t.optString("english"))+j.arrayStrings("synonyms")).filter{it.isNotBlank()&&it!="null"}.distinct()
   val chineseAlias=aliases.firstOrNull{InfoChinese056.isLikelyChinese(it)}
   val displayTitle=chineseAlias?:native
   AnimeEntry056(Work(j.optString("id"),displayTitle,if(j.optString("format")=="MOVIE")"movie"else"tv",d.optString("year"),j.optJSONObject("coverImage")?.optString("large").orEmpty(),provider="anilist",original=native,aliases=aliases,genres=listOf("animation"),season=AnimeMapping103.titleSeason(listOf(native)+aliases),episodeCount=j.optInt("episodes",0),releaseStatus=j.optString("status"),backdrop=j.optString("bannerImage").takeUnless{it=="null"}.orEmpty(),releaseDate=date),weekly?.key?:0,clock,j.optDouble("popularity",0.0))
 } to page.getJSONObject("pageInfo").optBoolean("hasNextPage")}
 fun supplement(rows:List<AnimeEntry056>,raw:String):List<AnimeEntry056>{val bg=JSONObject(raw).optJSONArray("data")?.objects().orEmpty();return rows.map{e->
  fun infoNames(b:JSONObject)=b.optJSONArray("infobox")?.objects().orEmpty().filter{it.optString("key") in listOf("中文名","别名","英文名","罗马字","简体中文名","繁体中文名")}.flatMap{row->val value=row.opt("value");when(value){is String->listOf(value);is JSONArray->(0 until value.length()).map{value.optJSONObject(it)?.optString("v")?:value.optString(it)};else->emptyList()}}.filter{it.isNotBlank()}
  val sourceForms=(e.work.aliases+listOf(e.work.title,e.work.original)).map{Identity.normalize(it)}.filter{it.isNotBlank()}.toSet()
  val ranked=bg.filter{it.optString("date").startsWith(e.work.year+"-")}.map{b->val candidateForms=(listOf(b.optString("name"),b.optString("name_cn"))+infoNames(b)).map{Identity.normalize(it)}.filter{it.isNotBlank()}.toSet()
   val sourceBases=(e.work.aliases+listOf(e.work.title,e.work.original)).map{Identity.base(it)}.filter{it.isNotBlank()}.toSet()
   val score=candidateForms.maxOfOrNull{name->when{name in sourceForms->120;Identity.base(name) in sourceBases->110;sourceForms.any{it.length>=4&&name.contains(it)}->80;else->0}}?:0
   b to score}.filter{it.second>=55}.sortedByDescending{it.second}
  val best=ranked.firstOrNull();val margin=if(best!=null)best.second-(ranked.getOrNull(1)?.second?:0)else 0
  if(best==null||(margin<10&&best.second<110))e else{
  val b=best.first;val infoAliases=infoNames(b)
  val tags=b.optJSONArray("tags")?.objects().orEmpty().map{it.optString("name")}.filter{it.isNotBlank()}.take(12)
  val rating=b.optJSONObject("rating");val score=rating?.optDouble("score",0.0)?.takeIf{it>0}?.let{String.format(java.util.Locale.US,"%.1f",it)}?:"-"
  val poster=b.optJSONObject("images")?.optString("large").orEmpty()
  val chinese=b.optString("name_cn").ifBlank{infoAliases.firstOrNull{InfoChinese056.hasHan(it)}?:e.work.title}
  e.copy(work=e.work.copy(title=chinese,overview=b.optString("summary",e.work.overview),aliases=(e.work.aliases+infoAliases+b.optString("name_cn")+b.optString("name")).filter{it.isNotBlank()}.distinct(),genres=(e.work.genres+tags).distinct(),poster=poster.ifBlank{e.work.poster},rating=score,votes=rating?.optInt("total",0)?:0,releaseDate=b.optString("date",e.work.releaseDate),facts=IdentityBridge060.bangumiFacts(e.work,b.optString("id"),b.optJSONArray("infobox"))))
 }}}
 suspend fun loadHotPage(year:Int,quarter:Int,page:Int):Pair<List<AnimeEntry056>,Boolean>{
  val (from,to)=range(year,quarter)
  val query="query(\$page:Int,\$from:FuzzyDateInt,\$to:FuzzyDateInt){Page(page:\$page,perPage:20){pageInfo{hasNextPage}media(type:ANIME,startDate_greater:\$from,startDate_lesser:\$to,isAdult:false,sort:POPULARITY_DESC){id title{native romaji english}synonyms episodes status format startDate{year month day}coverImage{large}bannerImage airingSchedule(perPage:20){nodes{airingAt episode}}}}}"
  val body=JSONObject().put("query",query).put("variables",JSONObject().put("page",page).put("from",from.minusDays(1).toString().replace("-","").toInt()).put("to",to.toString().replace("-","").toInt()))
  val parsed=parse(Net.postJson("https://graphql.anilist.co",body.toString()))
  return parsed.first.distinctBy{it.work.key} to parsed.second
 }
 suspend fun supplementHotPage(rows:List<AnimeEntry056>,year:Int,quarter:Int,page:Int):List<AnimeEntry056>{
  if(rows.isEmpty())return rows
  val (from,to)=range(year,quarter)
  return try{
   val bgBody=JSONObject().put("keyword","").put("sort","heat").put("filter",JSONObject().put("type",JSONArray(listOf(2))).put("air_date",JSONArray(listOf(">=$from","<$to"))))
   val raw=Net.postJson("https://api.bgm.tv/v0/search/subjects?limit=50&offset=${((page-1)*20).coerceAtLeast(0)}",bgBody.toString())
   supplement(rows,raw)
  }catch(e:CancellationException){throw e}catch(_:Exception){rows}
 }
 suspend fun load(year:Int,quarter:Int,onRows:suspend(List<AnimeEntry056>)->Unit={}):List<AnimeEntry056>{val (from,to)=range(year,quarter);val rows=mutableListOf<AnimeEntry056>();val query="query(\$page:Int,\$from:FuzzyDateInt,\$to:FuzzyDateInt){Page(page:\$page,perPage:50){pageInfo{hasNextPage}media(type:ANIME,startDate_greater:\$from,startDate_lesser:\$to,isAdult:false,sort:POPULARITY_DESC){id title{native romaji english}synonyms episodes status format startDate{year month day}coverImage{large}bannerImage airingSchedule(perPage:50){nodes{airingAt episode}}}}}"
  for(page in 1..12){val body=JSONObject().put("query",query).put("variables",JSONObject().put("page",page).put("from",from.minusDays(1).toString().replace("-","").toInt()).put("to",to.toString().replace("-","").toInt()));val result=parse(Net.postJson("https://graphql.anilist.co",body.toString()));rows+=result.first;onRows(rows.distinctBy{it.work.key});if(!result.second)break}
  var result=rows.distinctBy{it.work.key}
  // Same exact-original-title + year enrichment as PCBOX. A failed supplement never removes the catalogue.
  try{for(page in 0..9){val body=JSONObject().put("keyword","").put("sort","heat").put("filter",JSONObject().put("type",JSONArray(listOf(2))).put("air_date",JSONArray(listOf(">=$from","<$to"))));val raw=Net.postJson("https://api.bgm.tv/v0/search/subjects?limit=50&offset=${page*50}",body.toString());result=supplement(result,raw);onRows(result);if((JSONObject(raw).optJSONArray("data")?.length()?:0)<50)break}}catch(e:CancellationException){throw e}catch(_:Exception){}
  return result
 }
 suspend fun search(value:String):List<AnimeEntry056>{val query="query(\$search:String){Page(page:1,perPage:50){pageInfo{hasNextPage}media(type:ANIME,search:\$search,isAdult:false,sort:POPULARITY_DESC){id title{native romaji english}synonyms episodes status format startDate{year month day}coverImage{large}bannerImage airingSchedule(perPage:50){nodes{airingAt episode}}}}}";val body=JSONObject().put("query",query).put("variables",JSONObject().put("search",value));return parse(Net.postJson("https://graphql.anilist.co",body.toString())).first}
}

internal object InfoChinese056{
 fun hasHan(value:String)=value.any{Character.UnicodeScript.of(it.code)==Character.UnicodeScript.HAN}
 fun isLikelyChinese(value:String)=hasHan(value)&&value.none{it in '\u3040'..'\u30ff'}
}

@Composable private fun CompactSchedChip(label:String,selected:Boolean=false,click:()->Unit){
 val c=LocalCinema.current
 InputButton(click,Modifier.border(1.dp,if(selected)PcAccent.copy(alpha=.7f)else c.border.copy(alpha=.8f),RoundedCornerShape(6.dp)).selection051(selected),shape=androidx.tv.material3.ButtonDefaults.shape(RoundedCornerShape(6.dp)),focusRadius=6.dp,colors=ptvButtonColors(if(selected)Color(0xff4d3a77)else c.raised.copy(alpha=.75f),if(selected)Color.White else c.text.copy(alpha=.88f)),contentPadding=PaddingValues(horizontal=9.dp,vertical=5.dp)){Text(label,fontSize=11.sp,maxLines=1)}
}
@Composable private fun YearStepCircle056(label:String,click:()->Unit){
    val c=LocalCinema.current
    InputButton(click,Modifier.size(26.dp).border(1.dp,PtvFocusBorder,CircleShape),shape=androidx.tv.material3.ButtonDefaults.shape(CircleShape),focusRadius=13.dp,colors=ptvButtonColors(Color.Transparent,c.text),contentPadding=PaddingValues(0.dp)){
        Box(Modifier.fillMaxSize(),contentAlignment=androidx.compose.ui.Alignment.Center){Text(label,color=c.text,fontSize=14.sp)}
    }
}

@Composable internal fun AnimePage056(m:PtvModel){
 val now=remember{LocalDate.now()}
 var tab by rememberSaveable{mutableStateOf("hot")}
 var year by rememberSaveable{mutableIntStateOf(now.year)}
 var quarter by rememberSaveable{mutableIntStateOf((now.monthValue-1)/3)}
 var weekday by rememberSaveable{mutableIntStateOf(0)}
 var refresh by remember{mutableIntStateOf(0)}
 var rows by remember{mutableStateOf<List<AnimeEntry056>>(emptyList())}
 var busy by remember{mutableStateOf(true)}
 var status by remember{mutableStateOf("")}
 var hotRowsPaged by remember{mutableStateOf<List<AnimeEntry056>>(emptyList())}
 var hotPage by remember{mutableIntStateOf(0)}
 var hotHasMore by remember{mutableStateOf(true)}
 var hotBusy by remember{mutableStateOf(false)}
 var animeFilter by remember{mutableStateOf<HomeFilterSpec104?>(null)}
 var showAnimeFilter by remember{mutableStateOf(false)}
 var filteredRows by remember{mutableStateOf<List<Work>>(emptyList())}
 var filteredPage by remember{mutableIntStateOf(0)}
 var filteredMore by remember{mutableStateOf(true)}
 var filteredBusy by remember{mutableStateOf(false)}
 var doubanRows by remember{mutableStateOf<List<Work>>(emptyList())}
 var doubanPage by remember{mutableIntStateOf(0)}
 var doubanMore by remember{mutableStateOf(true)}
 var doubanBusy by remember{mutableStateOf(false)}
 var animeContentFocused by remember{mutableStateOf(false)}
 var animeScrollTopToken by remember{mutableIntStateOf(0)}
 val tabReqs=remember{listOf("hot","schedule","tv","movie","top").associateWith{FocusRequester()}}
 val filterBtnReq=remember{FocusRequester()}
 val scope=rememberCoroutineScope()
 val context=LocalContext.current
 val c=LocalCinema.current
 val gridState=rememberLazyGridState()
 val animeSources=remember(m.availableSites){m.availableSites.filter{it.group=="动画"}}
 androidx.activity.compose.BackHandler(enabled=animeContentFocused){
  animeScrollTopToken++
  runCatching{(if(animeFilter!=null)filterBtnReq else tabReqs[tab])?.requestFocus()}
 }
 fun loadFilteredAnime(spec:HomeFilterSpec104,reset:Boolean){
  if(filteredBusy||(!reset&&!filteredMore))return
  val nextPage=if(reset)1 else filteredPage+1
  filteredBusy=true
  scope.launch{
   try{
    val fetched=withContext(Dispatchers.IO){m.metadata.filterFeed104(m.provider,spec.copy(entry="动画"),nextPage,m.includeUpcoming)}
    filteredMore=fetched.any{r->reset||filteredRows.none{it.key==r.key}}
    filteredRows=(if(reset)fetched else filteredRows+fetched).distinctBy{it.key}
    filteredPage=nextPage
   }catch(e:CancellationException){throw e}catch(_:Exception){
    if(reset&&filteredRows.isEmpty())status="动画筛选暂不可用，请检查网络或调整条件"
   }finally{filteredBusy=false}
  }
 }
 fun loadHotAnimePage(reset:Boolean,forceRefresh:Boolean=false){
  if(hotBusy||(!reset&&!hotHasMore))return
  val nextPage=if(reset)1 else hotPage+1
  hotBusy=true
  if(reset)status="正在加载第 1 页热门番剧（每次20部）…"
  scope.launch{
   val cacheFile=java.io.File(context.cacheDir,"anime-hot-p1-$year-$quarter.json")
   try{
    if(reset&&!forceRefresh&&cacheFile.exists()){
     val cached=withContext(Dispatchers.IO){runCatching{JSONArray(cacheFile.readText()).objects().map{AnimeEntry056(Work.from(it.getJSONObject("work")),it.optInt("weekday"),it.optString("time"),it.optDouble("popularity",0.0))}}.getOrDefault(emptyList())}
     if(cached.isNotEmpty()){
      hotRowsPaged=cached;hotPage=1;hotHasMore=true;hotBusy=false
      status="已秒开缓存第 1 页（20部）· 自动翻页加载更多"
      return@launch
     }
    }
    // Fast paint: show AniList 20 items immediately without blocking on Bangumi!
    val (fetched,more)=withContext(Dispatchers.IO){AnimeSeason056.loadHotPage(year,quarter,nextPage)}
    val merged=(if(reset)fetched else hotRowsPaged+fetched).distinctBy{it.work.key}
    hotRowsPaged=merged
    hotPage=nextPage
    hotHasMore=more&&fetched.isNotEmpty()
    status="AniList主目录 · 正在后台补充中文名 · 每次加载20部"
    hotBusy=false
    // Background Bangumi Chinese enrichment (non-blocking!)
    launch(Dispatchers.IO){
     val enriched=AnimeSeason056.supplementHotPage(fetched,year,quarter,nextPage)
     val byKey=enriched.associateBy{it.work.key}
     withContext(Dispatchers.Main){
      hotRowsPaged=hotRowsPaged.map{byKey[it.work.key]?:it}
      status="AniList主目录 · Bangumi中文名/海报补充 · 每次加载20部"
     }
     if(nextPage==1&&enriched.isNotEmpty()){
      runCatching{cacheFile.writeText(JSONArray(enriched.map{it.json()}).toString())}
     }
     m.db.cacheAll(enriched.map{it.work})
    }
   }catch(e:CancellationException){throw e}catch(_:Exception){
    if(reset&&hotRowsPaged.isEmpty())status="目录暂不可用，可刷新重试"
    hotBusy=false
   }
  }
 }
 fun loadDoubanTab(reset:Boolean){
  if(doubanBusy||(!reset&&!doubanMore))return
  val nextPage=if(reset)1 else doubanPage+1
  doubanBusy=true
  scope.launch{
   try{
    val kind=if(tab=="movie")"movie"else"tv"
    val cat=when(tab){"top"->"高分";"movie"->"动画";else->"动画"}
    val fetched=withContext(Dispatchers.IO){
     if(tab=="top")m.metadata.feed("douban","tv","筛选:动画",nextPage,m.includeUpcoming).sortedByDescending{it.rating.toDoubleOrNull()?:0.0}
     else m.metadata.feed("douban",kind,cat,nextPage,m.includeUpcoming)
    }
    doubanMore=fetched.any{r->reset||doubanRows.none{it.key==r.key}}
    doubanRows=(if(reset)fetched else doubanRows+fetched).distinctBy{it.key}
    doubanPage=nextPage
   }catch(e:CancellationException){throw e}catch(_:Exception){
    if(reset&&doubanRows.isEmpty())status="豆瓣动画目录暂不可用，可切换近期热门番剧或时间表"
   }finally{doubanBusy=false}
  }
 }
 LaunchedEffect(tab){
  if(tab in listOf("tv","movie","top")){doubanRows=emptyList();doubanPage=0;doubanMore=true;loadDoubanTab(true)}
 }
 LaunchedEffect(tab,year,quarter,refresh){
  if(tab=="hot"){
   hotRowsPaged=emptyList();hotPage=0;hotHasMore=true
   loadHotAnimePage(true,forceRefresh=refresh>0)
  }else if(tab=="schedule"){
   rows=emptyList();busy=true;status="正在读取AniList季度排期，再补充Bangumi中文名与海报…"
   val file=java.io.File(context.cacheDir,"anime-season056-$year-$quarter.json")
   try{
    val cached=withContext(Dispatchers.IO){runCatching{JSONArray(file.readText()).objects().map{AnimeEntry056(Work.from(it.getJSONObject("work")),it.optInt("weekday"),it.optString("time"),it.optDouble("popularity",0.0))}}.getOrDefault(emptyList())}
    rows=cached
    if(cached.isNotEmpty()&&refresh==0){CacheBudget101.touch(file);status="已缓存季度目录（空间上限LRU）· 北京时间"}
    else{
     val fresh=withContext(Dispatchers.IO){AnimeSeason056.load(year,quarter){partial->withContext(Dispatchers.Main){rows=partial}}}
     rows=fresh
     withContext(Dispatchers.IO){file.writeText(JSONArray(fresh.map{it.json()}).toString());CacheBudget101.trimFiles(context.cacheDir.listFiles()?.filter{it.name.startsWith("anime-season056-")}.orEmpty());fresh.forEach{m.db.cache(it.work)}}
     status="AniList主目录 · Bangumi中文名/海报补充 · 北京时间"
    }
   }catch(e:CancellationException){throw e}catch(_:Exception){status=if(rows.isEmpty())"目录暂不可用，可刷新重试"else"目录暂不可用，保留本地缓存"}finally{busy=false}
  }
 }
 val scheduleRows=rows.filter{weekday==0||it.weekday==weekday}.sortedWith(compareBy<AnimeEntry056>{it.time.ifBlank{"99:99"}}.thenBy{it.work.title})
 val hotRows=remember(hotRowsPaged,m.includeUpcoming){hotRowsPaged.filter{m.includeUpcoming||!it.work.isUpcoming()}}
 Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)){
  FlowRow(Modifier.trapFocusEdges104(up=true,right=true),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
   listOf("hot" to "近期热门番剧","schedule" to "时间表","tv" to "国漫 / 动画剧集","movie" to "动画电影","top" to "高分动画").forEach{(id,label)->
    PcChip(label,animeFilter==null&&tab==id,{animeFilter=null;tab=id;if(id=="hot"){year=now.year;quarter=(now.monthValue-1)/3;weekday=0}},Modifier.focusRequester(tabReqs.getValue(id)))
   }
   PcChip(if(animeFilter!=null)"筛选 · 动画" else "筛选",animeFilter!=null,{showAnimeFilter=true},Modifier.focusRequester(filterBtnReq))
   PcChip("管理动画源 (${animeSources.size})",false,{m.utility("sites")})
  }
  Box(Modifier.weight(1f).fillMaxWidth().onFocusChanged{animeContentFocused=it.hasFocus}){
  if(animeFilter!=null){
   val spec=animeFilter!!
   NativePosterWall104(
    m=m,
    works=filteredRows,
    rowTag="anime-filter",
    modifier=Modifier.fillMaxSize(),
    columns=5,
    loading=filteredBusy,
    hasMore=filteredMore,
    onLoadMore={loadFilteredAnime(spec,false)},
    loadingText="正在加载下一页片单…",
    scrollToTopToken=animeScrollTopToken,
    headerContent={
     Box(Modifier.padding(bottom=8.dp)){
      PcSection("动画筛选 · ${spec.summary()}",if(filteredBusy)"正在筛选动画…"else"已加载 ${filteredRows.size}部 · 每次加载20部，自动翻页加载更多")
     }
    },
    emptyContent=if(!filteredBusy){{PcEmpty("当前动画筛选条件暂无结果","可调整筛选条件或点击重置恢复默认")}}else null,
    footerContent=if(!filteredMore&&!filteredBusy&&filteredRows.isNotEmpty()){{MoreHint051(false,false){}}}else null
   )
  }else if(tab=="schedule"){
   Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Column(Modifier.fillMaxWidth().background(c.surface,RoundedCornerShape(8.dp)).border(1.dp,c.border.copy(alpha=.6f),RoundedCornerShape(8.dp)).padding(horizontal=10.dp,vertical=7.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
     Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
      Text("${year}年${AnimeSeason056.seasons[quarter]} · ${scheduleRows.size}部",color=c.text,fontSize=13.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,maxLines=1)
      Text("· $status",color=c.muted,fontSize=10.sp,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
      CompactSchedChip("-5"){year=(year-5).coerceAtLeast(1970);weekday=0}
      YearStepCircle056("−"){year--;weekday=0}
      Text("$year",color=c.text,fontSize=13.sp)
      YearStepCircle056("+"){year++;weekday=0}
      CompactSchedChip("+5"){year=(year+5).coerceAtMost(now.year+2);weekday=0}
      listOf("冬","春","夏","秋").forEachIndexed{index,name->CompactSchedChip(name,quarter==index){quarter=index;weekday=0}}
      CompactSchedChip("本季"){year=now.year;quarter=(now.monthValue-1)/3;weekday=0;refresh++}
     }
     Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
      (0..7).forEach{day->val count=if(day==0)rows.size else rows.count{it.weekday==day};CompactSchedChip((if(day==0)"全部"else"周${"一二三四五六日"[day-1]}")+" $count",weekday==day){weekday=day}}
     }
    }
    val shown=scheduleRows
    var visibleLimit by rememberSaveable(tab,year,quarter,weekday){mutableIntStateOf(20)}
    val paged=remember(shown,visibleLimit){shown.take(visibleLimit)}
    val pagedWorks=remember(paged){paged.map{it.work}}
    val scheduleByKey=remember(paged){paged.associateBy{it.work.key}}
    val hasMore=paged.size<shown.size
    NativePosterWall104(
     m=m,
     works=pagedWorks,
     rowTag="anime",
     modifier=Modifier.weight(1f).fillMaxWidth(),
     columns=5,
     loading=busy,
     hasMore=hasMore,
     onLoadMore={visibleLimit+=20},
     loadingText="正在加载下一页片单…",
    scrollToTopToken=animeScrollTopToken,
     subtitleProvider={w->
      val e=scheduleByKey[w.key]
      val sched=if(e!=null&&e.weekday>0)"周${"一二三四五六日"[e.weekday-1]} ${e.time}" else ""
      if(sched.isNotBlank())sched else if(busy&&!InfoChinese056.hasHan(w.title))"中文名补充中…" else ""
     },
     headerContent=if(busy&&rows.isEmpty()){{
      Box(Modifier.padding(bottom=8.dp)){Text("正在加载新番海报与中文资料…",color=PcAccent)}
     }}else null,
     emptyContent=if(!busy&&shown.isEmpty()){{PcEmpty("当前星期暂无排期","可切回“全部”或切换其他年份与季度。")}}else null,
     footerContent=if(!hasMore&&!busy&&pagedWorks.isNotEmpty()){{MoreHint051(false,false){}}}else null
    )
   }
  }else if(tab in listOf("tv","movie","top")){
   NativePosterWall104(
    m=m,
    works=doubanRows,
    rowTag="anime",
    modifier=Modifier.fillMaxSize(),
    columns=5,
    loading=doubanBusy,
    hasMore=doubanMore,
    onLoadMore={loadDoubanTab(false)},
    loadingText="正在加载下一页片单…",
    scrollToTopToken=animeScrollTopToken,
    headerContent={
     Box(Modifier.padding(bottom=8.dp)){
      PcSection(when(tab){"movie"->"动画电影";"top"->"高分动画";else->"国漫 / 动画剧集"},if(doubanBusy)"正在加载更多动画… · 已加载 ${doubanRows.size}部"else"已加载 ${doubanRows.size}部 · 支持国漫年番与多站自动匹配")
     }
    },
    emptyContent=if(!doubanBusy){{PcEmpty("暂未加载到动画条目","请检查网络或切换顶部其他分类")}}else null,
    footerContent=if(!doubanMore&&!doubanBusy&&doubanRows.isNotEmpty()){{MoreHint051(false,false){}}}else null
   )
  }else{
   val hotWorks=remember(hotRows){hotRows.map{it.work}}
   NativePosterWall104(
    m=m,
    works=hotWorks,
    rowTag="anime",
    modifier=Modifier.fillMaxSize(),
    columns=5,
    loading=hotBusy,
    hasMore=hotHasMore,
    onLoadMore={loadHotAnimePage(false)},
    loadingText="正在加载下一页片单…",
    scrollToTopToken=animeScrollTopToken,
    subtitleProvider={w->if(hotBusy&&!InfoChinese056.hasHan(w.title))"中文名补充中…" else ""},
    headerContent={
     Column(Modifier.padding(bottom=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
      PcSection("近期热门番剧 · ${year}年${AnimeSeason056.seasons[quarter]}","已加载 ${hotWorks.size}部 · 每次加载20部，自动翻页加载更多")
      Text(status,color=c.muted,fontSize=10.sp)
      if(hotBusy&&hotWorks.isEmpty())Text("正在加载新番海报与中文资料…",color=PcAccent)
     }
    },
    emptyContent=if(!hotBusy){{PcEmpty("暂未加载到热门番剧","请检查网络或点击上方刷新重试。")}}else null,
    footerContent=if(!hotHasMore&&!hotBusy&&hotWorks.isNotEmpty()){{MoreHint051(false,false){}}}else null
   )
  }
  }
 }
 if(showAnimeFilter){
  val initial=animeFilter?:HomeFilterSpec104(entry="动画")
  HomeFilterDialog104(
   initial=initial,
   lockedEntry="动画",
   onApply={spec->
    val locked=spec.copy(entry="动画")
    animeFilter=locked
    showAnimeFilter=false
    filteredRows=emptyList();filteredPage=0;filteredMore=true
    loadFilteredAnime(locked,true)
   },
   onReset={animeFilter=null;filteredRows=emptyList();filteredPage=0;filteredMore=true},
   onDismiss={showAnimeFilter=false}
  )
 }
}
