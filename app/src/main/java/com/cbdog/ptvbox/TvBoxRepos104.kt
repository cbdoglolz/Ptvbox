package com.cbdog.ptvbox

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class TvBoxRepo104(
    val id: String,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val siteCount: Int = 0,
    val updatedAt: Long = 0L,
    val lastError: String = ""
) {
    fun json(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("url", url)
        .put("enabled", enabled)
        .put("siteCount", siteCount)
        .put("updatedAt", updatedAt)
        .put("lastError", lastError)

    companion object {
        fun from(j: JSONObject): TvBoxRepo104 = TvBoxRepo104(
            id = j.optString("id"),
            name = j.optString("name"),
            url = j.optString("url"),
            enabled = j.optBoolean("enabled", true),
            siteCount = j.optInt("siteCount", 0),
            updatedAt = j.optLong("updatedAt", 0L),
            lastError = j.optString("lastError")
        )
    }
}

data class TvBoxMultiEntry104(val name: String, val url: String)

internal sealed class TvBoxImportResult104 {
    data class Imported(val repo: TvBoxRepo104) : TvBoxImportResult104()
    data class MultiStore(val baseUrl: String, val entries: List<TvBoxMultiEntry104>) : TvBoxImportResult104()
}

internal object TvBoxRepoStore104 {
    private const val PREF_KEY = "tvbox_repos_104"

    private fun dir(context: Context): File = File(context.filesDir, "tvbox_repos").apply { mkdirs() }
    private fun snapshotFile(context: Context, id: String): File = File(dir(context), "$id.json")

    fun resolveRelativeUrl(baseUrl: String, target: String): String {
        val raw = target.trim()
        if (raw.isBlank()) return ""
        val hashPart = raw.substringAfter(";", "")
        val urlPart = raw.substringBefore(";")
        if (urlPart.startsWith("http://", true) || urlPart.startsWith("https://", true) || urlPart.startsWith("assets://", true)) {
            return raw
        }
        val base = baseUrl.trim().toHttpUrlOrNull() ?: return raw
        val resolved = base.resolve(urlPart)?.toString() ?: return raw
        return if (hashPart.isNotBlank()) "$resolved;$hashPart" else resolved
    }

    fun parseMultiRepoUrls(body: String, baseUrl: String): List<TvBoxMultiEntry104> {
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("urls") ?: return emptyList()
        return arr.objects().mapNotNull { item ->
            val u = resolveRelativeUrl(baseUrl, item.optString("url"))
            val n = item.optString("name").ifBlank { u.substringAfterLast('/').ifBlank { "TVBox源" } }
            if (u.startsWith("http://", true) || u.startsWith("https://", true)) TvBoxMultiEntry104(n, u) else null
        }
    }

    fun list(context: Context, db: Library): List<TvBoxRepo104> {
        val raw = db.prefs.getString(PREF_KEY, "").orEmpty()
        val existing = if (raw.isNotBlank()) {
            runCatching { JSONArray(raw).objects().map(TvBoxRepo104::from).filter { it.id.isNotBlank() && it.url.isNotBlank() } }.getOrDefault(emptyList())
        } else emptyList()
        if (existing.isNotEmpty()) return existing
        // Auto-migrate legacy single subscription if already present
        val legacyUrl = db.secrets.read("subscription").trim()
        val legacyBody = db.secrets.read("source_config").trim()
        if (legacyUrl.isNotBlank() && legacyBody.isNotBlank()) {
            val id = "legacy"
            val count = runCatching { JSONObject(legacyBody).optJSONArray("sites")?.length() ?: 0 }.getOrDefault(0)
            val repo = TvBoxRepo104(id = id, name = "私人TVBox订阅", url = legacyUrl, enabled = true, siteCount = count, updatedAt = System.currentTimeMillis())
            runCatching { snapshotFile(context, id).writeText(legacyBody) }
            saveList(db, listOf(repo))
            return listOf(repo)
        }
        return emptyList()
    }

    fun saveList(db: Library, repos: List<TvBoxRepo104>) {
        val arr = JSONArray()
        repos.forEach { arr.put(it.json()) }
        db.prefs.edit().putString(PREF_KEY, arr.toString()).apply()
    }

    fun loadSites(context: Context, db: Library): List<Site> {
        val repos = list(context, db).filter { it.enabled }
        if (repos.isEmpty()) return emptyList()
        val out = mutableListOf<Site>()
        for (repo in repos) {
            val file = snapshotFile(context, repo.id)
            if (!file.isFile) continue
            runCatching {
                val config = JSONObject(file.readText())
                val rawJar = config.opt("spider").let { if (it is JSONObject) it.optString("url") else it?.toString().orEmpty() }
                val baseJar = resolveRelativeUrl(repo.url, rawJar)
                val groupName = if (repo.id == "legacy") "私人订阅" else "TVBox · ${repo.name}"
                config.optJSONArray("sites")?.objects().orEmpty().forEach { j ->
                    val s = Site.from(j)
                    val namespacedKey = if (repo.id == "legacy") s.key else "tvbox:${repo.id}:${s.key}"
                    val resolvedJar = resolveRelativeUrl(repo.url, s.jar.ifBlank { baseJar })
                    out += s.copy(key = namespacedKey, group = groupName, jar = resolvedJar)
                }
            }
        }
        return out
    }

    suspend fun importOrDiscover(context: Context, db: Library, name: String, url: String, existingId: String? = null): TvBoxImportResult104 {
        val cleanUrl = url.trim()
        val body = Net.text(cleanUrl)
        val multi = parseMultiRepoUrls(body, cleanUrl)
        if (multi.isNotEmpty()) {
            return TvBoxImportResult104.MultiStore(cleanUrl, multi)
        }
        val count = SubscriptionConfig.validate(body)
        val repos = list(context, db).toMutableList()
        val id = existingId ?: ("r" + sha256(cleanUrl.toByteArray()).take(8))
        val cleanName = name.trim().ifBlank { cleanUrl.toHttpUrlOrNull()?.host ?: "TVBox源" }
        snapshotFile(context, id).writeText(body)
        val repo = TvBoxRepo104(
            id = id,
            name = cleanName,
            url = cleanUrl,
            enabled = true,
            siteCount = count,
            updatedAt = System.currentTimeMillis(),
            lastError = ""
        )
        val idx = repos.indexOfFirst { it.id == id }
        if (idx >= 0) repos[idx] = repo else repos.add(repo)
        saveList(db, repos)
        return TvBoxImportResult104.Imported(repo)
    }

    suspend fun refreshRepo(context: Context, db: Library, id: String): TvBoxRepo104 {
        val repos = list(context, db).toMutableList()
        val idx = repos.indexOfFirst { it.id == id }
        require(idx >= 0) { "未找到该 TVBox 订阅" }
        val current = repos[idx]
        return try {
            val body = Net.text(current.url)
            val count = SubscriptionConfig.validate(body)
            snapshotFile(context, current.id).writeText(body)
            val updated = current.copy(siteCount = count, updatedAt = System.currentTimeMillis(), lastError = "")
            repos[idx] = updated
            saveList(db, repos)
            updated
        } catch (e: Exception) {
            // Keep last-good snapshot intact!
            val failed = current.copy(lastError = e.message?.take(60) ?: "刷新失败，保留上次可用快照")
            repos[idx] = failed
            saveList(db, repos)
            throw e
        }
    }

    fun toggleRepo(context: Context, db: Library, id: String) {
        val repos = list(context, db).map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        saveList(db, repos)
    }

    fun renameRepo(context: Context, db: Library, id: String, newName: String, newUrl: String) {
        val repos = list(context, db).map {
            if (it.id == id) it.copy(name = newName.trim().ifBlank { it.name }, url = newUrl.trim().ifBlank { it.url }) else it
        }
        saveList(db, repos)
    }

    fun deleteRepo(context: Context, db: Library, id: String) {
        val repos = list(context, db).filterNot { it.id == id }
        saveList(db, repos)
        runCatching { snapshotFile(context, id).delete() }
        if (id == "legacy") {
            db.secrets.save("subscription", "")
            db.secrets.save("source_config", "")
        }
    }
}

@Composable internal fun TvBoxManagerDialog104(
    m: PtvModel,
    onDismiss: () -> Unit
) {
    val c = LocalCinema.current
    val repos = m.tvBoxRepos104
    var showAdd by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var inputName by remember { mutableStateOf("") }
    var inputUrl by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var multiChoices by remember { mutableStateOf<List<TvBoxMultiEntry104>>(emptyList()) }
    var pickedUrls by remember { mutableStateOf<Set<String>>(emptySet()) }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color(0x88080914)), contentAlignment = Alignment.Center) {
            Column(
                Modifier.fillMaxWidth(0.88f).widthIn(max = 980.dp).fillMaxHeight(0.84f)
                    .background(Color(0xF2151428), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0x884F4A78), RoundedCornerShape(16.dp))
                    .trapFocusEdges104(up = true, down = true, left = true, right = true)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(Modifier.fillMaxWidth().trapFocusEdges104(right = true), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("TVBOX 源管理 · ${repos.size}个订阅", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("独立命名与地址映射 · 刷新失败自动保留上次可用快照 · 不在首页批量测速", color = c.muted, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Action(if (showAdd) "收起新增" else "+ 新增 TVBox 源", {
                            editingId = null; inputName = ""; inputUrl = ""; multiChoices = emptyList(); showAdd = !showAdd
                        })
                        Action("关闭", { if (!busy) onDismiss() })
                    }
                }

                if (showAdd || editingId != null) {
                    Column(
                        Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(10.dp))
                            .border(1.dp, PcAccent.copy(alpha = 0.5f), RoundedCornerShape(10.dp)).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(if (editingId != null) "编辑 TVBox 源" else "新增 TVBox 源（支持单仓 JSON 或 urls 多仓索引）", color = PcAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Entry(inputName, { inputName = it }, "自定义名称（如：饭太硬 / 私人源）")
                        Entry(inputUrl, { inputUrl = it }, "TVBox 订阅地址（http/https）")
                        Row(Modifier.trapFocusEdges104(right = true), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action(if (busy) "正在导入…" else "确认保存并导入", {
                                if (busy || inputUrl.isBlank()) return@Action
                                busy = true
                                m.saveTvBoxRepo104(inputName, inputUrl, editingId) { multi ->
                                    busy = false
                                    if (multi.isNotEmpty()) {
                                        multiChoices = multi
                                        pickedUrls = multi.take(3).map { it.url }.toSet()
                                    } else {
                                        showAdd = false; editingId = null; inputName = ""; inputUrl = ""
                                    }
                                }
                            })
                            Action("取消", { showAdd = false; editingId = null; multiChoices = emptyList() })
                        }
                        if (multiChoices.isNotEmpty()) {
                            Text("检测到多仓索引（共 ${multiChoices.size} 个子仓），请勾选需要导入的仓库：", color = PcGreen, fontSize = 12.5.sp)
                            LazyColumn(Modifier.heightIn(max = 180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(multiChoices, key = { it.url }) { entry ->
                                    val checked = entry.url in pickedUrls
                                    PcChip(
                                        "${if (checked) "✓ " else ""}${entry.name} · ${entry.url.take(48)}",
                                        checked,
                                        { pickedUrls = if (checked) pickedUrls - entry.url else pickedUrls + entry.url }
                                    )
                                }
                            }
                            Action("导入已选 ${pickedUrls.size} 个子仓", {
                                if (busy || pickedUrls.isEmpty()) return@Action
                                busy = true
                                val chosen = multiChoices.filter { it.url in pickedUrls }
                                m.importTvBoxMulti104(chosen) {
                                    busy = false; multiChoices = emptyList(); showAdd = false; inputName = ""; inputUrl = ""
                                }
                            })
                        }
                    }
                }

                LazyColumn(
                    Modifier.weight(1f).trapFocusEdges104(down = true, right = true),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(repos, key = { it.id }) { repo ->
                        Column(
                            Modifier.fillMaxWidth().background(c.surface, RoundedCornerShape(10.dp))
                                .border(1.dp, if (repo.enabled) c.border else c.border.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(repo.name, color = if (repo.enabled) Color.White else c.muted, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                Text("${repo.siteCount}站 · ${if (repo.enabled) "已启用" else "已停用"}", color = if (repo.enabled) PcGreen else c.muted, fontSize = 12.sp)
                            }
                            Text(repo.url, color = c.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (repo.lastError.isNotBlank()) Text("上次刷新异常（已保留快照）：${repo.lastError}", color = Color(0xFFFCA5A5), fontSize = 11.5.sp, maxLines = 1)
                            Row(Modifier.trapFocusEdges104(right = true), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PcChip(if (repo.enabled) "停用" else "启用", repo.enabled, { m.toggleTvBoxRepo104(repo.id) })
                                PcChip("刷新更新", false, { m.refreshTvBoxRepo104(repo.id) })
                                PcChip("编辑", false, { editingId = repo.id; inputName = repo.name; inputUrl = repo.url; showAdd = false })
                                PcChip("删除", false, { m.deleteTvBoxRepo104(repo.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}
