package com.cbdog.ptvbox

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.tv.material3.Text
import androidx.tv.material3.ButtonDefaults
import coil3.compose.AsyncImage
import kotlinx.coroutines.*
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable internal fun activeHud104():Boolean {
    val owner=LocalLifecycleOwner.current
    var active by remember(owner){mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))}
    DisposableEffect(owner){val listener=LifecycleEventObserver{_,_->active=owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)};owner.lifecycle.addObserver(listener);onDispose{owner.lifecycle.removeObserver(listener)}}
    return active
}

/** No second ticker or animation: a sleeping minute boundary timer, suspended off screen. */
@Composable private fun minute104():LocalDateTime {
    val active=activeHud104()
    val time by produceState(LocalDateTime.now(),active){if(active)while(isActive){value=LocalDateTime.now();delay(60_000-System.currentTimeMillis()%60_000)}}
    return time
}
internal object ClockText104 {
    private val clock=DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT)
    private val date=DateTimeFormatter.ofPattern("yyyy.MM.dd",Locale.ROOT)
    private val day=DateTimeFormatter.ofPattern("EEEE",Locale.SIMPLIFIED_CHINESE)
    fun time(t:LocalDateTime)=clock.format(t)
    fun date(t:LocalDateTime)=date.format(t)
    fun day(t:LocalDateTime)=day.format(t)
}

@Composable internal fun HomeClock104(compact:Boolean=false){
    val t=minute104();val c=LocalCinema.current
    Row(Modifier.background(Brush.horizontalGradient(listOf(c.surface,c.raised)),RoundedCornerShape(12.dp))
        .border(1.dp,PcAccent.copy(alpha=.28f),RoundedCornerShape(12.dp)).padding(horizontal=if(compact)10.dp else 14.dp,vertical=7.dp)
        .semantics{contentDescription="首页日期时间 ${ClockText104.date(t)} ${ClockText104.time(t)}"},
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(compact)8.dp else 12.dp)){
        Column{Text(ClockText104.date(t),color=c.text,fontSize=if(compact)10.sp else 12.sp);Text(ClockText104.day(t),color=c.muted,fontSize=10.sp)}
        Box(Modifier.width(1.dp).height(25.dp).background(PcAccent.copy(alpha=.3f)))
        Text(ClockText104.time(t),color=PcCyan,fontSize=if(compact)19.sp else 24.sp,fontFamily=FontFamily.Monospace,fontWeight=FontWeight.SemiBold)
    }
}
@Composable internal fun PlayerClock104(modifier:Modifier=Modifier){
    val t=minute104()
    Text(ClockText104.time(t),color=Color.White,fontSize=18.sp,fontFamily=FontFamily.Monospace,
        modifier=modifier.background(Color(0x66101018),RoundedCornerShape(7.dp)).padding(9.dp,4.dp).semantics{contentDescription="常驻时间 ${ClockText104.time(t)}"})
}

@Composable internal fun ThinProgress104(m:PtvModel,modifier:Modifier=Modifier){
    val active=activeHud104();val position=remember{mutableLongStateOf(0)};val duration=remember{mutableLongStateOf(0)}
    LaunchedEffect(active,m.playing,m.current?.key,m.currentEpisode,if(m.playing)0L else m.position){
        do{position.longValue=m.player.currentPosition.coerceAtLeast(0);duration.longValue=m.player.duration.coerceAtLeast(0);if(!active||!m.playing)break;delay(1000)}while(isActive)
    }
    Canvas(modifier.fillMaxWidth().height(1.5.dp).graphicsLayer().semantics{contentDescription="常驻播放进度";progressBarRangeInfo=ProgressBarRangeInfo(if(duration.longValue>0)(position.longValue.toFloat()/duration.longValue).coerceIn(0f,1f)else 0f,0f..1f)}){
        drawRect(Color.White.copy(alpha=.18f))
        val fraction=if(duration.longValue>0)(position.longValue.toFloat()/duration.longValue).coerceIn(0f,1f)else 0f
        drawRect(Color.White,size=androidx.compose.ui.geometry.Size(size.width*fraction,size.height))
    }
}

@Composable internal fun UpNextCard104(m:PtvModel,next:NextEpisode104,modifier:Modifier=Modifier,focusAllowed:Boolean=true,onFocused:(Boolean)->Unit={}){
    val active=activeHud104();val focus=remember{FocusRequester()}
    val sampled=remember(next.session){mutableLongStateOf(m.player.currentPosition)}
    val end=m.nextEnd104()
    val seconds by remember(end){derivedStateOf{PlaybackPolicy104.seconds(sampled.longValue,end)}}
    // Only the small ring is redrawn at 30 Hz during the final 15 media seconds. Text changes at 1 Hz.
    LaunchedEffect(next.session,m.playing,active){do{sampled.longValue=m.player.currentPosition;if(!active||!m.playing)break;delay(33)}while(isActive)}
    LaunchedEffect(next.session,focusAllowed){if(focusAllowed){withFrameNanos{};focus.requestFocus()}}
    val upNextBg=remember{androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xDE3B1870),Color(0xD1211145),Color(0xDE130A2B)))}
    InputButton({m.playNext104(next.session)},modifier.width(384.dp).background(upNextBg,RoundedCornerShape(14.dp)).border(1.5.dp,Color(0x99A855F7),RoundedCornerShape(14.dp)).focusRequester(focus).onFocusChanged{onFocused(it.isFocused)}
        .semantics{contentDescription="下一集预告 ${next.name}"},colors=ptvButtonColors(Color.Transparent,Color.White),shape=ButtonDefaults.shape(RoundedCornerShape(14.dp)),focusRadius=14.dp,contentPadding=PaddingValues(14.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
            Box(Modifier.width(168.dp).height(96.dp).graphicsLayer().drawWithCache{
                val half=1.6.dp.toPx();val r=8.dp.toPx();val w=size.width;val h=size.height
                val border=Path().apply{moveTo(w/2,half);lineTo(w-r,half);quadTo(w-half,half,w-half,r);lineTo(w-half,h-r);quadTo(w-half,h-half,w-r,h-half);lineTo(r,h-half);quadTo(half,h-half,half,h-r);lineTo(half,r);quadTo(half,half,r,half);close()}
                val measure=PathMeasure(border,false);val segment=Path();val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeWidth=2.8.dp.toPx();strokeCap=Paint.Cap.ROUND}
                onDrawWithContent{drawContent();paint.color=0x66FFFFFF;drawContext.canvas.nativeCanvas.drawPath(border,paint);segment.reset();measure.getSegment(0f,measure.length*PlaybackPolicy104.completed(sampled.longValue,end),segment,true);paint.color=android.graphics.Color.WHITE;drawContext.canvas.nativeCanvas.drawPath(segment,paint)}
            }){
                AsyncImage(next.image,"下一集封面 ${next.name}",Modifier.fillMaxSize().padding(3.5.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xff242632)),contentScale=ContentScale.Crop)
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)){
                Text("下一集 · ${next.name}",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold,maxLines=1)
                if(next.title.isNotBlank())Text(next.title,color=Color(0xFFE9D5FF),fontSize=14.sp,maxLines=2)
                Text("${seconds}秒后播放",color=PcCyan,fontSize=16.sp,fontWeight=FontWeight.SemiBold)
                Text("按确认键立即播放",color=Color(0xFFD8D0F0),fontSize=13.sp)
            }
        }
    }
}
