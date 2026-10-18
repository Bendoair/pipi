package pipi.server

import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import java.time.Instant
import kotlinx.serialization.json.Json
import pipi.server.dashboard.renderDashboard
import pipi.server.presence.PresenceRegistry
import pipi.server.presence.presenceRoutes

fun main() {
    embeddedServer(CIO, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module(
    registry: PresenceRegistry = PresenceRegistry(),
    startedAt: Instant = Instant.now(),
) {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    routing {
        get("/health") {
            call.respondText("ok")
        }
        get("/") {
            call.respondText(
                renderDashboard(registry.snapshot(), startedAt),
                ContentType.Text.Html,
            )
        }
        presenceRoutes(registry)
    }
}
