package com.cbdog.ptvbox

internal object NoticePolicy057 {
 private val pluginNoise=Regex("过滤广告|广告视频|扫码观看|请扫码|需要扫码授权|免费资源|请勿上当|跳过.{0,12}广告|扫描.{0,8}网盘|网盘.{0,8}二维码",RegexOption.IGNORE_CASE)
 private val privateSourceNoise=Regex("已过滤视频中广告|网盘源需使用.{0,20}扫码|百度网盘APP扫码|此?资源失效|饭\\s*[：:]",RegexOption.IGNORE_CASE)
 private val subscriptionDisclaimer=Regex("(?:资源|节目|影视|视频).{0,16}(?:全部|完全|均|都|一律|仅供|仅)?免费|免费.{0,16}(?:提供|资源|节目)|严禁(?:贩卖|售卖)|谨防(?:上当|受骗)",RegexOption.IGNORE_CASE)
 fun suppressPluginNoise(value:String,searching:Boolean,loading:Boolean,hasCandidate:Boolean)=privateSourceNoise.containsMatchIn(value)||(subscriptionDisclaimer.containsMatchIn(value)&&!Regex("失败|错误|不可用|无法|超时|异常").containsMatchIn(value))||pluginNoise.containsMatchIn(value)&&(searching||loading||!hasCandidate)
}
