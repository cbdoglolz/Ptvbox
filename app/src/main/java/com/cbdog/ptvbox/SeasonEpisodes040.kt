package com.cbdog.ptvbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Text
import coil3.compose.AsyncImage

import java.time.LocalDate
import java.time.LocalTime

internal enum class EpisodeReleaseState104 { RELEASED, AIRING_TODAY, UNRELEASED }
internal object EpisodeAvailability104 {
    fun state(
        epAirDate:String,
        workReleaseDate:String,
        today:LocalDate=LocalDate.now(),
        nowTime:LocalTime=LocalTime.now(),
        epNumber:Int=0,
        siteMaxEp:Int?=null
    ):Pair<EpisodeReleaseState104,String>{
        val epDate=parseDate(epAirDate)
        if(epDate!=null){
            return when{
                epDate.isAfter(today)->EpisodeReleaseState104.UNRELEASED to epDate.toString()
                epDate.isEqual(today)->(if(nowTime.hour<18)EpisodeReleaseState104.AIRING_TODAY else EpisodeReleaseState104.RELEASED) to epDate.toString()
                else->EpisodeReleaseState104.RELEASED to epDate.toString()
            }
        }
        val workDate=parseDate(workReleaseDate)
        if(workDate!=null&&workDate.isAfter(today)){
            return EpisodeReleaseState104.UNRELEASED to workDate.toString()
        }
        if(siteMaxEp!=null&&epNumber>siteMaxEp){
            return EpisodeReleaseState104.UNRELEASED to "更新至第${siteMaxEp}集"
        }
        return EpisodeReleaseState104.RELEASED to ""
    }
    private fun parseDate(raw:String):LocalDate?{
        val s=raw.trim().take(10)
        if(s.length!=10)return null
        return runCatching{LocalDate.parse(s)}.getOrNull()
    }
}

@Composable internal fun SeasonEpisodes040(m:PtvModel,w:Work){
    val series by m.details.series.collectAsState();val catalog by m.details.catalog.collectAsState();val status by m.details.seriesStatus.collectAsState();val loading by m.details.seriesLoading.collectAsState();val c=LocalCinema.current
    var manual by remember{mutableStateOf(false)};var id by remember{mutableStateOf("")}
    var detailsExpanded by remember(w.key,m.preferencesRevision){mutableStateOf(m.config.episodeDetailsExpanded())}
    val ended=m.endedFocus105?.takeIf{it.workKey==w.key&&it.season==w.season}
    val siteMaxEp=remember(catalog.groups,w.key,w.year,series?.episodes?.size){
        EpisodeSchedule104.siteUpdatedTo(catalog.groups,w,series?.episodes?.size?:0)
    }
    val watchByEp=remember(w.key,w.season,m.user.watches){
        m.user.watches.asSequence()
            .filter{it.work.key==w.key&&it.work.season==w.season}
            .mapNotNull{rec->Identity.episode(rec.episode)?.let{it to rec}}
            .toMap()
    }
    val resumeEpNum=ended?.episode?.let(Identity::episode)?:remember(w.key,w.season,m.user.watches){m.user.watches.firstOrNull{it.work.key==w.key&&it.work.season==w.season}?.let{Identity.episode(it.episode)}}
    val resumeEpFocus=remember(w.key,w.season){FocusRequester()}
    var autoFocusedResume by remember(w.key,w.season){mutableStateOf(false)}
    LaunchedEffect(m.seasonCorrectionRequest){if(m.seasonCorrectionRequest>0)manual=true}
    Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
        Column(verticalArrangement=Arrangement.spacedBy(3.dp)){
            Row(
                verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(12.dp)
            ){
                Text("季与单集",color=c.text,fontSize=19.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold)
                PcChip(
                    if(detailsExpanded)"折叠单集详情"else"加载单集详情",
                    detailsExpanded,
                    {
                        detailsExpanded=!detailsExpanded
                        m.config.setEpisodeDetailsExpanded(detailsExpanded)
                    }
                )
                Text("部分设备展开后可能卡顿，可随时折叠",color=c.muted,fontSize=11.5.sp,maxLines=1)
            }
            if(status.isNotBlank())Text(status,color=c.muted,fontSize=12.sp,maxLines=1)
        }
        series?.let{show->
            if(!detailsExpanded){
                LaunchedEffect(show.id,show.episodes,ended?.serial){
                    val resumeIdx=resumeEpNum?.let{num->show.episodes.indexOfFirst{it.number==num}}?:-1
                    if(resumeIdx>=0&&!autoFocusedResume){
                        autoFocusedResume=true
                        withFrameNanos{}
                        runCatching{resumeEpFocus.requestFocus()}
                    }
                }
                if(show.seasons.size>1){
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                        show.seasons.forEach{season->
                            PcChip("${season.name} · ${season.count}集",w.season==season.number,{m.details.selectSeason(season.number)})
                        }
                    }
                }else show.seasons.firstOrNull()?.let{season->Text("${season.name} · ${season.year} · ${season.count}集",color=PcAccent,fontSize=13.sp)}
                FlowRow(
                    Modifier.fillMaxWidth().trapFocusEdges104(right=true),
                    horizontalArrangement=Arrangement.spacedBy(8.dp),
                    verticalArrangement=Arrangement.spacedBy(8.dp)
                ){
                    show.episodes.forEach{episode->
                        val focusReq=if(resumeEpNum!=null&&episode.number==resumeEpNum)resumeEpFocus else null
                        val mark=m.user.episodeMarks[episodeRef(w,episode.number)]?:EpisodeMark()
                        EpisodeCompactTile104(m,w,episode,watchByEp[episode.number],mark,focusReq,siteMaxEp)
                    }
                }
            }else{
                ExpandedSeasonEpisodes104(m,w,show,watchByEp,resumeEpNum,ended,resumeEpFocus,autoFocusedResume,siteMaxEp){autoFocusedResume=true}
            }
        }
        if(series==null&&loading){
            if(detailsExpanded){
                LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(4.dp)){items(6){EpisodeSkeleton055()}}
            }else{
                Text("正在读取季与集数…",color=c.muted,fontSize=13.sp)
            }
        }
        if(series==null&&ended!=null){
            val lastFocus=remember(ended.serial){FocusRequester()};val fallbackState=rememberLazyListState()
            LaunchedEffect(ended.serial){val index=ended.names.indexOfFirst{Identity.sameEpisode(it,ended.episode)}.coerceAtLeast(0);fallbackState.scrollToItem(index);withFrameNanos{};lastFocus.requestFocus()}
            Text("已播放集数 · 来自当前片源目录",color=c.muted,fontSize=12.sp)
            LazyRow(state=fallbackState,horizontalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(4.dp)){
                items(ended.names,key={it}){name->Action(name,{m.play(w,name,true)},Modifier.then(if(Identity.sameEpisode(name,ended.episode))Modifier.focusRequester(lastFocus).semantics{contentDescription="最后播放 $name"}else Modifier))}
            }
        }
    }
    if(manual)Dialog({manual=false}){SettingsCard("校正TMDB季集关联","不影响豆瓣关联、收藏与进度；没有Key也可通过普通来源目录选择集数。"){
        Entry(id,{id=it},"数字TMDB剧集ID")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Action("确认关联",{if(id.isNotBlank()){m.details.linkSeries(id.trim());manual=false}});Action("配置密钥",{manual=false;m.settingsSection="metadata";m.utility("settings")});Action("关闭",{manual=false})}
    }}
}

@Composable private fun ExpandedSeasonEpisodes104(
    m:PtvModel,
    w:Work,
    show:SeriesMeta,
    watchByEp:Map<Int,Watch>,
    resumeEpNum:Int?,
    ended:EndFocus105?,
    resumeEpFocus:FocusRequester,
    autoFocusedResume:Boolean,
    siteMaxEp:Int?,
    markAutoFocused:()->Unit
){
    val c=LocalCinema.current
    val epRowState=rememberLazyListState()
    var focusedEpisode by remember(w.key,show.id){mutableStateOf<EpisodeMeta?>(null)}
    var episodeInteracted by remember(w.key,show.id){mutableStateOf(false)}
    var synopsisExpanded by remember(w.key,show.id){mutableStateOf(false)}
    LaunchedEffect(focusedEpisode?.number){synopsisExpanded=false}
    LaunchedEffect(show.id,show.episodes,ended?.serial){
        val resumeIdx=resumeEpNum?.let{num->show.episodes.indexOfFirst{it.number==num}}?:-1
        if(resumeIdx>=0&&!autoFocusedResume){
            val ep=show.episodes[resumeIdx]
            focusedEpisode=ep;episodeInteracted=true;markAutoFocused()
            epRowState.scrollToItem((resumeIdx-1).coerceAtLeast(0))
            withFrameNanos{}
            runCatching{resumeEpFocus.requestFocus()}
        }else{
            val selected=focusedEpisode?.number?.let{number->show.episodes.firstOrNull{it.number==number}}
            focusedEpisode=selected?:show.episodes.firstOrNull{it.overview.isNotBlank()}?:show.episodes.firstOrNull()
        }
    }
    if(show.seasons.size>1)LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(3.dp)){
        items(show.seasons,key={it.number}){season->InputButton({m.details.selectSeason(season.number)},Modifier.width(124.dp),shape=androidx.tv.material3.ButtonDefaults.shape(RoundedCornerShape(10.dp)),contentPadding=PaddingValues(5.dp),colors=ptvButtonColors(if(w.season==season.number)c.raised else c.surface,c.text)){
            Column(verticalArrangement=Arrangement.spacedBy(6.dp)){
                if(season.poster.isNotBlank())AsyncImage(season.poster,season.name,Modifier.fillMaxWidth().height(174.dp),contentScale=ContentScale.Fit)
                Text("${if(w.season==season.number)"✓ "else""}${season.name}",color=c.text,fontSize=13.sp,maxLines=2)
                Text("${season.year} · ${season.count}集",color=c.muted,fontSize=11.sp)
            }
        }}
    }else show.seasons.firstOrNull()?.let{season->Text("${season.name} · ${season.year} · ${season.count}集",color=PcAccent,fontSize=13.sp)}
    LazyRow(Modifier.trapFocusEdges104(right=true),state=epRowState,horizontalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(4.dp)){
        items(show.episodes,key={it.number},contentType={"episode"}){episode->
            val focusReq=if(resumeEpNum!=null&&episode.number==resumeEpNum)resumeEpFocus else null
            val mark=m.user.episodeMarks[episodeRef(w,episode.number)]?:EpisodeMark()
            EpisodeCard054(m,w,episode,selected=episodeInteracted&&focusedEpisode?.number==episode.number,cardFocusRequester=focusReq,progress=watchByEp[episode.number],mark=mark,siteMaxEp=siteMaxEp){focusedEpisode=it;episodeInteracted=true}
        }
    }
    focusedEpisode?.let{episode->EpisodeSynopsis060(episode,synopsisExpanded,{synopsisExpanded=!synopsisExpanded})}
}

@Composable private fun EpisodeSynopsis060(episode:EpisodeMeta,expanded:Boolean,toggle:()->Unit,modifier:Modifier=Modifier){
    val c=LocalCinema.current
    val text=episode.overview.trim()
    val expandable=text.length>72
    var focused by remember(episode.number){mutableStateOf(false)}
    Column(modifier,verticalArrangement=Arrangement.spacedBy(6.dp)){
        Row(
            Modifier.background(androidx.compose.ui.graphics.Color(0xCC241C3D),RoundedCornerShape(7.dp))
                .padding(horizontal=10.dp,vertical=5.dp),
            verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.spacedBy(8.dp)
        ){
            Text("第${episode.number}集简介",color=androidx.compose.ui.graphics.Color(0xFFE9D5FF),fontSize=13.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.Bold,maxLines=1)
            if(episode.title.isNotBlank())Text("· ${episode.title}",color=androidx.compose.ui.graphics.Color.White,fontSize=13.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        InputButton({if(expandable)toggle()},Modifier.fillMaxWidth().heightIn(min=58.dp,max=if(expanded)210.dp else 96.dp).onFocusChanged{focused=it.isFocused}.semantics{contentDescription="第${episode.number}集简介"+(if(focused)" · 当前焦点" else "")},shape=androidx.tv.material3.ButtonDefaults.shape(RoundedCornerShape(8.dp)),colors=ptvButtonColors(c.raised,c.text),contentPadding=PaddingValues(10.dp,8.dp)){
            Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text(
                    text.ifBlank{"本集暂未提供简介"},
                    color=if(text.isBlank())c.muted else c.text,
                    fontSize=13.sp,
                    lineHeight=18.sp,
                    maxLines=if(expanded)Int.MAX_VALUE else 2,
                    overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                if(expandable)Text(if(expanded)"点按折叠简介" else "点按展开简介",color=PcAccent,fontSize=11.sp,maxLines=1)
            }
        }
    }
}
