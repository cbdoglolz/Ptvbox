package com.cbdog.ptvbox

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import kotlinx.coroutines.*

@Composable private fun DetailArtwork040(url:String,label:String?,revision:Int,modifier:Modifier,scale:ContentScale=ContentScale.Crop,alpha:Float=1f,maxW:Int=0,maxH:Int=0){
    val context=LocalContext.current;val request=remember(url,revision,maxW,maxH){
        ImageRequest.Builder(context).data(url)
            .memoryCacheKey("$url|detail-$revision-${maxW}x${maxH}")
            .diskCacheKey("$url|detail-$revision")
            .allowHardware(true)
            .crossfade(false)
            .apply{if(maxW>0&&maxH>0){size(maxW,maxH);precision(coil3.size.Precision.INEXACT)}}
            .build()
    }
    AsyncImage(request,label,modifier,contentScale=scale,alpha=alpha)
}
@Composable private fun AutoFitSingleLineTitle(text:String,color:Color,modifier:Modifier=Modifier){
    val initial=remember(text){when{text.length<=10->36f;text.length<=16->30f;text.length<=24->24f;text.length<=34->19f;else->16f}}
    var fontSize by remember(text){mutableFloatStateOf(initial)}
    Text(
        text=text,
        color=color,
        fontSize=fontSize.sp,
        fontWeight=FontWeight.Bold,
        maxLines=1,
        softWrap=false,
        overflow=TextOverflow.Ellipsis,
        onTextLayout={result->if(result.hasVisualOverflow&&fontSize>12f)fontSize=(fontSize*0.88f).coerceAtLeast(12f)},
        modifier=modifier.fillMaxWidth()
    )
}
@Composable private fun DetailFavoriteAction(selected:Boolean,click:()->Unit){
    val c=LocalCinema.current
    InputButton(click,Modifier.selection051(selected),shape=ButtonDefaults.shape(RoundedCornerShape(8.dp)),colors=ptvButtonColors(c.raised,c.text),contentPadding=PaddingValues(14.dp,10.dp)){
        Text(if(selected)"★ 已收藏" else "☆ 收藏",color=if(selected)Color(0xffffc857) else c.text,fontSize=if(selected)16.sp else 14.sp)
    }
}
@Composable private fun DetailWatchStateAction(state:WatchState?,click:()->Unit){
    val c=LocalCinema.current;val color=state?.let{WatchVisuals056.colors(it).first()}?:c.text
    InputButton(click,shape=ButtonDefaults.shape(RoundedCornerShape(8.dp)),colors=ptvButtonColors(c.raised,c.text),contentPadding=PaddingValues(14.dp,10.dp)){
        Text(when(state){WatchState.COMPLETED->"✓ 已看";WatchState.WATCHING->"● 在看";WatchState.PLANNED->"♡ 想看";null->"观看状态"},color=color,fontSize=14.sp)
    }
}

/** Isolated composable so background site-scan progress (1/30..30/30) NEVER recomposes Hero, Episodes, or Related posters! */
@Composable private fun DetailSourcesSection104(m:PtvModel,w:Work,sourceExpanded:Boolean,onToggleExpanded:()->Unit){
    val catalog by m.details.catalog.collectAsState()
    val c=LocalCinema.current
    var groupKey by rememberSaveable(w.key,w.season){mutableStateOf("")}
    var resolution by rememberSaveable(w.key){mutableStateOf(listOf<Int>())}
    val groups=remember(catalog.groups,m.enabledSiteKeys){catalog.groups.filter{m.siteEnabled(it.site)}.sortedWith(compareBy<CatalogGroup>{SourceDelivery103.downloadOnly(it.road.name)}.thenBy{ResourceLabels040.bytes(ResourceLabels040.label(it)).takeIf{size->size>0}?:Long.MAX_VALUE}.thenBy{it.key})}
    val heights=remember(groups){groups.map{ResourceLabels040.height(ResourceLabels040.label(it))}.filter{it>0}.distinct().sorted()}
    val visible=remember(groups,resolution){groups.filter{resolution.isEmpty()||ResourceLabels040.height(ResourceLabels040.label(it)) in resolution}}
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        SettingsCard("作品资料与播放线路",if(catalog.loading)"正在查找 ${catalog.checked}/${catalog.total} · ${groups.size}组"else"${groups.size}组已知线路 · 按容量从小到大，未知容量末尾"){
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                PcChip(if(sourceExpanded)"收起线路 ▴"else"展开线路 ▾",sourceExpanded,onToggleExpanded)
                Action("查找普通线路与选集",{if(!sourceExpanded)onToggleExpanded();m.details.refresh()})
            }
            if(sourceExpanded){
                if(w.sourceFacts().isNotBlank())Text(w.sourceFacts(),color=c.text,fontSize=13.sp)
                Text("角色资料按提供方返回展示，未返回角色名时不猜测。标签画质等待播放器实际确认。",color=c.muted,fontSize=11.sp)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    PcChip("全部清晰度",resolution.isEmpty(),{resolution=emptyList()})
                    heights.forEach{h->InputButton({resolution=if(h in resolution)resolution-h else resolution+h},colors=ptvButtonColors(if(h in resolution)Color(0xff206e50)else c.raised,c.text)){Text("${h}P",fontSize=13.sp)}}
                }
                if(groups.isEmpty())Text(if(catalog.loading)"正在读取来源，请稍候…"else"尚无目录，可查找普通线路；进入详情不会自动播放。",color=PcAccent,fontSize=13.sp)
            }
        }
        if(sourceExpanded&&visible.isNotEmpty()){
            visible.chunked(4).forEach{rowGroups->
                Row(Modifier.fillMaxWidth().trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    rowGroups.forEach{g->
                        val text=ResourceLabels040.label(g);val size=ResourceLabels040.bytes(text);val height=ResourceLabels040.height(text)
                        Column(Modifier.weight(1f).background(c.surface,RoundedCornerShape(9.dp)).border(1.dp,c.border,RoundedCornerShape(9.dp)).padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                            Text(g.site.name,color=c.text,fontSize=14.sp,maxLines=2);Text(g.road.name,color=c.muted,fontSize=12.sp,maxLines=2)
                            FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){if(height>0)PcTag("${height}P · 标签");if(size>0)PcTag(ResourceLabels040.size(size));ResourceLabels040.tags(text).forEach{PcTag(it)}}
                            PcChip(if(groupKey==g.key)"收起选集"else"${g.road.episodes.size}集 · 选择",groupKey==g.key,{groupKey=if(groupKey==g.key)""else g.key})
                            if(w.kind=="movie")g.road.episodes.firstOrNull()?.let{ep->SourceAction103(m,w,g,ep)}
                        }
                    }
                    repeat(4-rowGroups.size){Spacer(Modifier.weight(1f))}
                }
            }
            groups.firstOrNull{it.key==groupKey}?.let{g->
                Column(verticalArrangement=Arrangement.spacedBy(9.dp)){
                    PcSection("${g.site.name} · ${g.road.name}")
                    LazyRow(Modifier.fillMaxWidth().trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        itemsIndexed(g.road.episodes){_,ep->SourceAction103(m,w,g,ep,Modifier.width(160.dp).height(64.dp))}
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class,ExperimentalComposeUiApi::class)
@Composable internal fun CinemaDetail040(m:PtvModel){
    val fresh by m.details.work.collectAsState();val raw=fresh?.takeIf{it.key==m.detail?.key}?:m.detail?:return;val (w,art)=presented050(m,raw,priority=true)
    val related by m.details.related.collectAsState();val collection by m.details.collection.collectAsState();val versions by m.details.versions.collectAsState();val artwork by m.details.artwork.collectAsState();val refreshing by m.details.refreshing.collectAsState()
    val series by m.details.series.collectAsState();val seriesLoading by m.details.seriesLoading.collectAsState()
    val relatedBusy by m.details.relatedLoading.collectAsState();val relatedMore by m.details.relatedMore.collectAsState();val c=LocalCinema.current;val actionScope=rememberCoroutineScope();val actionFocus=remember{FocusRequester()}
    var sourceExpanded by rememberSaveable(w.key){mutableStateOf(false)};var statusMenu by remember{mutableStateOf(false)}
    var scrollTopToken by remember(w.key){mutableIntStateOf(0)}
    val resumeEpNum=if(w.kind=="tv")m.user.watches.firstOrNull{it.work.key==w.key&&it.work.season==w.season}?.let{Identity.episode(it.episode)}else null
    val deferFocusToEpisode=m.endedFocus105?.let{it.workKey==w.key&&it.season==w.season}==true||resumeEpNum!=null&&(seriesLoading||series?.episodes?.any{it.number==resumeEpNum}==true)
    LaunchedEffect(w.key,deferFocusToEpisode){if(!deferFocusToEpisode){withFrameNanos{};runCatching{actionFocus.requestFocus()}}}
    val primaryRating=remember(m.preferencesRevision){m.config.text("primary_rating","douban")}
    val secondaryRating=remember(m.preferencesRevision){m.config.flag("secondary_rating",true)}

    Box(Modifier.fillMaxSize().trapFocusEdges104(down=true,right=true)){
        DetailArtwork040(m.metadata.doubanHdImage(w.backdrop.ifBlank{w.poster}),null,artwork,Modifier.fillMaxSize(),ContentScale.Crop,.34f,480,270)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.background.copy(alpha=.58f),c.background.copy(alpha=.82f),c.background.copy(alpha=.96f)))))
        NativePosterWall104(
            m=m,
            works=related,
            rowTag="related",
            modifier=Modifier.fillMaxSize(),
            columns=5,
            loading=relatedBusy,
            hasMore=relatedMore,
            onLoadMore=m.details::moreSimilar,
            loadingText="正在加载下一页片单…",
            scrollToTopToken=scrollTopToken,
            headerContent={
                Column(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
                    Row(Modifier.fillMaxWidth().background(Color(0xBD101322),RoundedCornerShape(14.dp)).border(1.dp,c.border.copy(alpha=.75f),RoundedCornerShape(14.dp)).padding(20.dp),horizontalArrangement=Arrangement.spacedBy(24.dp),verticalAlignment=Alignment.CenterVertically){
                        DetailArtwork040(w.poster,w.title,artwork,Modifier.width(178.dp).height(252.dp).clip(RoundedCornerShape(10.dp)),ContentScale.Fit,1f,320,480)
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(12.dp)){
                            ProviderRatingRows(m,w)
                            if(art?.logo?.isNotBlank()==true)AsyncImage(art.logo,w.title,Modifier.widthIn(max=500.dp).height(92.dp),contentScale=ContentScale.Fit)else AutoFitSingleLineTitle(w.title,c.text)
                            if(w.overview.isNotBlank())Text(w.overview,color=c.text,fontSize=14.sp,maxLines=4,overflow=TextOverflow.Ellipsis)
                            FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){w.detailFacts().forEach{fact->PcChip(DetailFact056.display(fact),false,{m.filterSearch056(w.kind,fact)})}}
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){if(w.releaseLabel().isNotBlank())Text(w.releaseLabel(),color=PcGreen,fontSize=14.sp);if(w.isUpcoming())PendingBadge()}
                            val progress=m.user.watches.firstOrNull{it.work.key==w.key&&it.work.season==w.season}
                            Text(progress?.let{"继续观看 · ${it.episode} · ${clock(it.position)}"}?:when(m.user.states[w.key]){WatchState.COMPLETED->"✓ 已看";WatchState.WATCHING->"● 在看";WatchState.PLANNED->"♡ 想看";null->"尚未观看"},color=PcAccent,fontSize=13.sp)
                        }
                    }
                    FlowRow(Modifier.trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                        Action("▶ 播放 / 续播",{m.play(w)},Modifier.focusRequester(actionFocus).border(1.dp,PcAccent.copy(alpha=.65f),RoundedCornerShape(8.dp)));DetailFavoriteAction(w.key in m.user.favorites){m.toggleFavorite(w)};DetailWatchStateAction(m.user.states[w.key]){statusMenu=true}
                        Action("搜索高清源",{sourceExpanded=true;m.details.refresh(true)});Action(if(refreshing)"刷新资料中…"else"刷新全部资料",{if(!refreshing){m.details.refreshAll();actionScope.launch{m.artworkQueue.invalidate(w)}}});Action("校正季集关联",{m.seasonCorrectionRequest++})
                    }
                    if(w.kind=="tv")SeasonEpisodes040(m,w)
                    DetailSourcesSection104(m,w,sourceExpanded){sourceExpanded=!sourceExpanded}
                    if(w.facts.companies.isNotEmpty())Column(verticalArrangement=Arrangement.spacedBy(12.dp)){PcSection("出品与播出");LazyRow(Modifier.trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(14.dp)){items(w.facts.companies,key={it.role+it.id}){co->Column(Modifier.width(144.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){InputButton({m.openCredit055(w,company=co)},Modifier.fillMaxWidth(),shape=androidx.tv.material3.ButtonDefaults.shape(RoundedCornerShape(10.dp)),contentPadding=PaddingValues(8.dp)){if(co.logo.isNotBlank())DetailArtwork040(co.logo,co.name,artwork,Modifier.width(118.dp).height(52.dp),ContentScale.Fit,1f,240,110)else Text(co.name,color=c.text,maxLines=2)};Text(co.name,color=c.text,fontSize=13.sp,maxLines=2);Text(co.role,color=c.muted,fontSize=11.sp)}}}}
                    if(w.people.isNotEmpty())Column(verticalArrangement=Arrangement.spacedBy(12.dp)){PcSection("导演与演员 · 点击头像查看参与作品");LazyRow(Modifier.trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(14.dp)){items(w.people,key={it.id.ifBlank{it.name}}){p->Column(Modifier.width(116.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){InputButton({m.openCredit055(w,person=p)},Modifier.fillMaxWidth(),shape=androidx.tv.material3.ButtonDefaults.shape(RoundedCornerShape(10.dp)),contentPadding=PaddingValues(0.dp)){DetailArtwork040(p.avatar,p.name,artwork,Modifier.fillMaxWidth().height(150.dp).background(c.surface),ContentScale.Crop,1f,220,280)};Text(p.name,color=c.text,fontSize=13.sp,maxLines=2);Text(p.role,color=c.muted,fontSize=11.sp,maxLines=3)}}}}
                    if(collection.isNotEmpty())Column(verticalArrangement=Arrangement.spacedBy(12.dp)){PcSection(w.facts.collectionName.ifBlank{"同系列作品"});LazyRow(Modifier.trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(4.dp)){items(collection,key={it.key}){item->Box(Modifier.width(138.dp)){CinemaPoster(m,item,"collection",primaryRating,secondaryRating)}}}}
                    if(versions.isNotEmpty())Column(verticalArrangement=Arrangement.spacedBy(12.dp)){PcSection("相关版本 · 不同目录或年份来源，请核对");LazyRow(Modifier.trapFocusEdges104(right=true),horizontalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(4.dp)){items(versions,key={it.key}){item->
                        val srcName=when{
                            item.provider=="douban"->"豆瓣"
                            item.provider=="tmdb"->"TMDB"
                            item.provider=="anilist"->"AniList"
                            item.provider=="bangumi"->"Bangumi"
                            item.provider=="netflix"->"Netflix"
                            item.provider.startsWith("site_")->m.availableSites.firstOrNull{"site_${it.key}"==item.provider}?.name?:item.provider.removePrefix("site_")
                            else->item.provider.ifBlank{"未知来源"}
                        }
                        val kindTag=if(item.kind=="movie")"电影" else "剧集"
                        Column(Modifier.width(138.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                            CinemaPoster(m,item,"versions",primaryRating,secondaryRating)
                            Text("来源：$srcName · $kindTag",color=PcCyan,fontSize=10.5.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.fillMaxWidth().background(Color(0x551B2740),RoundedCornerShape(4.dp)).padding(horizontal=6.dp,vertical=2.dp))
                        }
                    }}}
                    if(related.isNotEmpty())PcSection("关联与相似推荐","同系列电影 / 剧集优先 · 一行五部 · 末行自动翻页")
                }
            },
            footerContent=if(!relatedMore&&!relatedBusy&&related.isNotEmpty()){{MoreHint051(false,false){}}}else null
        )
    }
    if(statusMenu)WatchPicker056("观看状态",m.user.states[w.key],{state->if(state==null)m.clearWatchState(w)else m.setWatchState(w,state);statusMenu=false},{statusMenu=false})
}
