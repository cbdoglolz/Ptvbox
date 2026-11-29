package com.cbdog.ptvbox

import android.app.Application
import android.app.Instrumentation
import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket

/** All mutable preferences, credentials, databases and caches below are isolated from owner data. */
internal object ExperienceQa104 {
    internal fun app(i:Instrumentation,namespace:String="qa104"):Application {
        val base=i.targetContext.applicationContext
        val context=object:ContextWrapper(base){
            override fun getSharedPreferences(n:String,m:Int)=super.getSharedPreferences(namespace+"-"+n,m)
            override fun getDatabasePath(n:String)=super.getDatabasePath(namespace+"-"+n)
            override fun openOrCreateDatabase(n:String,m:Int,f:SQLiteDatabase.CursorFactory?)=super.openOrCreateDatabase(namespace+"-"+n,m,f)
            override fun openOrCreateDatabase(n:String,m:Int,f:SQLiteDatabase.CursorFactory?,e:DatabaseErrorHandler?)=super.openOrCreateDatabase(namespace+"-"+n,m,f,e)
            override fun getFilesDir()=File(base.filesDir,namespace).apply{mkdirs()}
            override fun getCacheDir()=File(base.cacheDir,namespace).apply{mkdirs()}
        }
        return object:Application(){init{attachBaseContext(context)}}
    }
    private class Server(val video:ByteArray):AutoCloseable {
        val socket=ServerSocket(0,12,InetAddress.getByName("127.0.0.1"))
        val base="http://127.0.0.1:${socket.localPort}"
        val apis=java.util.Collections.synchronizedList(mutableListOf<String>())
        val episodes=(1..3).map{Episode("第%02d集".format(it),"$base/e$it.mp4")}
        init{Thread{while(!socket.isClosed)try{val peer=socket.accept();Thread{peer.use{
            try{it.soTimeout=4000;val reader=it.getInputStream().bufferedReader();val first=reader.readLine().orEmpty();val headers=mutableMapOf<String,String>();while(true){val line=reader.readLine();if(line.isNullOrBlank())break;if(':' in line)headers[line.substringBefore(':').lowercase()]=line.substringAfter(':').trim()}
                val path=first.split(' ').getOrNull(1).orEmpty()
                val api=path.startsWith("/A")||path.startsWith("/B")
                val body=if(api){apis+=path.substring(1,2);JSONObject().put("list",JSONArray().put(JSONObject().put("vod_id","104").put("vod_name","续播演示104").put("vod_year","2026").put("vod_play_from","测试线路").put("vod_play_url",episodes.joinToString("#"){ep->ep.name+"$"+ep.url}))).toString().toByteArray()}else video
                val start=if(api)0 else Regex("bytes=(\\d+)-").find(headers["range"].orEmpty())?.groupValues?.get(1)?.toInt()?.coerceIn(0,body.lastIndex)?:0
                val ranged=!api&&headers.containsKey("range");val count=body.size-start
                val header="HTTP/1.1 ${if(ranged)"206 Partial Content"else"200 OK"}\r\nContent-Type: ${if(api)"application/json; charset=utf-8"else"video/mp4"}\r\nContent-Length: $count\r\nAccept-Ranges: bytes\r\n"+(if(ranged)"Content-Range: bytes $start-${body.lastIndex}/${body.size}\r\n"else"")+"Connection: close\r\n\r\n"
                it.getOutputStream().write(header.toByteArray());if(!first.startsWith("HEAD"))it.getOutputStream().write(body,start,count)
            }catch(_:Exception){}
        }}.apply{isDaemon=true;start()}}catch(_:Exception){}}.apply{isDaemon=true;start()}}
        override fun close(){socket.close()}
    }
    internal fun focused(i:Instrumentation,label:String):Boolean {
        fun contains(n:AccessibilityNodeInfo?):Boolean{if(n==null)return false;if(n.text?.toString()==label||n.contentDescription?.toString()==label)return true;for(k in 0 until n.childCount)if(contains(n.getChild(k)))return true;return false}
        fun walk(n:AccessibilityNodeInfo?):Boolean{if(n==null)return false;if(n.isFocused&&contains(n))return true;for(k in 0 until n.childCount)if(walk(n.getChild(k)))return true;return false}
        return walk(i.uiAutomation.rootInActiveWindow)
    }
    private fun focus(i:Instrumentation,label:String){
        fun walk(n:AccessibilityNodeInfo?):Boolean{if(n==null)return false;if(n.text?.toString()==label||n.contentDescription?.toString()==label){var t:AccessibilityNodeInfo?=n;while(t!=null&&!t.isFocusable)t=t.parent;return t?.performAction(AccessibilityNodeInfo.ACTION_FOCUS)==true};for(k in 0 until n.childCount)if(walk(n.getChild(k)))return true;return false}
        check(walk(i.uiAutomation.rootInActiveWindow)){"Missing focus target $label"};Thread.sleep(200)
    }
    private fun read(i:Instrumentation,test:()->Boolean):Boolean{var result=false;i.runOnMainSync{result=test()};return result}
    internal fun labels(i:Instrumentation):List<String>{val out=mutableListOf<String>();fun walk(n:AccessibilityNodeInfo?){if(n==null)return;n.text?.toString()?.let{out+=it};n.contentDescription?.toString()?.let{out+=it};for(k in 0 until n.childCount)walk(n.getChild(k))};walk(i.uiAutomation.rootInActiveWindow);return out}
    private fun tapSwitch(i:Instrumentation,label:String){
        fun find(n:AccessibilityNodeInfo?):android.graphics.Rect?{if(n==null)return null;if(n.contentDescription?.toString()==label)return android.graphics.Rect().also{n.getBoundsInScreen(it)};for(k in 0 until n.childCount)find(n.getChild(k))?.let{return it};return null}
        repeat(2){scroll(i,false)}
        var bounds:android.graphics.Rect?=null
        repeat(5){if(bounds==null){val root=i.uiAutomation.rootInActiveWindow;val window=android.graphics.Rect();root.getBoundsInScreen(window);val candidate=find(root);val density=i.targetContext.resources.displayMetrics.density;if(candidate!=null&&candidate.height()>=density*24&&candidate.top>=window.top+density*85&&candidate.bottom<=window.bottom-density*20)bounds=candidate else scroll(i)}}
        check(bounds!=null){"Missing switch $label"};Thread.sleep(500)
        val r=find(i.uiAutomation.rootInActiveWindow)?:error("Missing settled switch $label");File(i.targetContext.getExternalFilesDir(null),"qa104-taps.txt").appendText("$label $r\n");val down=android.os.SystemClock.uptimeMillis()
        for(action in listOf(android.view.MotionEvent.ACTION_DOWN,android.view.MotionEvent.ACTION_UP)){val e=android.view.MotionEvent.obtain(down,android.os.SystemClock.uptimeMillis(),action,r.exactCenterX(),r.exactCenterY(),0);e.source=android.view.InputDevice.SOURCE_TOUCHSCREEN;check(i.uiAutomation.injectInputEvent(e,true));e.recycle();Thread.sleep(80)};Thread.sleep(200)
    }
    private fun scroll(i:Instrumentation,forward:Boolean=true){val targets=mutableListOf<Pair<Int,AccessibilityNodeInfo>>();fun visit(n:AccessibilityNodeInfo?){if(n==null)return;val bounds=android.graphics.Rect();n.getBoundsInScreen(bounds);if(n.isScrollable)targets+=bounds.left to n;for(k in 0 until n.childCount)visit(n.getChild(k))};visit(i.uiAutomation.rootInActiveWindow);targets.maxByOrNull{it.first}?.second?.performAction(if(forward)AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);Thread.sleep(650)}
    fun run(i:Instrumentation,root:PtvModel,a:MainActivity,full:Boolean=true):JSONObject {
        val out=JSONObject();val app=app(i);val holder=ViewModelStore();var model:PtvModel?=null
        val bytes=File(i.targetContext.getExternalFilesDir(null),"qa104-episode.mp4").readBytes()
        Server(bytes).use{server->
            val db=Library(app)
            db.prefs.edit().putBoolean("incognito",true).putBoolean("qa_home_disabled",true).putBoolean("danmaku_enabled",false).putBoolean("auto_skip",false).putBoolean("auto_next_episode",true).putBoolean("player_clock",true).putBoolean("player_thin_progress",true).putBoolean("background_playback",false).putBoolean("drawer_pinned",false).putFloat("volume",0f).commit()
            val source=JSONObject().put("sites",JSONArray().put(Site("qa104A","AAA后备",server.base+"/A",1).json()).put(Site("qa104B","ZZZ当前",server.base+"/B",1).json()))
            db.secrets.save("source_config",source.toString())
            val sites=Sites(app,db);val all=sites.all();db.prefs.edit().apply{all.forEach{putBoolean("site_${it.key}",it.key.startsWith("qa104"))}}.commit();sites.close();db.close()
            NetworkPolicy.apply(app)
            try{
                i.runOnMainSync{root.stop();model=PtvModel(app);holder.put("qa104",model!!);model!!.onForeground()}
                val m=model!!;runBlocking{m.users.ready.first{it}}
                val poster="android.resource://${i.targetContext.packageName}/${R.drawable.brand}"
                val work=Work("104","续播演示104","tv","2026",poster=poster,backdrop=poster,provider="site_qa104B",episodeCount=3)
                m.db.prefs.edit().putString(m.metadata.ratingStorageKey(work,"douban"),"none").commit()
                val site=m.sites.all().first{it.key=="qa104B"};val road=Road("测试线路",server.episodes);val group=CatalogGroup("qa104B|测试线路",site,work.title,road)
                fun stage(s:String){File(i.targetContext.getExternalFilesDir(null),"qa104-stage.txt").writeText(s)}
                fun play(name:String){i.runOnMainSync{m.playFromCatalog(work,group,server.episodes.first{it.name==name})};UiQa050.await(15000){read(i){m.hasRenderedFrame()&&m.player.currentPosition>100}}}
                i.runOnMainSync{a.setContent{CinemaTheme(false){TvApp(m){}}}}
                if(full){stage("playback");play("第01集")
                i.runOnMainSync{m.player.seekTo(m.player.duration-17_000)}
                UiQa050.await(5000){read(i){m.upNext104!=null}}
                val remaining=run {var result=0L;i.runOnMainSync{result=m.player.duration-m.player.currentPosition};result}
                check(remaining in 14_200..15_050){"Preview boundary $remaining"}
                UiQa050.await{focused(i,"下一集预告 第02集")}
                check(InputQa.hasLabel(i,"常驻播放进度"));out.put("previewRemainingMs",remaining).put("nextCoverAutoFocus",true)
                UiQa050.shot(i,"qa104-player-preview.png")
                i.runOnMainSync{m.player.pause()};Thread.sleep(200)
                var before=0L;i.runOnMainSync{before=m.player.currentPosition};Thread.sleep(1200)
                check(read(i){kotlin.math.abs(m.player.currentPosition-before)<50});out.put("pausedCountdownFreezes",true)
                stage("manual next");UiQa054.key(i,KeyEvent.KEYCODE_DPAD_CENTER)
                UiQa050.await(15000){read(i){m.currentEpisode=="第02集"&&m.currentCandidate?.site?.key=="qa104B"&&m.hasRenderedFrame()}}
                check(server.apis.isNotEmpty()&&server.apis.first()=="B"&&server.apis.none{it=="A"});out.put("dpadImmediateNext",true).put("previousSiteSearchedFirst",true)
                i.runOnMainSync{m.details.cancelLoad();m.player.seekTo(m.player.duration-15_300);m.player.play()}
                UiQa050.await(5000){read(i){m.upNext104!=null}}
                val start=android.os.SystemClock.elapsedRealtime()
                Thread.sleep(7200);UiQa050.shot(i,"qa104-player-half-ring.png")
                UiQa050.await(18000){read(i){m.currentEpisode=="第03集"&&m.hasRenderedFrame()}}
                val elapsed=android.os.SystemClock.elapsedRealtime()-start;check(elapsed in 14_000..18_500){"Automatic transition $elapsed"};out.put("automaticNextElapsedMs",elapsed)
                i.runOnMainSync{m.details.cancelLoad();m.player.seekTo(m.player.duration-1800)}
                UiQa050.await(5000){read(i){m.player.playbackState==androidx.media3.common.Player.STATE_ENDED}}
                check(read(i){m.upNext104==null&&m.currentEpisode=="第03集"});out.put("lastEpisodeDoesNotAdvance",true)
                stage("outro skip");i.runOnMainSync{m.settingChanged("auto_skip",true);m.settingChanged("skip_outro",5)};play("第01集")
                i.runOnMainSync{m.player.seekTo(m.player.duration-6500)};UiQa050.await{read(i){m.upNext104!=null&&m.nextEnd104()==m.player.duration-5000}}
                UiQa050.await(7000){read(i){m.currentEpisode=="第02集"&&m.hasRenderedFrame()}};i.runOnMainSync{m.settingChanged("auto_skip",false)};out.put("outroSkipUsesEffectiveEnd",true)
                stage("seek cancellation");play("第01集");i.runOnMainSync{m.player.seekTo(m.player.duration-12_000)}
                UiQa050.await{read(i){m.upNext104!=null}};i.runOnMainSync{m.player.seekTo(0)};UiQa050.await{read(i){m.upNext104==null}};out.put("seekingAwayCancelsPreview",true)
                i.runOnMainSync{m.settingChanged("auto_next_episode",false);m.player.seekTo(m.player.duration-1000)}
                UiQa050.await(5000){read(i){m.player.playbackState==androidx.media3.common.Player.STATE_ENDED}};check(read(i){m.currentEpisode=="第01集"&&m.upNext104==null});out.put("autoNextOffHonored",true)
                i.runOnMainSync{m.settingChanged("auto_next_episode",true)};play("第01集");i.runOnMainSync{m.player.seekTo(m.player.duration-12_000)}
                UiQa050.await{read(i){m.upNext104!=null}};InputQa.clickLabel(i,"下一集预告 第02集",idle=false)
                UiQa050.await(15000){read(i){m.currentEpisode=="第02集"&&m.hasRenderedFrame()}};out.put("touchImmediateNext",true)
                stage("global danmaku");i.runOnMainSync{m.settingChanged("danmaku_enabled",false)};play("第02集")
                check(!TvPreferences(app).flag("danmaku_enabled",true));i.runOnMainSync{m.settingChanged("danmaku_enabled",true)}
                check(TvPreferences(app).flag("danmaku_enabled",false));i.runOnMainSync{m.settingChanged("danmaku_enabled",false)};out.put("globalDanmakuSurvivesEpisodeChange",true)
                if(!InputQa.hasLabel(i,"弹幕"))UiQa054.key(i,KeyEvent.KEYCODE_DPAD_UP)
                InputQa.clickLabel(i,"弹幕",idle=false);UiQa050.await{InputQa.hasLabel(i,"○ 弹幕已关闭")}
                InputQa.clickLabel(i,"○ 弹幕已关闭",idle=false);check(TvPreferences(app).flag("danmaku_enabled",false))
                InputQa.clickLabel(i,"● 弹幕已启用",idle=false);check(!TvPreferences(app).flag("danmaku_enabled",true));UiQa054.key(i,KeyEvent.KEYCODE_BACK)
                val other=work.copy(id="104-other")
                i.runOnMainSync{m.playFromCatalog(other,group,server.episodes[1])};UiQa050.await(15000){read(i){m.current?.key==other.key&&m.hasRenderedFrame()}}
                check(!TvPreferences(app).flag("danmaku_enabled",true));out.put("danmakuUiToggleAndDifferentWork",true)
                i.runOnMainSync{m.stop();m.details.cancelLoad()}}
                stage("navigation")
                UiQa050.await(30000){read(i){!m.busy}}
                val rows=(1..40).map{Work("nav$it","导航作品$it",poster=poster,year="2026",provider="site_qa104")}
                i.runOnMainSync{m.feed=rows;m.feedHasMore=false;m.busy=false;m.screen="home"}
                UiQa050.await{InputQa.hasLabel(i,"豆瓣")}
                repeat(5){scroll(i)}
                val deep=labels(i).lastOrNull{it.startsWith("导航作品")}?:error("No deep poster");focus(i,deep);check(focused(i,deep));out.put("deepPosterBeforeBack",deep)
                UiQa054.key(i,KeyEvent.KEYCODE_BACK);UiQa050.await{focused(i,"首页")};out.put("deepHomeBackFocusesHomeRail",true)
                InputQa.clickLabel(i,"站点",idle=false);UiQa054.key(i,KeyEvent.KEYCODE_BACK);UiQa050.await{focused(i,"首页")};out.put("siteBackFocusesHomeRail",true)
                InputQa.clickLabel(i,"首页",idle=false);UiQa050.await{focused(i,"豆瓣")};UiQa050.shot(i,"qa104-home-clock.png");out.put("homeClickScrollsTopAndFocusesDouban",true)
                stage("settings entry");InputQa.clickLabel(i,"设置",idle=false);UiQa050.await{focused(i,"点击扫码")};out.put("settingsRailFocusesRightQrAction",true)
                stage("settings back");UiQa054.key(i,KeyEvent.KEYCODE_BACK);UiQa050.await{focused(i,"首页")};out.put("settingsBackAfterHomeClickFocusesRail",true)
                stage("settings toggles");InputQa.clickLabel(i,"设置",idle=false);UiQa050.await{focused(i,"点击扫码")}
                InputQa.clickLabel(i,"播放与自动选源",idle=false);UiQa050.await{InputQa.hasLabel(i,"底部常驻细进度条")}
                for(key in listOf("底部常驻细进度条" to "player_thin_progress","播放菜单右上角时间" to "player_clock","自动播放下一集" to "auto_next_episode")){
                    tapSwitch(i,key.first);check(!TvPreferences(app).flag(key.second,true)){"Toggle off ${key.second}"}
                }
                UiQa050.shot(i,"qa104-playback-settings.png");play("第01集")
                UiQa050.await{!InputQa.hasLabel(i,"常驻播放进度")};check(!labels(i).any{it.startsWith("常驻时间 ")});out.put("playbackSettingTouchTogglesOff",true)
                i.runOnMainSync{m.stop();m.details.cancelLoad()};InputQa.clickLabel(i,"设置",idle=false);UiQa050.await{focused(i,"点击扫码")};InputQa.clickLabel(i,"播放与自动选源",idle=false)
                for(key in listOf("底部常驻细进度条" to "player_thin_progress","播放菜单右上角时间" to "player_clock","自动播放下一集" to "auto_next_episode")){tapSwitch(i,key.first);check(TvPreferences(app).flag(key.second,false))}
                out.put("playbackSettingTouchTogglesOn",true);UiQa054.key(i,KeyEvent.KEYCODE_BACK);check(read(i){m.screen=="detail"});out.put("settingsReturnsOneLayerToDetail",true);UiQa054.key(i,KeyEvent.KEYCODE_BACK);UiQa050.await{focused(i,"首页")}
                stage("idle performance")
                InputQa.clickLabel(i,"首页",idle=false);UiQa050.await{focused(i,"豆瓣")}
                i.runOnMainSync{m.feed=rows.take(1);m.notice=""};Thread.sleep(1500)
                val frames=java.util.concurrent.atomic.AtomicInteger()
                val thread=android.os.HandlerThread("qa104-frame-metrics").apply{start()}
                val listener=android.view.Window.OnFrameMetricsAvailableListener{_,_,_->frames.incrementAndGet()}
                try{
                    i.runOnMainSync{a.window.addOnFrameMetricsAvailableListener(listener,android.os.Handler(thread.looper));m.notice="采样准备"}
                    Thread.sleep(250);i.runOnMainSync{m.notice=""};Thread.sleep(500)
                    val supported=frames.get()>0;frames.set(0)
                    var mainBefore=0L;i.runOnMainSync{mainBefore=android.os.Debug.threadCpuTimeNanos()}
                    val cpu=android.os.Process.getElapsedCpuTime();val wall=android.os.SystemClock.elapsedRealtime()
                    Thread.sleep(10000)
                    var mainAfter=0L;i.runOnMainSync{mainAfter=android.os.Debug.threadCpuTimeNanos()}
                    val elapsed=android.os.SystemClock.elapsedRealtime()-wall
                    val processCpu=android.os.Process.getElapsedCpuTime()-cpu;val mainCpu=(mainAfter-mainBefore)/1_000_000
                    out.put("homeIdleSampleMs",elapsed).put("homeIdleMainCpuMs",mainCpu).put("homeIdleProcessCpuMs",processCpu).put("frameMetricsSupported",supported).put("homeIdleUiFrames",frames.get())
                    if(supported)check(frames.get()<=5){"Home continuously draws ${frames.get()} frames"}
                    check(mainCpu<500){"Home main thread CPU $mainCpu ms"}
                }finally{i.runOnMainSync{a.window.removeOnFrameMetricsAvailableListener(listener)};thread.quitSafely()}
                stage("complete");return out
            }catch(e:Exception){File(i.targetContext.getExternalFilesDir(null),"qa104-partial.json").writeText(out.toString(2));UiQa050.shot(i,"qa104-failure.png");throw e}
            finally{i.runOnMainSync{model?.stop();a.setContent{};holder.clear()};NetworkPolicy.apply(i.targetContext)}
        }
    }
}
