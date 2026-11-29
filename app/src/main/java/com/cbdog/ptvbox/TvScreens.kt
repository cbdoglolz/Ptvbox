package com.cbdog.ptvbox

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.focus.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.*
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch

data class CinemaNav(val label:String,val id:String,val icon:Int)
private val navItems=listOf(CinemaNav("首页","home",R.drawable.pc_home),CinemaNav("动画","anime",R.drawable.pc_anime),CinemaNav("直播与体育","live",R.drawable.pc_live),CinemaNav("搜索筛选","search",R.drawable.pc_search),CinemaNav("收藏","favorites",R.drawable.pc_keep),CinemaNav("历史","history",R.drawable.pc_history))
private fun navigate(m:PtvModel,id:String){when(id){"anime"->m.screen="anime";"search"->m.enterSearch055();"movie","tv"->{m.changeFeed(k=id,c="热门");m.screen="library"};"documentary","variety"->{m.changeFeed(k="tv",c=when(id){"anime"->"动画";"documentary"->"纪录片";else->"综艺"});m.screen="library"};"settings"->m.settingsFromRail104();"sites"->m.utility(id);"home"->m.homeTop104();else->m.screen=id}}
private fun navSelected(m:PtvModel,id:String):Boolean {
 if(m.screen!="library")return m.screen==id
 val special=mapOf("动画" to "anime","纪录片" to "documentary","综艺" to "variety")[m.category]
 return if(special!=null)id==special else id==m.kind
}
@Composable private fun NavIcon(n:CinemaNav,active:Boolean=false,size:Int=24){
 val tint=if(active)PcAccent else Color(0xff94a3b8)
 Box(Modifier.size(size.dp),contentAlignment=Alignment.Center){
  Image(painterResource(n.icon),null,Modifier.fillMaxSize(),colorFilter=ColorFilter.tint(tint))
 }
}
private val RailTileShape104=RoundedCornerShape(10.dp)
private val RailFocusFill104=Color(0x554E4299)
private val RailSelectedFill104=Color(0x553b346b)

@Composable private fun RailTile050(label:String,selected:Boolean,pinned:Boolean,click:()->Unit,tileModifier:Modifier=Modifier,content:@Composable (Boolean)->Unit){
 val c=LocalCinema.current
 val focusedState=remember{mutableStateOf(false)}
 var showTip by remember{mutableStateOf(false)}
 val density=androidx.compose.ui.platform.LocalDensity.current
 val gap=with(density){8.dp.roundToPx()}
 if(!pinned){
  LaunchedEffect(focusedState.value){
   if(focusedState.value){kotlinx.coroutines.delay(260L);showTip=true}else showTip=false
  }
 }
 Box{
  Box(
   tileModifier.fillMaxWidth().height(if(pinned)50.dp else 48.dp)
    .clip(RailTileShape104)
    .background(if(selected)RailSelectedFill104 else Color.Transparent)
    .drawWithContent{
     if(focusedState.value){
      drawRoundRect(color=RailFocusFill104,cornerRadius=androidx.compose.ui.geometry.CornerRadius(10.dp.toPx(),10.dp.toPx()))
     }
     drawContent()
     val strokeW=if(focusedState.value)2.dp.toPx() else if(selected)1.3.dp.toPx() else 0f
     if(strokeW>0f){
      val half=strokeW/2f
      drawRoundRect(
       brush=PtvFocusBorder,
       topLeft=androidx.compose.ui.geometry.Offset(half,half),
       size=androidx.compose.ui.geometry.Size(size.width-strokeW,size.height-strokeW),
       cornerRadius=androidx.compose.ui.geometry.CornerRadius(10.dp.toPx(),10.dp.toPx()),
       style=androidx.compose.ui.graphics.drawscope.Stroke(strokeW)
      )
     }
    }
    .onFocusChanged{if(focusedState.value!=it.hasFocus)focusedState.value=it.hasFocus}
    .clickable(onClick=click)
    .semantics{contentDescription=label;this.selected=selected}
    .padding(horizontal=if(pinned)12.dp else 0.dp),
   contentAlignment=if(pinned)Alignment.CenterStart else Alignment.Center
  ){
   if(pinned){
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
     content(selected)
     Text(label,color=c.text,fontSize=14.sp,maxLines=2)
    }
   }else{
    content(selected)
   }
  }
  if(showTip&&!pinned)androidx.compose.ui.window.Popup(popupPositionProvider=remember(gap){object:androidx.compose.ui.window.PopupPositionProvider{override fun calculatePosition(anchorBounds:androidx.compose.ui.unit.IntRect,windowSize:IntSize,layoutDirection:LayoutDirection,popupContentSize:IntSize)=IntOffset((anchorBounds.right+gap).coerceAtMost(windowSize.width-popupContentSize.width), (anchorBounds.center.y-popupContentSize.height/2).coerceIn(0,(windowSize.height-popupContentSize.height).coerceAtLeast(0))) }},properties=androidx.compose.ui.window.PopupProperties(focusable=false)){Text(label,color=c.text,fontSize=15.sp,modifier=Modifier.background(c.raised,RoundedCornerShape(8.dp)).border(1.dp,PcAccent,RoundedCornerShape(8.dp)).padding(14.dp,9.dp).semantics{contentDescription="导航提示：$label"})}
 }
}
@Composable private fun NowPlayingTriangle(playing:Boolean){
 val transition=rememberInfiniteTransition(label="now-playing")
 val flowState=transition.animateFloat(initialValue=0f,targetValue=1f,animationSpec=infiniteRepeatable(tween(1800,easing=LinearEasing),RepeatMode.Restart),label="now-playing-flow")
 val pulseState=transition.animateFloat(initialValue=0.94f,targetValue=1.10f,animationSpec=infiniteRepeatable(tween(900,easing=LinearEasing),RepeatMode.Reverse),label="now-playing-pulse")
 val colors=remember(playing){if(playing)listOf(Color(0xff29e6ff),Color(0xff5b7cff),Color(0xffc86bff),Color(0xffff62b0),Color(0xff46f0b0),Color(0xff29e6ff))else listOf(Color(0xff8e8aa8),Color(0xff6b6782))}
 Canvas(Modifier.size(28.dp).graphicsLayer{val s=if(playing)pulseState.value else 1f;scaleX=s;scaleY=s}.semantics{contentDescription=if(playing)"正在播放水流渐变图标"else"已暂停播放图标"}){
  val w=size.width;val h=size.height
  val span=w*1.9f
  val offset=if(playing)flowState.value*span else 0f
  val flowBrush=Brush.linearGradient(colors=colors,start=androidx.compose.ui.geometry.Offset(-span+offset,h+span-offset),end=androidx.compose.ui.geometry.Offset(offset,h-offset),tileMode=TileMode.Repeated)
  if(playing)drawCircle(brush=flowBrush,radius=w*.48f,alpha=.22f)
  val path=Path().apply{moveTo(w*.26f,h*.16f);lineTo(w*.86f,h*.5f);lineTo(w*.26f,h*.84f);close()}
  drawPath(path,brush=flowBrush)
  if(playing)drawCircle(brush=flowBrush,radius=w*.47f,style=androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
 }
}
@Composable internal fun NavigationRail(
 m:PtvModel,
 modifier:Modifier=Modifier,
 searchFocus:FocusRequester?=null,
 homeFocus104:FocusRequester?=null,
 railItemReqs:Map<String,FocusRequester> = emptyMap()
){val c=LocalCinema.current;val pinned=remember(m.preferencesRevision){m.config.flag("drawer_pinned")}
 val railState104=rememberLazyListState()
 LaunchedEffect(m.homeRailRequest104){val request=m.homeRailRequest104;if(request>m.homeRailHandled104&&m.screen=="home"){
  railState104.scrollToItem(0);withFrameNanos{}
  if(request>m.homeRailHandled104&&m.screen=="home"){homeFocus104?.requestFocus();withFrameNanos{};if(m.current!=null&&railState104.firstVisibleItemIndex>0)railState104.scrollToItem(0);m.finishHomeRail104(request)}
 }}
 Column(modifier.width(if(pinned)230.dp else 72.dp).fillMaxHeight().background(c.surface).padding(8.dp).focusProperties{onEnter={if(requestedFocusDirection==FocusDirection.Down)cancelFocusChange()};onExit={if(requestedFocusDirection==FocusDirection.Down||requestedFocusDirection==FocusDirection.Up||requestedFocusDirection==FocusDirection.Left)cancelFocusChange()}}.focusGroup(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(5.dp)){
  Column(Modifier.fillMaxWidth().padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)){
   Image(painterResource(R.drawable.brand),"Ptvbox",Modifier.size(if(pinned)44.dp else 46.dp).clip(RoundedCornerShape(11.dp)))
   Text("Ptvbox",color=c.text,fontSize=if(pinned)15.sp else 10.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
   Text("v${BuildConfig.VERSION_NAME}",color=c.muted,fontSize=if(pinned)11.sp else 8.sp,maxLines=1)
  }
  Spacer(Modifier.height(6.dp))
  LazyColumn(Modifier.weight(1f),state=railState104,contentPadding=PaddingValues(top=6.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
   if(m.current!=null)item(key="now-playing"){RailTile050("返回播放",false,pinned,{m.showPlayer()}){NowPlayingTriangle(m.playing)}}
   items(navItems,key={it.id}){n->val req=railItemReqs[n.id]?:when{n.id=="home"->homeFocus104;n.id=="search"->searchFocus;else->null};val itemMod=req?.let{Modifier.focusRequester(it)}?:Modifier;RailTile050(n.label,navSelected(m,n.id),pinned,{navigate(m,n.id)},itemMod){active->NavIcon(n,active)}}
  }
  RailTile050("站点",m.screen=="sites",pinned,{m.utility("sites")},railItemReqs["sites"]?.let{Modifier.focusRequester(it)}?:Modifier){active->Image(painterResource(R.drawable.pc_sites),null,Modifier.size(24.dp),colorFilter=ColorFilter.tint(if(active)PcAccent else Color(0xff94a3b8)))}
  RailTile050("设置",m.screen=="settings",pinned,{m.settingsFromRail104()},(railItemReqs["settings"]?.let{Modifier.focusRequester(it)}?:Modifier).focusProperties{down=FocusRequester.Cancel}){active->Image(painterResource(R.drawable.pc_settings),null,Modifier.size(24.dp),colorFilter=ColorFilter.tint(if(active)PcAccent else Color(0xff94a3b8)))}
 }
}
@Composable internal fun NavigationDrawer(m:PtvModel,close:()->Unit){val c=LocalCinema.current;val first=remember{FocusRequester()};LaunchedEffect(Unit){withFrameNanos{};first.requestFocus()}
 Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false)){Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.3f))){Column(Modifier.width(260.dp).fillMaxHeight().background(c.surface).padding(16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){PcBrand();InputButton(close,Modifier.size(36.dp).focusRequester(first).semantics{contentDescription="收起导航"},contentPadding=PaddingValues(4.dp)){Text("‹",fontSize=24.sp)}}
   m.current?.let{w->Column(Modifier.fillMaxWidth().background(c.raised,RoundedCornerShape(10.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text(w.title,color=c.text,fontSize=15.sp,maxLines=2,overflow=TextOverflow.Ellipsis);Text("S${w.season} · ${m.currentEpisode}",color=c.muted,fontSize=12.sp);Text("${clock(m.position)} / ${clock(m.duration)}",color=PcAccent,fontSize=12.sp)
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){InputButton({m.showPlayer();close()},Modifier.size(48.dp).semantics{contentDescription="返回播放"},contentPadding=PaddingValues(8.dp)){Text("▶")};InputButton({if(m.playing)m.player.pause()else m.player.play()},Modifier.size(48.dp).semantics{contentDescription=if(m.playing)"暂停"else"播放"},contentPadding=PaddingValues(8.dp)){Text(if(m.playing)"Ⅱ"else"▶")};InputButton({m.stop();close()},Modifier.size(48.dp).semantics{contentDescription="停止"},contentPadding=PaddingValues(8.dp)){Text("■")}}
   }}
  LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){items(navItems,key={it.id}){n->InputButton({navigate(m,n.id);close()},Modifier.fillMaxWidth(),shape=ButtonDefaults.shape(shape=RoundedCornerShape(8.dp)),colors=ptvButtonColors(if(navSelected(m,n.id))c.raised else Color.Transparent,c.text),contentPadding=PaddingValues(12.dp,10.dp)){NavIcon(n);Spacer(Modifier.width(14.dp));Text(n.label,fontSize=15.sp)}}}
  Action("设置",{m.settingsFromRail104();close()},Modifier.fillMaxWidth());Text("Ptvbox ${BuildConfig.VERSION_NAME}",color=c.muted,fontSize=11.sp)
 }}}
}
@OptIn(ExperimentalComposeUiApi::class)
@Composable internal fun DiscoveryTabs(
 m:PtvModel,
 homeFocus104:FocusRequester?=null,
 showClock104:Boolean=false,
 downTargets104:List<FocusRequester> = emptyList()
){
 val c=LocalCinema.current
 data class SourceStyle(val id:String,val brand:String,val sub:String,val bg:Color,val border:Color,val accent:Color)
 val tabs=listOf(
  SourceStyle("douban","豆瓣","DOUBAN",Color(0xff113829),Color(0xff22c55e),Color(0xff34d399)),
  SourceStyle("netflix","NETFLIX","专题",Color(0xff3e121a),Color(0xffef4444),Color(0xfffb7185)),
  SourceStyle("tmdb","TMDB","目录",Color(0xff0e3047),Color(0xff38bdf8),Color(0xff7dd3fc))
 )
 BoxWithConstraints(Modifier.fillMaxWidth()){val compact104=showClock104&&maxWidth<800.dp
 Row(Modifier.fillMaxWidth().trapFocusEdges104(up=true,right=true),horizontalArrangement=Arrangement.spacedBy(if(compact104)8.dp else 12.dp),verticalAlignment=Alignment.CenterVertically){
  Row(
   Modifier.background(c.surface,RoundedCornerShape(14.dp)).border(1.dp,c.border.copy(alpha=.9f),RoundedCornerShape(14.dp)).padding(horizontal=6.dp,vertical=5.dp),
   horizontalArrangement=Arrangement.spacedBy(6.dp),
   verticalAlignment=Alignment.CenterVertically
  ){
   tabs.forEachIndexed{idx,t->
    val active=m.provider==t.id
    val downReq=downTargets104.getOrNull(idx)
    val edgeMod=Modifier.focusProperties{
     up=FocusRequester.Cancel
     if(idx==tabs.lastIndex)right=FocusRequester.Cancel
     if(downReq!=null)down=downReq
    }
    InputButton(
     {m.changeFeed(p=t.id)},
     Modifier.then(if(t.id=="douban"&&homeFocus104!=null)Modifier.focusRequester(homeFocus104)else Modifier).then(edgeMod).semantics{contentDescription=t.brand}.border(if(active)1.5.dp else 1.dp,if(active)t.border else Color.Transparent,RoundedCornerShape(10.dp)).selection051(active),
     shape=ButtonDefaults.shape(RoundedCornerShape(10.dp)),
     focusRadius=10.dp,
     colors=ptvButtonColors(if(active)t.bg else Color.Transparent,if(active)Color.White else c.muted),
     contentPadding=PaddingValues(horizontal=if(compact104)10.dp else 14.dp,vertical=8.dp)
    ){
     Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
      Box(Modifier.size(7.dp).background(t.accent.copy(alpha=if(active)1f else .5f),androidx.compose.foundation.shape.CircleShape))
      Text(t.brand,color=if(active)Color.White else c.text.copy(alpha=.72f),fontSize=14.sp,fontWeight=FontWeight.Bold,maxLines=1)
      if(!compact104)Text(t.sub,color=if(active)t.accent else c.muted.copy(alpha=.7f),fontSize=10.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
     }
    }
   }
  }
  if(compact104)Spacer(Modifier.weight(1f))else Text(if(m.provider=="netflix")"豆瓣 Netflix 标签专题 · 非Netflix官方榜单"else"按${if(m.provider=="tmdb")"TMDB"else"豆瓣"}推荐选片，点击海报查看资料与片源",color=c.muted,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
  if(showClock104)HomeClock104(compact104)
 }
 }}
@Composable private fun HomeCategories(m:PtvModel,catReqs:List<FocusRequester> = emptyList()){
 val f=m.activeFilter104
 val items=buildList{add(Triple("热门剧集","tv","热门"));add(Triple("热门电影","movie","热门"));add(Triple("最新电影","movie","最新"));add(Triple("最新剧集","tv","最新"));add(Triple("动画作品","tv","动画"));if(m.provider!="netflix")add(Triple("TOP250","movie","TOP250"))}
 FlowRow(Modifier.trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
  PcChip(if(m.includeUpcoming)"✓ 显示未上映"else"显示未上映",m.includeUpcoming,m::toggleUpcoming)
  items.forEachIndexed{idx,(n,k,c)->
   val mod=catReqs.getOrNull(idx)?.let{Modifier.focusRequester(it)}?:Modifier
   PcChip(n,f==null&&m.kind==k&&m.category==c,{m.changeFeed(k=k,c=c)},mod)
  }
  PcChip(if(f!=null)"筛选 · ${f.entry}" else "筛选",f!=null,{m.showFilterDialog104=true})
 }
}
@Composable internal fun CategoryTabs(m:PtvModel){FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){buildList{addAll(listOf("热门","最新","高分","动画","纪录片","综艺"));if(m.provider!="netflix")add("TOP250")}.forEach{c->PcChip(c,m.category==c,{m.changeFeed(k=if(c=="TOP250")"movie"else m.kind,c=c)})}}}

@OptIn(ExperimentalFoundationApi::class)
internal object HomeBringIntoViewSpec:BringIntoViewSpec{
 override fun calculateScrollDistance(offset:Float,size:Float,containerSize:Float):Float{
  val trailingEdge=offset+size
  val topMargin=containerSize*0.06f
  val bottomMargin=containerSize*0.14f
  return when{
   offset<topMargin->offset-topMargin
   trailingEdge>containerSize-bottomMargin->trailingEdge-(containerSize-bottomMargin)
   else->0f
  }
 }
}

private val PosterCardShape104=RoundedCornerShape(9.dp)
private val LoadingMoreBrush104=Brush.horizontalGradient(listOf(Color(0xEE351B6E),Color(0xEE5B2BA6),Color(0xEE2B4F9E)))

@Composable internal fun LoadingMoreBanner104(text:String,modifier:Modifier=Modifier){
 Row(
  modifier
   .background(LoadingMoreBrush104,RoundedCornerShape(14.dp))
   .border(1.5.dp,PtvFocusBorder,RoundedCornerShape(14.dp))
   .padding(horizontal=22.dp,vertical=12.dp),
  verticalAlignment=Alignment.CenterVertically,
  horizontalArrangement=Arrangement.spacedBy(10.dp)
 ){
  Box(Modifier.size(9.dp).background(PcCyan,androidx.compose.foundation.shape.CircleShape))
  Text(text,color=Color.White,fontSize=15.5.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
 }
}

@OptIn(ExperimentalFoundationApi::class,ExperimentalComposeUiApi::class)
@Composable internal fun CinemaHome(m:PtvModel){
 val rows=remember(m.feed,m.includeUpcoming){m.feed.filter{m.includeUpcoming||!it.isUpcoming()}}
 var heroIndex by rememberSaveable(m.provider,m.kind,m.category){mutableIntStateOf(0)}
 val hero=rows.getOrNull(heroIndex.coerceAtMost((rows.size-1).coerceAtLeast(0)))
 val doubanFocus104=remember{FocusRequester()}
 val catRowReqs=remember{List(3){FocusRequester()}}
 var scrollTopToken by remember{mutableIntStateOf(0)}
 LaunchedEffect(Unit){
  withFrameNanos{}
  withFrameNanos{}
  if(m.screen=="home"&&m.restoreFocus.isBlank()){
   runCatching{doubanFocus104.requestFocus()}
  }
 }
 LaunchedEffect(m.homeTopRequest104){
  val request=m.homeTopRequest104
  if(request>m.homeTopHandled104){
   scrollTopToken++
   withFrameNanos{}
   withFrameNanos{}
   if(request>m.homeTopHandled104&&m.screen=="home"){
    runCatching{doubanFocus104.requestFocus()}
    m.finishHomeTop104(request)
   }
  }
 }
 NativePosterWall104(
  m=m,
  works=rows,
  rowTag="home",
  modifier=Modifier.fillMaxSize(),
  columns=5,
  loading=m.busy,
  hasMore=m.feedHasMore,
  onLoadMore={m.loadFeed(true)},
  loadingText="正在加载下一页片单…",
  scrollToTopToken=scrollTopToken,
  headerContent={
   Column(Modifier.fillMaxWidth().padding(horizontal=4.dp,vertical=4.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    Column(verticalArrangement=Arrangement.spacedBy(8.dp)){DiscoveryTabs(m,doubanFocus104,true,catRowReqs);HomeCategories(m,catRowReqs)}
    hero?.let{w->Hero053(m,w,heroIndex,rows.take(5).size,true,onEnter={scrollTopToken++}){heroIndex=it}}
    if(m.user.continues.isNotEmpty())ContinueRow(m)
    val f=m.activeFilter104
    val title=if(f!=null)"筛选 · ${f.summary()}" else "${if(m.kind=="movie")"电影"else"剧集"} · ${m.category}"
    PcSection(title,if(m.busy)"正在更新海报…"else"${rows.size}部作品 · 选择海报查看资料与片源")
   }
  },
  emptyContent={
   PcEmpty(
    if(m.activeFilter104!=null)"当前筛选条件暂无结果"else"正在准备推荐",
    if(m.activeFilter104!=null)"可调整筛选条件或点击重置恢复默认片单"else"网络不可用时保留已缓存资料，可切换来源或搜索作品"
   )
  },
  footerContent=if(!m.feedHasMore&&!m.busy&&rows.isNotEmpty()){{MoreHint051(false,false){}}}else null
 )
 if(m.showFilterDialog104){
  val initial=m.activeFilter104?:HomeFilterSpec104(entry=if(m.kind=="movie")"电影"else if(m.category=="动画")"动画"else if(m.category=="综艺")"综艺"else if(m.category=="纪录片")"纪录片"else"剧集")
  HomeFilterDialog104(initial,onApply={m.applyHomeFilter104(it)},onReset={m.clearHomeFilter104()},onDismiss={m.showFilterDialog104=false})
 }
}
@Composable internal fun CinemaPoster(m:PtvModel,original:Work,row:String,primaryRating:String=remember(m.preferencesRevision){m.config.text("primary_rating","douban")},secondaryRating:Boolean=remember(m.preferencesRevision){m.config.flag("secondary_rating",true)}){
 val (w,_)=presented050(m,original);val c=LocalCinema.current;val ctx=androidx.compose.ui.platform.LocalContext.current
 val links by m.presentationStore.ratingsState(w.ratingViewKey)
 // Defer focus state strictly to draw/layer phase -> ZERO recomposition on rapid D-pad hold!
 val focusedState=remember{mutableStateOf(false)}
 val posterModel=remember(w.poster){
  coil3.request.ImageRequest.Builder(ctx).data(w.poster)
   .size(280,420)
   .precision(coil3.size.Precision.INEXACT)
   .build()
 }
 Column(Modifier.widthIn(min=110.dp,max=180.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
  Box(
   Modifier.fillMaxWidth().aspectRatio(158f/230f)
    .graphicsLayer{val s=if(focusedState.value)1.028f else 1f;scaleX=s;scaleY=s}
    .clip(PosterCardShape104)
    .background(c.surface)
    .drawWithContent{
     drawContent()
     if(focusedState.value){
      val stroke=2.5.dp.toPx()
      val half=stroke/2f
      drawRoundRect(
       brush=PtvFocusBorder,
       topLeft=androidx.compose.ui.geometry.Offset(half,half),
       size=androidx.compose.ui.geometry.Size(size.width-stroke,size.height-stroke),
       cornerRadius=androidx.compose.ui.geometry.CornerRadius(9.dp.toPx(),9.dp.toPx()),
       style=androidx.compose.ui.graphics.drawscope.Stroke(stroke)
      )
     }
    }
    .onFocusChanged{if(focusedState.value!=it.isFocused)focusedState.value=it.isFocused}
    .then(workFocus(m,w,row))
    .clickable{m.focusRow=row;m.open(w)}
    .padding(2.dp)
  ){
   AsyncImage(posterModel,w.title,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
   if(w.key in m.user.favorites)Text("★",color=Color.White,fontSize=18.sp,modifier=Modifier.align(Alignment.TopEnd).padding(6.dp).background(Color(0x99515066),RoundedCornerShape(5.dp)).padding(3.dp))
   m.user.states[w.key]?.let{s->Text(when(s){WatchState.PLANNED->"想看";WatchState.WATCHING->"在看";WatchState.COMPLETED->"✓ 已看"},color=PcAccent,fontSize=10.sp,modifier=Modifier.align(Alignment.TopStart).padding(5.dp).background(Color(0xdd151322),RoundedCornerShape(4.dp)).padding(4.dp))}
   if(w.isUpcoming())Box(Modifier.align(Alignment.BottomStart).padding(5.dp)){PendingBadge()}
  }
  PcRatings(w,links=links,tmdbConfigured=m.tmdbConfigured,primary=primaryRating,secondary=secondaryRating);Text(w.title,color=c.text,fontSize=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis);Text(w.year,color=c.muted,fontSize=11.sp)
 }
}
@Composable internal fun ContinueRow(m:PtvModel){val c=LocalCinema.current;val searchFocus=LocalSearchRailFocus.current?:LocalRailFocus.current;val list=m.user.continues.take(30);Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
 PcSection("继续观看","从上次选择的作品和单集继续")
 LazyRow(Modifier.trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(2.dp)){itemsIndexed(list,key={_,it->it.work.key}){index,w->val leftTarget=if(index==0&&searchFocus!=null)Modifier.focusProperties{left=searchFocus}else Modifier;val rem=(w.duration-w.position).coerceAtLeast(0);Column(Modifier.width(244.dp).background(c.surface,RoundedCornerShape(10.dp)).padding(8.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
  InputButton({m.focusRow="continue";m.open(w.work)},Modifier.fillMaxWidth().then(leftTarget).then(workFocus(m,w.work,"continue")),shape=ButtonDefaults.shape(shape=RoundedCornerShape(8.dp)),contentPadding=PaddingValues(0.dp)){Box(Modifier.fillMaxWidth().aspectRatio(16f/9f)){
   AsyncImage(w.work.backdrop.ifBlank{w.work.poster},w.work.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop);Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xdc10111d)))));Text(w.work.title,color=Color.White,maxLines=2,fontSize=15.sp,modifier=Modifier.align(Alignment.BottomStart).padding(9.dp))
  }};PcProgress(w.progress);Text("S${w.work.season} · ${w.episode} · ${clock(w.position)}"+(if(w.duration>0&&rem>0)" · 剩 ${clock(rem)}"else""),color=c.text,fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
  Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){PcChip("续播",false,{m.play(w.work,w.episode)},leftTarget);PcChip("移除",false,{m.hideContinue(w.work)});PcChip("已看",false,{m.setWatchState(w.work,WatchState.COMPLETED)})}
 }}}
}}

@Composable internal fun CinemaDetail(m:PtvModel){val fresh by m.details.work.collectAsState();val w=fresh?.takeIf{it.key==m.detail?.key}?:m.detail?:return;val catalog by m.details.catalog.collectAsState();val related by m.details.related.collectAsState();val c=LocalCinema.current;val heroFocus=remember(w.key){FocusRequester()};LaunchedEffect(w.key){withFrameNanos{};runCatching{heroFocus.requestFocus()}};var groupKey by rememberSaveable(w.key,w.season){mutableStateOf("")};var statusMenu by remember{mutableStateOf(false)};val state=rememberLazyGridState();LaunchedEffect(w.key,w.season){if(m.details.work.value?.let{it.key==w.key&&it.season==w.season}!=true)m.details.load(w)}
 LazyVerticalGrid(GridCells.Adaptive(200.dp),state=state,verticalArrangement=Arrangement.spacedBy(15.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(8.dp)){
  item(key="hero",span={GridItemSpan(maxLineSpan)}){Box(Modifier.fillMaxWidth().heightIn(min=330.dp).clip(RoundedCornerShape(12.dp)).background(c.surface).focusRequester(heroFocus).focusable()){
   AsyncImage(w.backdrop.ifBlank{w.poster},null,Modifier.matchParentSize(),contentScale=ContentScale.Crop,alpha=.38f);Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(c.background.copy(alpha=.96f),c.background.copy(alpha=.76f),c.background.copy(alpha=.35f)))))
   Row(Modifier.fillMaxSize().padding(22.dp),horizontalArrangement=Arrangement.spacedBy(24.dp)){
     Column(Modifier.width(155.dp)){AsyncImage(w.poster,w.title,Modifier.fillMaxWidth().height(232.dp).clip(RoundedCornerShape(9.dp)),contentScale=ContentScale.Fit)}
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(11.dp)){
      Text(w.title,color=c.text,fontSize=32.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
      if(w.overview.isNotBlank())Text(w.overview,color=c.text.copy(alpha=.86f),fontSize=13.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
      FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){w.detailFacts().forEach{fact->val shown=DetailFact056.display(fact);PcChip(shown,false,{m.filterSearch056(w.kind,fact)})}}
      ProviderRatingRows(m,w)
      if(w.releaseLabel().isNotBlank())Text(w.releaseLabel(),color=PcGreen,fontSize=14.sp);if(w.isUpcoming())PendingBadge()
      m.user.states[w.key]?.let{s->Text(when(s){WatchState.COMPLETED->"✓ 已看";WatchState.WATCHING->"● 在看";WatchState.PLANNED->"♡ 想看"},color=s.let{WatchVisuals056.colors(it).first()},fontSize=13.sp,fontWeight=FontWeight.SemiBold)}
      m.user.watches.firstOrNull{it.work.key==w.key&&it.work.season==w.season}?.let{Text("继续观看 · ${it.episode} · ${clock(it.position)}",color=PcAccent,fontSize=13.sp)}
     }
    }
   }
   }
  item(key="hero-actions",span={GridItemSpan(maxLineSpan)}){FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){Action("▶ 播放 / 续播",{m.play(w)});Action(if(w.key in m.user.favorites)"★ 已收藏"else"☆ 收藏",{m.toggleFavorite(w)});Action("观看状态",{statusMenu=true});Action("搜索高清源",{m.changePreference("quality");m.details.refresh()});Action("刷新全部资料",{m.details.load(w);m.details.refresh()})}}
  if(w.kind=="tv")item(key="episodes",span={GridItemSpan(maxLineSpan)}){SeasonEpisodes(m,w)}
  item(key="source-heading",span={GridItemSpan(maxLineSpan)}){PcSection("作品资料与播放线路",if(catalog.loading)"正在读取目录 ${catalog.checked}/${catalog.total} · 已到${catalog.groups.size}组"else"${catalog.groups.size}组目录 · ${catalog.failed}站暂不可用"){PcChip("刷新目录",false,m.details::refresh)}}
  if(catalog.groups.isEmpty())item(span={GridItemSpan(maxLineSpan)}){PcEmpty(if(catalog.loading)"正在读取片源目录"else"暂未找到可靠目录","无需先播放，也不强制要求TMDB密钥。可刷新或通过播放按钮继续搜源。")}
  items(catalog.groups,key={it.key}){g->Column(Modifier.fillMaxWidth().background(c.surface,RoundedCornerShape(10.dp)).border(1.dp,if(groupKey==g.key)PcAccent else c.border,RoundedCornerShape(10.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Text(g.site.name,color=c.text,fontSize=14.sp,maxLines=2);Text("${g.road.name} · ${g.road.episodes.size}集",color=c.muted,fontSize=12.sp);PcChip(if(groupKey==g.key)"收起选集"else"查看选集",groupKey==g.key,{groupKey=if(groupKey==g.key)""else g.key});if(w.kind=="movie")g.road.episodes.firstOrNull()?.let{ep->Action("播放此线路",{m.playFromCatalog(w,g,ep)})}
  }}
  catalog.groups.firstOrNull{it.key==groupKey}?.let{g->item(key="source-episodes",span={GridItemSpan(maxLineSpan)}){Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text("${g.site.name} · ${g.road.name}",color=c.text);LazyVerticalGrid(GridCells.Adaptive(100.dp),Modifier.fillMaxWidth().height((((g.road.episodes.size+4)/5)*48).coerceIn(50,220).dp),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){itemsIndexed(g.road.episodes){_,ep->PcChip(ep.name,false,{m.playFromCatalog(w,g,ep)})}}}}}
  if(w.overview.isNotBlank())item(key="overview",span={GridItemSpan(maxLineSpan)}){Column(Modifier.background(c.surface,RoundedCornerShape(10.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){PcSection("剧情简介");Text(w.overview,color=c.text,fontSize=14.sp)}}
  if(w.people.isNotEmpty())item(key="people",span={GridItemSpan(maxLineSpan)}){Column(verticalArrangement=Arrangement.spacedBy(10.dp)){PcSection("导演与演员");LazyRow(horizontalArrangement=Arrangement.spacedBy(14.dp)){items(w.people,key={it.id.ifBlank{it.name}}){p->Column(Modifier.width(94.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){AsyncImage(p.avatar,p.name,Modifier.fillMaxWidth().height(126.dp).clip(RoundedCornerShape(8.dp)).background(c.surface),contentScale=ContentScale.Crop);Text(p.name,color=c.text,fontSize=12.sp,maxLines=2);Text(p.role,color=c.muted,fontSize=11.sp,maxLines=2)}}}}}
  if(related.isNotEmpty())item(key="related-row",span={GridItemSpan(maxLineSpan)}){Column(verticalArrangement=Arrangement.spacedBy(10.dp)){PcSection("相似推荐","一行五部");Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){related.take(5).forEach{w2->Box(Modifier.weight(1f)){CinemaPoster(m,w2,"related")}}}}}
 }
 if(statusMenu)Dialog({statusMenu=false}){Column(Modifier.background(c.surface,RoundedCornerShape(12.dp)).padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){PcSection("观看状态");listOf("想看" to WatchState.PLANNED,"在看" to WatchState.WATCHING,"已看" to WatchState.COMPLETED).forEach{(n,s)->Action(n,{m.setWatchState(w,s);statusMenu=false},Modifier.fillMaxWidth())};Action("清除状态",{m.clearWatchState(w);statusMenu=false})}}
}


