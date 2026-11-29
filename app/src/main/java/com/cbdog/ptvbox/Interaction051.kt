package com.cbdog.ptvbox
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

val SelectionBrush051=Brush.horizontalGradient(listOf(Color(0xff53D7FF),Color(0xffB87CFF),Color(0xffF0A2FF)))
fun Modifier.selection051(selected:Boolean):Modifier=this.semantics{this.selected=selected}.then(if(selected)border(1.5.dp,SelectionBrush051,RoundedCornerShape(8.dp))else Modifier)
/** Status markers use outline-only emphasis so their label remains readable over the dark player UI. */
fun Modifier.outputline051(selected:Boolean,width:androidx.compose.ui.unit.Dp=1.dp):Modifier=
    semantics{this.selected=selected}.then(if(selected)border(width,SelectionBrush051,RoundedCornerShape(8.dp))else Modifier)
@Composable fun Modifier.focusOutline051(shape:RoundedCornerShape=RoundedCornerShape(8.dp),width:androidx.compose.ui.unit.Dp=1.dp):Modifier{
    var focused by remember{mutableStateOf(false)}
    return onFocusChanged{focused=it.isFocused}.then(if(focused)border(width,SelectionBrush051,shape)else Modifier)
}
fun Modifier.trapFocusEdges104(
 up:Boolean=false,
 down:Boolean=false,
 left:Boolean=false,
 right:Boolean=false
):Modifier=this.focusProperties{
 onExit={
  val block=(up&&requestedFocusDirection==FocusDirection.Up)||
   (down&&requestedFocusDirection==FocusDirection.Down)||
   (left&&requestedFocusDirection==FocusDirection.Left)||
   (right&&requestedFocusDirection==FocusDirection.Right)
  if(block)cancelFocusChange()
 }
}.focusGroup()
fun lastRow051(focusKey:Any?,dataKeys:Set<Any>,rows:List<Triple<Any,Int,Int>>):Boolean {val last=rows.filter{it.first in dataKeys}.maxByOrNull{it.third}?:return false;return focusKey in dataKeys&&rows.any{it.first==focusKey&&it.second>=0&&it.second==last.second}&&last.first==dataKeys.lastOrNull()}
fun Modifier.pagedDown051(state:LazyGridState,keys:List<Any>,focused:()->Any?,busy:Boolean,more:Boolean,load:()->Unit)=pagedDown051(state,keys,focused,busy,more,{},load)
fun Modifier.pagedDown051(state:LazyGridState,keys:List<Any>,focused:()->Any?,busy:Boolean,more:Boolean,onHint:(String)->Unit,load:()->Unit)=onPreviewKeyEvent{e->
 if(e.key!=Key.DirectionDown)false
 else{
  val cur=focused()
  val visible=state.layoutInfo.visibleItemsInfo
  val atLastDataRow=cur!=null&&lastRow051(cur,keys.toSet(),visible.map{Triple(it.key,it.row,it.index)})
  if(atLastDataRow){
   if(e.type==KeyEventType.KeyDown&&e.nativeKeyEvent.repeatCount==0){
    if(!busy&&more){onHint("正在加载下一页片单…");load()}
    else if(!busy&&!more){onHint("已显示当前全部片单")}
   }
   true
  }else if(!state.canScrollForward&&keys.isEmpty()&&visible.isNotEmpty()){
   true
  }else false
 }
}
@Composable fun MoreHint051(busy:Boolean,more:Boolean,load:()->Unit){
 val c=LocalCinema.current
 Row(
  Modifier.fillMaxWidth()
   .background(if(busy)Color(0xFF28204A)else c.surface,RoundedCornerShape(8.dp))
   .border(1.dp,if(busy||more)PcAccent.copy(alpha=.55f)else c.border,RoundedCornerShape(8.dp))
   .clickable(enabled=!busy&&more,onClick=load)
   .padding(horizontal=16.dp,vertical=14.dp),
  horizontalArrangement=Arrangement.SpaceBetween
 ){
  Text(
   when{
    busy->"正在加载更多片单，请稍候…"
    more->"↓ 已到底行 · 再按一次下键加载更多（或点击这里）"
    else->"已显示当前全部内容"
   },
   color=if(busy||more)PcAccent else c.muted,
   fontSize=13.5.sp
  )
 }
}
object Episodes051 {
 fun names(kind:String,current:String,selected:Candidate?,candidates:List<Candidate>,roads:Map<String,List<Episode>>,fallbackEpisodes:List<String> = emptyList()):List<String>{
  val entries=selected?.let{roads[it.sourceId]?:roads[it.site.key+"|"+it.road]}.orEmpty()
  if(kind=="movie")return if(entries.size>1)entries.map{it.name}.distinct()else listOf(current.ifBlank{"正片"})
  val entryNames=entries.map{it.name}.distinct()
  val entriesContainCurrent=current.isBlank()||entryNames.any{Identity.sameEpisode(it,current)}
  if(entryNames.size>1&&entriesContainCurrent&&fallbackEpisodes.size<=entryNames.size)return entryNames
  val bestRoad=roads.values.maxByOrNull{it.size}.orEmpty().map{it.name}.distinct()
  val bestContainsCurrent=current.isBlank()||bestRoad.any{Identity.sameEpisode(it,current)}
  if(fallbackEpisodes.size>1&&(fallbackEpisodes.size>maxOf(entryNames.size,bestRoad.size)||(!entriesContainCurrent&&!bestContainsCurrent))){
   val merged=if(current.isNotBlank()&&fallbackEpisodes.none{Identity.sameEpisode(it,current)})fallbackEpisodes+current else fallbackEpisodes
   return merged.distinct().sortedBy{Identity.episode(it)?:Int.MAX_VALUE}
  }
  if(entryNames.size>1&&entriesContainCurrent)return entryNames
  if(bestRoad.size>1&&bestContainsCurrent)return bestRoad
  val fromCandidates=(listOf(current)+candidates.filter{Identity.episode(it.episode.name)!=null}.map{it.episode.name}).filter{it.isNotBlank()}.distinct()
  if(fromCandidates.size>1)return fromCandidates.sortedBy{Identity.episode(it)?:Int.MAX_VALUE}
  if(fallbackEpisodes.size>1)return fallbackEpisodes.distinct().sortedBy{Identity.episode(it)?:Int.MAX_VALUE}
  return fromCandidates.sortedBy{Identity.episode(it)?:Int.MAX_VALUE}
 }
 fun fallbackPosition(current:Long,target:Long)=maxOf(current,target,0)
}
