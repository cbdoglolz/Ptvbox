package com.cbdog.ptvbox

import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.*
import androidx.tv.material3.Text

/** One listener per selected media source: excludes posters, catalogue scans and other apps. */
internal class MediaTransfer105:TransferListener {
    val received=AtomicLong()
    override fun onTransferInitializing(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
    override fun onTransferStart(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
    override fun onBytesTransferred(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean,bytesTransferred:Int){if(isNetwork&&bytesTransferred>0)received.addAndGet(bytesTransferred.toLong())}
    override fun onTransferEnd(source:DataSource,dataSpec:DataSpec,isNetwork:Boolean){}
}
internal object PlayerTelemetry105 {
    fun fraction(position:Long,duration:Long)=if(duration>0)(position.toDouble()/duration).toFloat().coerceIn(0f,1f)else 0f
    fun buffered(position:Long,buffered:Long,duration:Long)=fraction(maxOf(position,buffered),duration)
    fun rate(bytes:Long,elapsedMs:Long)=if(bytes>0&&elapsedMs>0)bytes*1000L/elapsedMs else 0L
    fun speed(bytesPerSecond:Long):String=when{
        bytesPerSecond>=1024*1024->String.format(Locale.ROOT,"%.1f MB/s",bytesPerSecond/1048576.0)
        bytesPerSecond>=1024->String.format(Locale.ROOT,"%.0f KB/s",bytesPerSecond/1024.0)
        else->"${bytesPerSecond.coerceAtLeast(0)} B/s"
    }
}
internal data class EndFocus105(val workKey:String,val season:Int,val episode:String,val names:List<String>,val serial:Int)
internal data class MediaSample105(val position:Long=0,val duration:Long=0,val buffered:Long=0,val speed:Long=0)
@Composable internal fun LiveCountdown105(deadline:Long,modifier:Modifier=Modifier){
    val seconds by produceState(15,deadline){while(isActive){value=((deadline-android.os.SystemClock.elapsedRealtime()+999)/1000).toInt().coerceIn(0,15);if(value==0)break;delay(200)}}
    Text("连接直播 · ${seconds}秒\n未出画面将自动尝试下一线路",color=Color.White,fontSize=15.sp,modifier=modifier.background(Color(0xdd151521),RoundedCornerShape(10.dp)).padding(16.dp).semantics{contentDescription="直播连接倒计时 $seconds 秒"})
}
@Composable internal fun playerSample105(m:PtvModel):MediaSample105 {
    val active=activeHud104();val player=m.player;val transfer=m.mediaTransfer105
    val sample by produceState(MediaSample105(player.currentPosition.coerceAtLeast(0),player.duration.coerceAtLeast(0),player.bufferedPosition.coerceAtLeast(0)),player,transfer,active){
        var bytes=transfer.received.get();var time=android.os.SystemClock.elapsedRealtime()
        while(isActive&&active){
            val now=android.os.SystemClock.elapsedRealtime();val total=transfer.received.get();val pos=player.currentPosition.coerceAtLeast(0)
            value=MediaSample105(pos,player.duration.coerceAtLeast(0),player.bufferedPosition.coerceAtLeast(0),PlayerTelemetry105.rate(total-bytes,now-time));bytes=total;time=now
            delay(if(player.isPlaying)((1000-pos%1000)/player.playbackParameters.speed.coerceAtLeast(.1f)).toLong().coerceIn(50,1000)else 1000)
        }
    }
    return sample
}
