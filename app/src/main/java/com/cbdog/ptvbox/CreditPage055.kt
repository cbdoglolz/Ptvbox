package com.cbdog.ptvbox
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
data class BrowseReturn055(val screen:String,val work:Work?,val credit:CreditPage055?,val row:String,val focus:String)
class CreditPage055(val owner:Work,val person:PersonCredit?=null,val company:CompanyCredit?=null){
 val id get()=person?.let{"person:${it.provider}:${it.id}:${it.name}"}?:"company:${company?.role}:${company?.id}"
 val title get()=person?.name?:company?.name.orEmpty()
 var rows by mutableStateOf<List<Work>>(emptyList());var loading by mutableStateOf(false);var error by mutableStateOf("");var page=0;var more by mutableStateOf(true)
}
@Composable internal fun CreditWorksPage055(m:PtvModel){
 val page=m.creditPage055?:return
 val backFocus=remember(page.id){FocusRequester()}
 var visibleLimit by remember(page.id){mutableIntStateOf(20)}
 val shownRows=remember(page.rows,visibleLimit){page.rows.take(visibleLimit)}
 val hasMore=shownRows.size<page.rows.size||page.more
 // Ensure cursor is NEVER lost when entering an Actor/Person or Studio/Company page!
 LaunchedEffect(page.id){
  withFrameNanos{}
  if(page.rows.isEmpty())runCatching{backFocus.requestFocus()}
 }
 Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp)){
  PcSection(page.title,if(page.person!=null)"演职人员参与作品"else page.company?.role.orEmpty()){
   Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
    PcChip("← 返回原作品",false,m::back,Modifier.focusRequester(backFocus))
    PcChip("刷新作品",false,{visibleLimit=20;m.loadCredit055(true)})
   }
  }
  if(page.error.isNotBlank())Text(page.error,color=PcAccent)
  if(!m.tmdbConfigured&&page.person?.provider!="douban")PcChip("配置TMDB Key",false,{m.settingsSection="metadata";m.utility("settings")})
  Text(if(page.loading)"正在加载作品与评分…"else"已显示 ${shownRows.size}部作品 · 每次加载20部，自动翻页加载更多",color=LocalCinema.current.muted)
  NativePosterWall104(
   m=m,
   works=shownRows,
   rowTag="credit-${page.id}",
   modifier=Modifier.weight(1f).fillMaxWidth(),
   columns=5,
   loading=page.loading,
   hasMore=hasMore,
   onLoadMore={
    if(shownRows.size<page.rows.size)visibleLimit+=20
    else{visibleLimit+=20;m.loadCredit055()}
   },
   loadingText="正在加载下一页片单…",
   requestInitialFocus=true,
   emptyContent=if(!page.loading){{PcEmpty("暂无作品",page.error.ifBlank{"提供方尚未返回作品，可刷新重试；原作品关联保留。"})}}else null,
   footerContent=if(!hasMore&&!page.loading&&shownRows.isNotEmpty()){{MoreHint051(false,false){}}}else null
  )
 }
}
