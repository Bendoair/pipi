package pipi.android.discovery

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import pipi.shared.discovery.DirectAddRequest
import pipi.shared.discovery.HeartbeatRequest
import pipi.shared.discovery.HeartbeatResponse
import pipi.shared.discovery.IceServersResponse
import pipi.shared.discovery.PeerPresence
import pipi.shared.discovery.PresencePeersResponse
import pipi.shared.discovery.PresenceQueryRequest
import pipi.shared.discovery.SignalDrainRequest
import pipi.shared.discovery.SignalDrainResponse
import pipi.shared.discovery.SignalEnvelope

class PresenceException(message: String) : Exception(message)

class PresenceClient(
    private val baseUrl: () -> String,
    private val httpClient: HttpClient = defaultHttpClient(),
) {
    suspend fun health(): Boolean =
        try {
            val response = httpClient.get("${baseUrl()}/health")
            response.status.isSuccess() && response.bodyAsText() == "ok"
        } catch (_: Exception) {
            false
        }

    suspend fun heartbeat(request: HeartbeatRequest): HeartbeatResponse {
        val response = httpClient.post("${baseUrl()}/presence/heartbeat") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (!response.status.isSuccess()) {
            throw PresenceException(response.bodyAsText().ifBlank { "heartbeat failed" })
        }
        return response.body()
    }

    suspend fun iceServers(): IceServersResponse {
        val response = httpClient.get("${baseUrl()}/presence/ice")
        if (!response.status.isSuccess()) {
            throw PresenceException(response.bodyAsText().ifBlank { "ice failed" })
        }
        return response.body()
    }

    suspend fun postSignal(envelope: SignalEnvelope) {
        val response = httpClient.post("${baseUrl()}/presence/signal") {
            contentType(ContentType.Application.Json)
            setBody(envelope)
        }
        if (!response.status.isSuccess()) {
            throw PresenceException(response.bodyAsText().ifBlank { "signal failed" })
        }
    }

    suspend fun drainSignals(publicKey: String): List<SignalEnvelope> {
        val response = httpClient.post("${baseUrl()}/presence/signals") {
            contentType(ContentType.Application.Json)
            setBody(SignalDrainRequest(publicKey))
        }
        if (!response.status.isSuccess()) {
            throw PresenceException(response.bodyAsText().ifBlank { "signals failed" })
        }
        return response.body<SignalDrainResponse>().signals
    }

    suspend fun query(publicKeys: List<String>): List<PeerPresence> {
        if (publicKeys.isEmpty()) return emptyList()
        val response = httpClient.post("${baseUrl()}/presence/query") {
            contentType(ContentType.Application.Json)
            setBody(PresenceQueryRequest(publicKeys))
        }
        if (!response.status.isSuccess()) {
            throw PresenceException(response.bodyAsText().ifBlank { "query failed" })
        }
        return response.body<PresencePeersResponse>().peers
    }

    suspend fun direct(token: String): List<PeerPresence> {
        val response = httpClient.post("${baseUrl()}/presence/direct") {
            contentType(ContentType.Application.Json)
            setBody(DirectAddRequest(token))
        }
        if (response.status == HttpStatusCode.NotFound) {
            throw PresenceException("peer not found")
        }
        if (!response.status.isSuccess()) {
            throw PresenceException(response.bodyAsText().ifBlank { "direct add failed" })
        }
        return response.body<PresencePeersResponse>().peers
    }

    suspend fun directory(): List<PeerPresence> {
        val response = httpClient.get("${baseUrl()}/presence/directory")
        if (!response.status.isSuccess()) {
            throw PresenceException(response.bodyAsText().ifBlank { "directory failed" })
        }
        return response.body<PresencePeersResponse>().peers
    }

    fun close() {
        httpClient.close()
    }

    companion object {
        fun defaultHttpClient(): HttpClient = HttpClient(CIO) {
            expectSuccess = false
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }
}
