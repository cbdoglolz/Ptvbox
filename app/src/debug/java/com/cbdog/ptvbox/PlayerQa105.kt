package com.cbdog.ptvbox

import android.app.Instrumentation
import android.view.KeyEvent
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicInteger

/** Real HTTP/decoder and input tests. All mutable owner data is isolated in qa105 storage. */
internal object PlayerQa105 {
    private class Server(val video:ByteArray):AutoCloseable {
        val socket=ServerSocket(0,16,InetAddress.getByName("127.0.0.1"))
        val base="http://127.0.0.1:${socket.localPort}"
        @Volatile var ready=false
        @Volatile var allFail=false
        @Volatile var throttle=true
        @Volatile var probeStall=false
        val details=AtomicInteger();val stalled=AtomicInteger();val good=AtomicInteger()
        val episodes=(1..3).map{Episode("第%02d集".format(it),"$base/video?ep=$it")}
        init{Thread{while(!socket.isClosed)try{val peer=socket.accept();Thread{peer.use{
            try{it.soTimeout=4000;val reader=it.getInputStream().bufferedReader();val first=reader.readLine().orEmpty();val headers=mutableMapOf<String,String>();while(true){val line=reader.readLine();if(line.isNullOrBlank())break;if(':' in line)headers[line.substringBefore(':').lowercase()]=line.substringAfter(':').trim()}
                val path=first.split(' ').getOrNull(1).orEmpty();val api=path.startsWith("/vod")||path.startsWith("/live")
                val live=path.startsWith("/live");if(live)details.incrementAndGet()
                val body=if(api){val eps=if(live)listOf(Episode("线路1","$base/stall"),Episode("线路2",if(allFail)"$base/bad"else"$base/video?live=1"))else episodes
                    val row=JSONObject().put("vod_id",if(live)"match105"else"105").put("vod_name",if(live)"测试比赛105"else"续播演示105").put("vod_year","2026").put("vod_content",if(live&&!ready)"比赛未开始"else"正在直播").put("vod_play_from","测试线路").put("vod_play_url",if(live&&!ready)""else eps.joinToString("#"){e->e.name+"$"+e.url})
                    JSONObject().put("list",JSONArray().put(row)).toString().toByteArray()
                }else video
                if(path.startsWith("/bad")){it.getOutputStream().write("HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray());return@use}
                val range=headers["range"].orEmpty();val start=if(api)0 else Regex("bytes=(\\d+)-").find(range)?.groupValues?.get(1)?.toInt()?.coerceIn(0,body.lastIndex)?:0
                val requestedEnd=Regex("bytes=\\d+-(\\d+)").find(range)?.groupValues?.get(1)?.toIntOrNull()
                val end=requestedEnd?.coerceIn(start,body.lastIndex)?:body.lastIndex;val ranged=!api&&range.isNotBlank();val count=end-start+1
                val header="HTTP/1.1 ${if(ranged)"206 Partial Content"else"200 OK"}\r\nContent-Type: ${if(api)"application/json; charset=utf-8"else"video/mp4"}\r\nContent-Length: $count\r\nAccept-Ranges: bytes\r\n"+(if(ranged)"Content-Range: bytes $start-$end/${body.size}\r\n"else"")+"Connection: close\r\n\r\n"
                val out=it.getOutputStream();out.write(header.toByteArray());if(first.startsWith("HEAD"))return@use
                if(path.startsWith("/stall")&&(requestedEnd!=4095||probeStall)){stalled.incrementAndGet();out.write(body,start,minOf(64,count));out.flush();repeat(24){n->Thread.sleep(1000);if(socket.isClosed)return@use;out.write(body[start+64+n].toInt());out.flush()}}
                else{if(path.contains("live=1")&&requestedEnd!=4095)good.incrementAndGet();var offset=start;while(offset<=end){val length=minOf(8192,end-offset+1);out.write(body,offset,length);out.flush();offset+=length;if(throttle&&!api&&requestedEnd!=4095)Thread.sleep(55)}}
            }catch(_:Exception){}
        }}.apply{isDaemon=true;start()}}catch(_:Exception){}}.apply{isDaemon=true;start()}}
        override fun close(){socket.close()}
    }
    private fun <T> read(i:Instrumentation,block:()->T):T{var result:Any?=null;i.runOnMainSync{result=block()};@Suppress("UNCHECKED_CAST")return result as T}
    private fun labels(i:Instrumentation)=ExperienceQa104.labels(i)
    private fun focused(i:Instrumentation,label:String)=ExperienceQa104.focused(i,label)
    fun run(i:Instrumentation,root:PtvModel,a:MainActivity):JSONObject {
        val out=JSONObject();val app=ExperienceQa104.app(i,"qa105");val holder=ViewModelStore();var model:PtvModel?=null
        val external=i.targetContext.getExternalFilesDir(null)!!
        fun stage(s:String){File(external,"qa105-stage.txt").writeText(s)}
        Server(File(external,"qa105-video.mp4").readBytes()).use{server->
            val db=Library(app);db.prefs.edit().putBoolean("incognito",true).putBoolean("qa_home_disabled",true).putBoolean("danmaku_enabled",false).putBoolean("auto_skip",false).putBoolean("auto_next_episode",true).putBoolean("player_clock",true).putBoolean("player_thin_progress",true).putBoolean("background_playback",false).putFloat("volume",0f).commit()
            val site=Site("qa105","QA视频",server.base+"/vod",1)
            db.secrets.save("source_config",JSONObject().put("sites",JSONArray().put(site.json())).toString());val sites=Sites(app,db);db.prefs.edit().apply{sites.all().forEach{putBoolean("site_${it.key}",it.key==site.key)}}.commit();sites.close();db.close();NetworkPolicy.apply(app)
            try{
                i.runOnMainSync{root.stop();val fixture=PtvModel(app);model=fixture;holder.put("qa105",fixture);fixture.onForeground()}
                val m=model!!;runBlocking{m.users.ready.first{it}};i.runOnMainSync{a.setContent{CinemaTheme(false){TvApp(m){}}}}
                val poster="android.resource://${i.targetContext.packageName}/${R.drawable.brand}"
                val work=Work("105","续播演示105","tv","2026",poster=poster,provider="site_qa105",episodeCount=3)
                val series=SeriesMeta("105",work.title,"",listOf(SeasonMeta(1,"第1季","2026",3,poster,"")),(1..3).map{EpisodeMeta("e$it",1,it,"测试第${it}集","",poster,"-",0,"")})
                m.metadata.episodeCache055(work).writeText(EpisodeRail055.json(series).toString())
                m.db.prefs.edit().putString(m.metadata.ratingStorageKey(work,"douban"),"none").commit()
                i.runOnMainSync{m.details.load(work)};UiQa050.await{read(i){m.details.series.value?.episodes?.size==3}};i.runOnMainSync{m.details.cancelLoad()}
                val group=CatalogGroup("qa105|road",site,work.title,Road("测试线路",server.episodes))
                fun play(name:String){i.runOnMainSync{m.playFromCatalog(work,group,server.episodes.first{it.name==name})};UiQa050.await(15000){read(i){m.hasRenderedFrame()&&m.player.currentPosition>50}}}
                stage("menu telemetry");play("第01集")
                UiQa050.await{labels(i).any{it.startsWith("常驻时间 ")}}
                val times=linkedSetOf<String>();val rates=mutableListOf<String>()
                repeat(10){times+=labels(i).filter{it.startsWith("播放时间 ")};rates+=labels(i).filter{it.startsWith("媒体接收网速 ")};if(it==4)UiQa054.key(i,KeyEvent.KEYCODE_DPAD_UP);Thread.sleep(450)}
                check(times.size>=4){"Menu time did not tick each second: $times"}
                check(rates.any{!it.contains(" 0 B/s")}){"No measured transfer rate: $rates"}
                val buffered=read(i){m.player.bufferedPosition};val pos=read(i){m.player.currentPosition};val duration=read(i){m.player.duration}
                check(buffered>pos&&buffered<duration){"Need actual buffer segment: $pos/$buffered/$duration"}
                out.put("oneSecondMenuTimes",JSONArray(times.toList())).put("mediaRateSamples",JSONArray(rates.distinct())).put("positionMs",pos).put("bufferedMs",buffered).put("durationMs",duration).put("receivedMediaBytes",m.mediaTransfer105.received.get())
                UiQa050.shot(i,"qa105-player-buffer.png");InputQa.clickLabel(i,"隐藏控制",idle=false);UiQa050.await{labels(i).none{it.startsWith("常驻时间 ")}}
                check(InputQa.hasLabel(i,"常驻播放进度"));UiQa054.key(i,KeyEvent.KEYCODE_DPAD_UP);UiQa050.await{labels(i).any{it.startsWith("常驻时间 ")}};out.put("clockOnlyWithMenuAndThinBarPreserved",true)
                stage("last episode real card");server.throttle=false;play("第03集");UiQa050.await{read(i){m.details.series.value?.episodes?.size==3}};i.runOnMainSync{m.details.cancelLoad();m.player.seekTo(m.player.duration-1200)}
                UiQa050.await(6000){read(i){m.screen=="detail"&&m.current==null&&m.endedFocus105?.episode=="第03集"}}
                UiQa050.await{focused(i,"第3集 · 已选中，再次点击播放")};UiQa050.shot(i,"qa105-ended-card.png");out.put("lastEpisodeReturnsToDetailAndFocusesActualCard",true)
                stage("last episode no metadata");i.runOnMainSync{m.details.clearSeries()};play("第03集");i.runOnMainSync{m.details.cancelLoad();m.details.clearSeries();m.player.seekTo(m.player.duration-1000)}
                UiQa050.await(6000){read(i){m.screen=="detail"&&m.current==null}};UiQa050.await{focused(i,"最后播放 第03集")};out.put("lastEpisodeWithoutMetadataFocusesSourceCatalogue",true)
                stage("live pending detail");val liveSite=Site("qa105-live","QA比赛",server.base+"/live",1,group="直播与体育")
                val entry=LiveEntry050(liveSite,Vod("match105","测试比赛105","",poster,"比赛未开始",emptyList()))
                i.runOnMainSync{m.openLive050(entry)};UiQa050.await{focused(i,"▶ 播放直播")};UiQa050.await{server.details.get()>0};Thread.sleep(300)
                val before=server.details.get();server.ready=true;InputQa.clickLabel(i,"刷新本场直播",idle=false)
                UiQa050.await{read(i){m.liveEntry?.vod?.roads?.flatMap{it.episodes}?.size==2&&!LiveParser050.awaitingSignal(m.liveEntry!!.vod)}}
                UiQa050.await{focused(i,"▶ 播放直播")};check(server.details.get()>before);UiQa050.shot(i,"qa105-live-refreshed.png");out.put("livePlayAutofocusAndRefreshPendingMatch",true)
                stage("live 15 second fallback");val started=android.os.SystemClock.elapsedRealtime();InputQa.clickLabel(i,"▶ 播放直播",idle=false)
                UiQa050.await(5000){read(i){m.liveDeadline105>0&&server.stalled.get()>0}};UiQa050.await{labels(i).any{it.startsWith("直播连接倒计时 ")}}
                Thread.sleep(1200);UiQa050.shot(i,"qa105-live-countdown.png")
                UiQa050.await(22000){read(i){m.current?.provider=="live"&&m.currentCandidate?.episode?.url?.contains("live=1")==true&&m.hasRenderedFrame()}}
                val elapsed=android.os.SystemClock.elapsedRealtime()-started;check(elapsed in 14_500..20_500){"Wrong live timeout: $elapsed"};check(read(i){m.liveEntry?.vod?.id=="match105"&&m.liveDeadline105==0L})
                out.put("liveFallbackToSameMatchMs",elapsed).put("liveFallbackReachedRealFrame",true).put("failedRouteRecorded",read(i){m.liveRouteErrors054.values.any{it.contains("15秒")}})
                val previousTransfer=m.mediaTransfer105;val stalledBefore=server.stalled.get();i.runOnMainSync{m.select(m.currentCandidate!!)}
                UiQa050.await(6000){read(i){m.mediaTransfer105!==previousTransfer&&m.currentCandidate?.episode?.url?.contains("live=1")==true&&m.hasRenderedFrame()&&m.liveDeadline105==0L}};check(stalledBefore==server.stalled.get());out.put("manualLiveCandidateUsesGuardAndPreferredRoute",true)
                stage("global noise");val text="所有资源节目均免费，严禁贩卖，谨防上当受骗";i.runOnMainSync{m.message(text)};check(!labels(i).any{it.contains("严禁贩卖")});out.put("liveDisclaimerHiddenWithCandidate",true)
                val toastBefore=PluginUi054.suppressed.get();i.runOnMainSync{android.widget.Toast::class.java.getDeclaredField("sService").apply{isAccessible=true}.set(null,null);PluginUi054.install();android.widget.Toast.makeText(i.targetContext,text,android.widget.Toast.LENGTH_SHORT).show()};Thread.sleep(400)
                check(PluginUi054.noticeHook&&PluginUi054.suppressed.get()>toastBefore);out.put("mainToastHookRepairedAndBlocked",true)
                val client=SpiderClient(i.targetContext);try{val status=runBlocking{client.noticeStatus(liveSite,text)};check(status.optBoolean("noticeHook")&&status.optInt("suppressed")>0);out.put("pluginProcessDisclaimerToastBlocked",true)}finally{client.close()}
                stage("late probe ignored");server.probeStall=true;val slowStart=android.os.SystemClock.elapsedRealtime();i.runOnMainSync{m.playLive050(entry)}
                UiQa050.await(21500){read(i){m.currentCandidate?.episode?.url?.contains("live=1")==true&&m.hasRenderedFrame()}};val slowElapsed=android.os.SystemClock.elapsedRealtime()-slowStart;check(slowElapsed in 14_500..20_500)
                Thread.sleep(10000);check(read(i){m.currentCandidate?.episode?.url?.contains("live=1")==true&&m.hasRenderedFrame()});out.put("blockingParserDeadlineMs",slowElapsed).put("lateProbeCannotReplaceWorkingRoute",true)
                stage("all live routes fail");i.runOnMainSync{m.stop()};server.probeStall=false;server.allFail=true;i.runOnMainSync{m.playLive050(entry.copy(vod=entry.vod.copy(overview="",roads=emptyList())))}
                UiQa050.await(24000){read(i){!m.searching&&!m.streamLoading&&m.currentCandidate==null&&m.liveRouteErrors054.size==2}}
                val goodCount=server.good.get();Thread.sleep(1800);check(goodCount==server.good.get()&&read(i){!m.searching&&!m.player.playWhenReady});out.put("allLiveRoutesFailWithoutLoop",true)
                i.runOnMainSync{m.stop()};stage("complete");File(external,"qa105-result.json").writeText(out.toString(2));return out
            }catch(e:Exception){File(external,"qa105-partial.json").writeText(out.toString(2));UiQa050.shot(i,"qa105-failure.png");throw e}
            finally{i.runOnMainSync{model?.stop();a.setContent{};holder.clear()};NetworkPolicy.apply(i.targetContext)}
        }
    }
}
