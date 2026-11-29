package com.cbdog.ptvbox

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class Playback104Test {
    private val tv=Work("104","Series","tv",poster="poster",backdrop="backdrop",season=2)
    private val names=listOf("第01集","第02集","第03集")
    @Test fun onlyCurrentOrderedTvCatalogueCanProduceNextEpisode(){
        assertEquals("第02集",PlaybackPolicy104.next(tv,"第01集",names)?.name)
        assertNull(PlaybackPolicy104.next(tv,"第03集",names))
        assertNull(PlaybackPolicy104.next(tv,"第09集",names))
        assertNull(PlaybackPolicy104.next(tv.copy(kind="movie"),"第01集",names))
        assertNull(PlaybackPolicy104.next(tv.copy(provider="live"),"第01集",names))
    }
    @Test fun nextThumbnailUsesCorrectSeasonAndFallsBackWithoutInventingAStill(){
        val wrong=EpisodeMeta("1",1,2,"wrong","","wrong.jpg","-",0,"")
        val right=wrong.copy(id="2",season=2,title="第二集",still="right.jpg")
        val s=SeriesMeta("104","Series","",emptyList(),listOf(wrong,right))
        val next=PlaybackPolicy104.next(tv,"第01集",names,s)!!
        assertEquals("right.jpg",next.image);assertEquals("第二集",next.title)
        assertEquals("backdrop",PlaybackPolicy104.next(tv,"第01集",names)?.image)
        assertNull(PlaybackPolicy104.next(tv,"第01集",names,s.copy(episodes=listOf(right.copy(pending=true)))))
    }
    @Test fun fifteenSecondRingTracksMediaTimeAndSeekOutsideCancelsWindow(){
        assertFalse(PlaybackPolicy104.inWindow(84_999,100_000))
        assertTrue(PlaybackPolicy104.inWindow(85_000,100_000))
        assertEquals(15,PlaybackPolicy104.seconds(85_000,100_000))
        assertEquals(0f,PlaybackPolicy104.completed(85_000,100_000),.0001f)
        assertEquals(.5f,PlaybackPolicy104.completed(92_500,100_000),.0001f)
        assertEquals(1f,PlaybackPolicy104.completed(100_000,100_000),.0001f)
        assertFalse(PlaybackPolicy104.inWindow(0,-1))
        assertFalse(PlaybackPolicy104.inWindow(0,0))
    }
    @Test fun boundarySchedulingAndOutroSkipKeepExistingUserSettings(){
        assertEquals(500,PlaybackPolicy104.pollDelay(84_500,100_000,1f).toInt())
        assertEquals(250,PlaybackPolicy104.pollDelay(84_500,100_000,2f).toInt())
        assertEquals(80_000L,PlaybackPolicy104.end(100_000,true,0,20))
        assertEquals(100_000L,PlaybackPolicy104.end(100_000,false,0,20))
        assertEquals(100_000L,PlaybackPolicy104.end(100_000,true,90,20))
    }
    @Test fun clockIsTwentyFourHoursAndDateRollsOver(){
        val t=LocalDateTime.of(2026,11,28,0,5)
        assertEquals("00:05",ClockText104.time(t));assertEquals("23:05",ClockText104.time(t.withHour(23)))
        assertEquals("2026.11.29",ClockText104.date(t.plusDays(1)))
    }
}
