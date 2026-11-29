package com.cbdog.ptvbox

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class PublicSubscription105Test {
    @Test fun publicSingleRepositoryUsesTheExistingImportSchema(){
        val raw="""{"spider":"https://example.invalid/spider.jar","sites":[
          {"key":"xml","name":"XML采集","type":0,"api":"https://example.invalid/xml"},
          {"key":"json","name":"JSON采集","type":1,"api":"https://example.invalid/json","header":{"Referer":"https://example.invalid/"}},
          {"key":"jar","name":"Java插件","type":3,"api":"csp_Demo","ext":{"region":"cn"}}
        ],"lives":[{"name":"公开直播","url":"https://example.invalid/live.m3u"}]}"""
        assertEquals(3,SubscriptionConfig.validate(raw))
        val rows=JSONObject(raw).getJSONArray("sites")
        assertEquals("https://example.invalid/",Site.from(rows.getJSONObject(1)).headers["Referer"])
        assertEquals("cn",JSONObject(Site.from(rows.getJSONObject(2)).ext).getString("region"))
    }
    @Test fun multiRepositoryIndexIsNotMisreportedAsAPlayableSiteList(){
        val result=runCatching{SubscriptionConfig.validate("""{"urls":[{"name":"公开线路","url":"https://example.invalid/config.json"}]}""")}
        assertTrue(result.isFailure)
    }
}
