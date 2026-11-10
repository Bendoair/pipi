package pipi.dashboard

import kotlin.js.Promise
import kotlinx.coroutines.await
import kotlinx.serialization.json.Json
import pipi.dashboard.api.DashboardSnapshot

private val json = Json { ignoreUnknownKeys = true }

private external interface FetchResponse : JsAny {
    val ok: Boolean
    val status: Short
    fun text(): Promise<JsString>
}

@JsFun("(input) => fetch(input)")
private external fun fetch(input: String): Promise<FetchResponse>

actual suspend fun fetchDashboard(): DashboardSnapshot {
    val response: FetchResponse = fetch("/api/dashboard").await()
    if (!response.ok) {
        error("HTTP ${response.status}")
    }
    val body = response.text().await<JsString>().toString()
    return json.decodeFromString(DashboardSnapshot.serializer(), body)
}
