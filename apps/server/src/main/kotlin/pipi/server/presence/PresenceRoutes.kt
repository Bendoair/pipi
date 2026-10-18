package pipi.server.presence

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.serialization.SerializationException
import pipi.shared.discovery.DirectAddRequest
import pipi.shared.discovery.HeartbeatRequest
import pipi.shared.discovery.PresencePeersResponse
import pipi.shared.discovery.PresenceQueryRequest

fun Route.presenceRoutes(registry: PresenceRegistry) {
    get("/presence/directory") {
        call.respond(PresencePeersResponse(registry.directory()))
    }

    post("/presence/heartbeat") {
        val request = call.receiveBody<HeartbeatRequest>() ?: return@post
        when (val result = registry.heartbeat(request)) {
            is HeartbeatResult.Accepted -> call.respond(result.peer)
            is HeartbeatResult.Rejected -> call.respondText(
                result.message,
                status = HttpStatusCode.BadRequest,
            )
        }
    }

    post("/presence/query") {
        val request = call.receiveBody<PresenceQueryRequest>() ?: return@post
        when (val result = registry.query(request.publicKeys)) {
            is QueryResult.Ok -> call.respond(PresencePeersResponse(result.peers))
            QueryResult.Empty -> call.respondText(
                "at least one public key is required",
                status = HttpStatusCode.BadRequest,
            )
            QueryResult.TooMany -> call.respondText(
                "at most $PRESENCE_QUERY_LIMIT ids are allowed",
                status = HttpStatusCode.BadRequest,
            )
        }
    }

    post("/presence/direct") {
        val request = call.receiveBody<DirectAddRequest>() ?: return@post
        val peers = registry.direct(request.token)
        if (peers == null) {
            call.respond(HttpStatusCode.NotFound)
        } else {
            call.respond(PresencePeersResponse(peers))
        }
    }
}

private suspend inline fun <reified T> ApplicationCall.receiveBody(): T? =
    try {
        receive()
    } catch (_: BadRequestException) {
        respondText("invalid body", status = HttpStatusCode.BadRequest)
        null
    } catch (_: SerializationException) {
        respondText("invalid body", status = HttpStatusCode.BadRequest)
        null
    }
