package com.cbdog.ptvbox

import org.junit.Assert.*
import org.junit.Test

class PlayerTelemetry105Test {
    @Test fun refreshedLiveDetailKeepsIdentityWithoutKeepingStalePendingStatus(){
        val site=Site("live-source","直播","csp_Live",3)
        val old=LiveEntry050(site,Vod("huya\$105","比赛 未开始","","poster","尚未开播",emptyList()))
        val fresh=Vod("huya_105","比赛正在直播","","","直播中",listOf(Road("主线",listOf(Episode("线路1","https://example.invalid/live.m3u8")))))
        val result=mergeLiveDetail105(old,site.copy(api="csp_Alllive"),fresh)
        assertEquals(old.vod.id,result.vod.id);assertEquals(old.work.key,result.work.key)
        assertFalse(LiveParser050.awaitingSignal(result.vod));assertEquals("poster",result.vod.poster)
        assertEquals(1,result.vod.roads.size)
    }
    @Test fun bufferDoesNotTrailPlaybackOrExceedKnownDuration(){
        assertEquals(.6f,PlayerTelemetry105.buffered(20_000,60_000,100_000),.0001f)
        assertEquals(.8f,PlayerTelemetry105.buffered(80_000,10_000,100_000),.0001f)
        assertEquals(1f,PlayerTelemetry105.buffered(80_000,200_000,100_000),.0001f)
        assertEquals(0f,PlayerTelemetry105.buffered(0,1000,-1),.0001f)
    }
    @Test fun receivedBytesAreMeasuredOverActualIntervalAndIdleIsZero(){
        assertEquals(2048L,PlayerTelemetry105.rate(4096,2000))
        assertEquals(0L,PlayerTelemetry105.rate(0,1000))
        assertEquals(0L,PlayerTelemetry105.rate(-1000,1000))
        assertEquals(0L,PlayerTelemetry105.rate(1024,0))
        assertEquals("2.0 MB/s",PlayerTelemetry105.speed(2*1024*1024L))
        assertEquals("64 KB/s",PlayerTelemetry105.speed(65536))
    }
    @Test fun disclaimerWordOrdersStayHiddenWithAnExistingLiveCandidate(){
        for(text in listOf("所有资源节目均免费，请勿上当受骗","资源全部免费，严禁贩卖","节目免费提供，仅供学习","本站免费资源，谨防受骗")){
            assertTrue(text,NoticePolicy057.suppressPluginNoise(text,false,false,true))
        }
        assertFalse(NoticePolicy057.suppressPluginNoise("免费资源访问失败，请刷新重试",false,false,true))
        assertFalse(NoticePolicy057.suppressPluginNoise("直播线路 HTTP 403，请刷新本场直播",false,false,true))
    }
}
