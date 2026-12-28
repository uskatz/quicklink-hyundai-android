package com.quicklink.hyundai.api

import com.quicklink.hyundai.model.ActionPollStatus
import com.quicklink.hyundai.model.AuthToken
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.Credentials
import com.quicklink.hyundai.model.EngineType
import com.quicklink.hyundai.model.Vehicle
import com.quicklink.hyundai.model.VehicleStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.ConnectionSpec
import okhttp3.Headers
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

open class HyundaiApiException(message: String, cause: Throwable? = null) : Exception(message, cause)
class InvalidCredentialsException(message: String) : HyundaiApiException(message)
class AccountLockedException(message: String) : HyundaiApiException(message)
class ServiceUnavailableException(message: String) : HyundaiApiException(message)
class SessionExpiredException(message: String) : HyundaiApiException(message)

/**
 * Direct Kotlin client for the Hyundai USA Blue Link mobile API (`api.telematics.hyundaiusa.com`).
 *
 * Implements the exact endpoints, headers, token refresh, ICE/Hybrid & EV remote start payloads,
 * lock/unlock, horn/lights, cached/live status, and action status polling matching
 * `Hyundai-Kia-Connect/hyundai_kia_connect_api`.
 */
class HyundaiUsaApiClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val httpClient: OkHttpClient = defaultHttpClient(),
    private val utcOffsetHoursProvider: () -> Int = {
        ZonedDateTime.now(ZoneId.systemDefault()).offset.totalSeconds / 3600
    }
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()
    private val normalizedBaseUrl = baseUrl.trimEnd('/')
    private val loginApiBase = "$normalizedBaseUrl/v2/ac/"
    private val apiBase = "$normalizedBaseUrl/ac/v2/"

    private fun baseHeaders(): Headers.Builder {
        return Headers.Builder()
            .add("content-type", "application/json;charset=UTF-8")
            .add("accept", "application/json, text/plain, */*")
            .add("accept-language", "en-US,en;q=0.9")
            .add("user-agent", USER_AGENT)
            .add("origin", normalizedBaseUrl)
            .add("referer", "$normalizedBaseUrl/login")
            .add("from", "SPA")
            .add("to", "ISS")
            .add("language", "0")
            .add("offset", utcOffsetHoursProvider().toString())
            .add("sec-fetch-dest", "empty")
            .add("sec-fetch-mode", "cors")
            .add("sec-fetch-site", "same-origin")
            .add("refresh", "false")
            .add("encryptFlag", "false")
            .add("brandIndicator", "H")
            .add("client_id", CLIENT_ID)
            .add("clientSecret", CLIENT_SECRET)
    }

    private fun authenticatedHeaders(credentials: Credentials, token: AuthToken): Headers.Builder {
        return baseHeaders()
            .add("username", credentials.email)
            .add("accessToken", token.accessToken)
            .add("blueLinkServicePin", credentials.pin)
    }

    private fun vehicleHeaders(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle
    ): Headers.Builder {
        return authenticatedHeaders(credentials, token)
            .add("registrationId", vehicle.regId)
            .add("gen", vehicle.generation)
            .add("vin", vehicle.vin)
    }

    suspend fun login(email: String, password: String): AuthToken = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("username", email)
            put("password", password)
        }
        val request = Request.Builder()
            .url("${loginApiBase}oauth/token")
            .headers(baseHeaders().build())
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        executeJsonObject(request, "login") { root ->
            parseTokenResponse(root)
        }
    }

    suspend fun refreshAccessToken(
        credentials: Credentials,
        currentRefreshToken: String?
    ): AuthToken = withContext(Dispatchers.IO) {
        if (!currentRefreshToken.isNullOrBlank()) {
            try {
                val payload = buildJsonObject {
                    put("username", credentials.email)
                    put("password", credentials.password)
                    put("grant_type", "refresh_token")
                    put("refresh_token", currentRefreshToken)
                }
                val request = Request.Builder()
                    .url("${loginApiBase}oauth/token")
                    .headers(baseHeaders().build())
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                return@withContext executeJsonObject(request, "refresh_token") { root ->
                    parseTokenResponse(root, fallbackRefreshToken = currentRefreshToken)
                }
            } catch (e: InvalidCredentialsException) {
                throw e
            } catch (e: AccountLockedException) {
                throw e
            } catch (_: Exception) {
                // Fall back to full login if refresh exchange fails
            }
        }
        login(credentials.email, credentials.password)
    }

    suspend fun getVehicles(
        credentials: Credentials,
        token: AuthToken
    ): List<Vehicle> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${apiBase}enrollment/details/${credentials.email}")
            .headers(authenticatedHeaders(credentials, token).build())
            .get()
            .build()

        executeJsonObject(request, "get_vehicles") { root ->
            val enrolled = root["enrolledVehicleDetails"]?.jsonArray
                ?: throw SessionExpiredException("Missing enrolledVehicleDetails in Hyundai response.")

            enrolled.mapNotNull { entryEl ->
                val details = entryEl.jsonObject["vehicleDetails"]?.jsonObject ?: return@mapNotNull null
                val regId = details.str("regid") ?: return@mapNotNull null
                val vin = details.str("vin") ?: return@mapNotNull null
                val nickname = details.str("nickName")?.takeIf { it.isNotBlank() }
                    ?: details.str("modelCode")
                    ?: "My Hyundai"
                val evStatus = details.str("evStatus")
                val engineType = when (evStatus) {
                    "E" -> EngineType.EV
                    "P" -> EngineType.PHEV
                    "H" -> EngineType.HYBRID
                    else -> EngineType.ICE
                }
                Vehicle(
                    regId = regId,
                    vin = vin,
                    nickname = nickname,
                    modelCode = details.str("modelCode") ?: "",
                    generation = details.str("vehicleGeneration") ?: "2",
                    engineType = engineType,
                    enrollmentStatus = details.str("enrollmentStatus") ?: "ACTIVE",
                    odometerMiles = details.dbl("odometer")
                )
            }
        }
    }

    suspend fun getVehicleStatus(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle,
        forceRefresh: Boolean = false
    ): VehicleStatus = withContext(Dispatchers.IO) {
        val headersBuilder = vehicleHeaders(credentials, token, vehicle)
        if (forceRefresh) {
            headersBuilder.set("REFRESH", "true")
        }

        val request = Request.Builder()
            .url("${apiBase}rcs/rvs/vehicleStatus")
            .headers(headersBuilder.build())
            .get()
            .build()

        executeJsonObject(request, "vehicle_status") { root ->
            val status = root["vehicleStatus"]?.jsonObject
                ?: throw HyundaiApiException("Missing vehicleStatus payload in response.")

            val airTempRaw = status.obj("airTemp")?.str("value")
            val parsedTemp = when (airTempRaw?.uppercase()) {
                "LO" -> com.quicklink.hyundai.model.TempScale.LO
                "HI" -> com.quicklink.hyundai.model.TempScale.HI
                null, "OFF" -> null
                else -> airTempRaw.toDoubleOrNull()?.toInt()
            }

            val doorOpenObj = status.obj("doorOpen")
            val anyDoorOpen = listOf("frontLeft", "frontRight", "backLeft", "backRight").any { key ->
                doorOpenObj?.int(key)?.let { it != 0 } == true || doorOpenObj?.bool(key) == true
            }

            val dteMiles = status.obj("dte")?.dbl("value")?.toInt()
                ?: status.obj("evStatus")
                    ?.arr("drvDistance")
                    ?.firstOrNull()?.jsonObject
                    ?.obj("rangeByFuel")
                    ?.obj("gasModeRange")
                    ?.dbl("value")?.toInt()

            VehicleStatus(
                isLocked = status.bool("doorLock"),
                engineRunning = status.bool("engine"),
                climateOn = status.bool("airCtrlOn"),
                targetTempF = parsedTemp,
                defrostOn = status.bool("defrost"),
                rearDefrostOn = status.int("sideBackWindowHeat")?.let { it != 0 }
                    ?: status.bool("sideBackWindowHeat"),
                steeringWheelHeatOn = status.int("steerWheelHeat")?.let { it != 0 }
                    ?: status.bool("steerWheelHeat"),
                fuelLevelPercent = status.int("fuelLevel"),
                fuelRangeMiles = dteMiles,
                battery12vPercent = status.obj("battery")?.int("batSoc"),
                odometerMiles = status.dbl("odometer") ?: vehicle.odometerMiles,
                anyDoorOpen = anyDoorOpen,
                trunkOpen = status.bool("trunkOpen") ?: false,
                hoodOpen = status.bool("hoodOpen") ?: false,
                lastUpdatedIso = status.str("dateTime"),
                fetchedAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    suspend fun lockDoors(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle
    ): String? = withContext(Dispatchers.IO) {
        val headers = vehicleHeaders(credentials, token, vehicle)
            .add("APPCLOUD-VIN", vehicle.vin)
            .build()
        val payload = buildJsonObject {
            put("userName", credentials.email)
            put("vin", vehicle.vin)
        }
        val request = Request.Builder()
            .url("${apiBase}rcs/rdo/off")
            .headers(headers)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeActionCommand(request, "lock")
    }

    suspend fun unlockDoors(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle
    ): String? = withContext(Dispatchers.IO) {
        val headers = vehicleHeaders(credentials, token, vehicle)
            .add("APPCLOUD-VIN", vehicle.vin)
            .build()
        val payload = buildJsonObject {
            put("userName", credentials.email)
            put("vin", vehicle.vin)
        }
        val request = Request.Builder()
            .url("${apiBase}rcs/rdo/on")
            .headers(headers)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeActionCommand(request, "unlock")
    }

    suspend fun startEngine(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle,
        options: ClimateOptions
    ): String? = withContext(Dispatchers.IO) {
        val clampedTemp = com.quicklink.hyundai.model.TempScale.clamp(options.temperatureF)
        val clampedDuration = options.durationMinutes.coerceIn(1, 10)
        val headers = vehicleHeaders(credentials, token, vehicle).build()

        val url = if (vehicle.engineType == EngineType.EV) {
            "${apiBase}evc/fatc/start"
        } else {
            "${apiBase}rcs/rsc/start"
        }

        val tempStringValue = when (clampedTemp) {
            com.quicklink.hyundai.model.TempScale.LO -> "LO"
            com.quicklink.hyundai.model.TempScale.HI -> "HI"
            else -> clampedTemp.toString()
        }

        val payload = if (vehicle.engineType == EngineType.EV) {
            buildJsonObject {
                put("airCtrl", if (options.climateOn) 1 else 0)
                putJsonObject("airTemp") {
                    put("value", tempStringValue)
                    put("unit", 1)
                }
                put("defrost", options.defrost)
                put("heating1", options.heating1Code())
                if (vehicle.generation == "3") {
                    put("igniOnDuration", clampedDuration)
                    putJsonObject("seatHeaterVentInfo") {
                        put("drvSeatHeatState", options.driverSeat.apiValue)
                        put("astSeatHeatState", options.passengerSeat.apiValue)
                        put("rlSeatHeatState", 0)
                        put("rrSeatHeatState", 0)
                    }
                }
            }
        } else {
            // Note: Hyundai USA ICE/Hybrid endpoint accepts "LO", 62..82, or "HI" for airTemp.value
            // and expects `regId` in the JSON body `vin` field.
            buildJsonObject {
                put("Ims", 0)
                put("airCtrl", if (options.climateOn) 1 else 0)
                putJsonObject("airTemp") {
                    put("unit", 1)
                    if (clampedTemp == com.quicklink.hyundai.model.TempScale.LO ||
                        clampedTemp == com.quicklink.hyundai.model.TempScale.HI
                    ) {
                        put("value", tempStringValue)
                    } else {
                        put("value", clampedTemp)
                    }
                }
                put("defrost", options.defrost)
                put("heating1", options.heating1Code())
                put("igniOnDuration", clampedDuration)
                putJsonObject("seatHeaterVentInfo") {
                    put("drvSeatHeatState", options.driverSeat.apiValue)
                    put("astSeatHeatState", options.passengerSeat.apiValue)
                    put("rlSeatHeatState", 0)
                    put("rrSeatHeatState", 0)
                }
                put("username", credentials.email)
                put("vin", vehicle.regId)
            }
        }

        val request = Request.Builder()
            .url(url)
            .headers(headers)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeActionCommand(request, "start_engine")
    }

    suspend fun stopEngine(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle
    ): String? = withContext(Dispatchers.IO) {
        val url = if (vehicle.engineType == EngineType.EV) {
            "${apiBase}evc/fatc/stop"
        } else {
            "${apiBase}rcs/rsc/stop"
        }
        val request = Request.Builder()
            .url(url)
            .headers(vehicleHeaders(credentials, token, vehicle).build())
            .post(ByteArray(0).toRequestBody(null))
            .build()
        executeActionCommand(request, "stop_engine")
    }

    suspend fun startHornAndLights(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle
    ): String? = withContext(Dispatchers.IO) {
        val headers = vehicleHeaders(credentials, token, vehicle)
            .add("APPCLOUD-VIN", vehicle.vin)
            .build()
        val payload = buildJsonObject {
            put("userName", credentials.email)
            put("vin", vehicle.vin)
        }
        val request = Request.Builder()
            .url("${apiBase}rcs/rhl/hnl")
            .headers(headers)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeActionCommand(request, "horn_and_lights")
    }

    suspend fun pollActionStatus(
        credentials: Credentials,
        token: AuthToken,
        vehicle: Vehicle,
        transactionId: String,
        serviceType: String = "REMOTE_POLL",
        maxAttempts: Int = 18,
        pollIntervalMs: Long = 2_000L
    ): ActionPollStatus = withContext(Dispatchers.IO) {
        val headers = vehicleHeaders(credentials, token, vehicle)
            .add("tid", transactionId)
            .add("login_id", credentials.email)
            .add("service_type", serviceType)
            .build()

        repeat(maxAttempts) { attempt ->
            val request = Request.Builder()
                .url("${apiBase}rmt/getRunningStatus")
                .headers(headers)
                .get()
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    if (response.code == 401) {
                        throw SessionExpiredException("Session expired while checking status.")
                    }
                    val body = response.body?.string().orEmpty()
                    if (response.isSuccessful && body.isNotBlank()) {
                        val root = json.parseToJsonElement(body).jsonObject
                        when (root.str("status")?.uppercase()) {
                            "SUCCESS" -> return@withContext ActionPollStatus.SUCCESS
                            "ERROR", "FAILED", "FAIL" -> return@withContext ActionPollStatus.FAILED
                        }
                    }
                }
            } catch (e: SessionExpiredException) {
                throw e
            } catch (_: Exception) {
                // Keep polling briefly on transient network blips
            }

            if (attempt < maxAttempts - 1) {
                delay(pollIntervalMs)
            }
        }
        ActionPollStatus.TIMEOUT
    }

    private fun <T> executeJsonObject(
        request: Request,
        actionName: String,
        parser: (JsonObject) -> T
    ): T {
        val response = try {
            httpClient.newCall(request).execute()
        } catch (e: IOException) {
            throw HyundaiApiException("Network error during $actionName: ${e.message}", e)
        }
        response.use { resp ->
            val bodyText = resp.body?.string().orEmpty()
            if (resp.code == 401) {
                throw SessionExpiredException("Hyundai session expired (HTTP 401).")
            }
            val parsed = parseJsonOrNull(bodyText)
            if (parsed != null) {
                checkResponseForErrors(parsed)
            }
            if (!resp.isSuccessful) {
                throw HyundaiApiException("$actionName failed (HTTP ${resp.code}): ${bodyText.take(180)}")
            }
            val root = parsed
                ?: throw HyundaiApiException("$actionName returned an empty response.")
            return parser(root)
        }
    }

    private fun executeActionCommand(request: Request, actionName: String): String? {
        val response = try {
            httpClient.newCall(request).execute()
        } catch (e: IOException) {
            throw HyundaiApiException("Network error during $actionName: ${e.message}", e)
        }
        response.use { resp ->
            val bodyText = resp.body?.string().orEmpty()
            if (resp.code == 401) {
                throw SessionExpiredException("Hyundai session expired (HTTP 401).")
            }
            val parsed = parseJsonOrNull(bodyText)
            if (parsed != null) {
                checkResponseForErrors(parsed)
            }
            if (!resp.isSuccessful) {
                throw HyundaiApiException("$actionName failed (HTTP ${resp.code}): ${bodyText.take(180)}")
            }
            // Control commands often return HTTP 200 with an empty body on success.
            return extractTransactionId(resp)
        }
    }

    private fun parseTokenResponse(
        root: JsonObject,
        fallbackRefreshToken: String? = null
    ): AuthToken {
        val accessToken = root.str("access_token")
            ?: throw HyundaiApiException("Login response did not include an access_token.")
        val refreshToken = root.str("refresh_token") ?: fallbackRefreshToken
        val expiresInSeconds = root.dbl("expires_in")?.toLong() ?: 1800L
        return AuthToken(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresAtEpochMs = System.currentTimeMillis() + (expiresInSeconds * 1000L)
        )
    }

    private fun checkResponseForErrors(root: JsonObject) {
        val errorCode = root.str("errorCode") ?: return
        val errorMessage = root.str("errorMessage") ?: "Unknown Hyundai API error"
        val systemName = root.str("systemName") ?: ""
        val functionName = root.str("functionName") ?: ""
        val lower = errorMessage.lowercase()

        if (errorCode == "401" || lower.contains("invalid token") || lower.contains("expired")) {
            throw SessionExpiredException(errorMessage)
        }
        if (systemName == "IDM" && functionName == "customerLogin") {
            if (lower.contains("incorrect username or password") || lower.contains("invalid")) {
                throw InvalidCredentialsException("Incorrect MyHyundai email or password.")
            }
            if (lower.contains("locked")) {
                throw AccountLockedException("Your MyHyundai account appears locked: $errorMessage")
            }
        }
        if (errorCode == "502") {
            throw ServiceUnavailableException("Hyundai Blue Link service temporarily unavailable: $errorMessage")
        }
        val suffix = if (systemName.isNotBlank() || functionName.isNotBlank()) " [$systemName/$functionName]" else ""
        throw HyundaiApiException("Blue Link error $errorCode$suffix: $errorMessage")
    }

    private fun parseJsonOrNull(bodyText: String): JsonObject? {
        if (bodyText.isBlank()) return null
        return try {
            json.parseToJsonElement(bodyText) as? JsonObject
        } catch (_: Exception) {
            null
        }
    }

    private fun extractTransactionId(response: Response): String? {
        return response.header("tmsTid")
            ?: response.header("transactionId")
            ?: response.header("Xid")
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.telematics.hyundaiusa.com"
        const val MIN_TEMP_F = 62
        const val MAX_TEMP_F = 82

        private const val CLIENT_ID = "m66129Bb-em93-SPAHYN-bZ91-am4540zp19920"
        private const val CLIENT_SECRET = "v558o935-6nne-423i-baa8"
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/75.0.3770.142 Safari/537.36"

        fun defaultHttpClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
                .connectTimeout(25, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .build()
        }
    }
}

private fun JsonObject.str(key: String): String? {
    val el: JsonElement = this[key] ?: return null
    if (el is JsonNull) return null
    return (el as? JsonPrimitive)?.contentOrNull
}

private fun JsonObject.int(key: String): Int? {
    val el: JsonElement = this[key] ?: return null
    if (el is JsonNull) return null
    return (el as? JsonPrimitive)?.intOrNull ?: (el as? JsonPrimitive)?.contentOrNull?.toIntOrNull()
}

private fun JsonObject.dbl(key: String): Double? {
    val el: JsonElement = this[key] ?: return null
    if (el is JsonNull) return null
    return (el as? JsonPrimitive)?.doubleOrNull ?: (el as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()
}

private fun JsonObject.bool(key: String): Boolean? {
    val el: JsonElement = this[key] ?: return null
    if (el is JsonNull) return null
    val p = el as? JsonPrimitive ?: return null
    p.booleanOrNull?.let { return it }
    return when (p.contentOrNull?.lowercase()) {
        "true", "1" -> true
        "false", "0" -> false
        else -> null
    }
}

private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
private fun JsonObject.arr(key: String): JsonArray? = this[key] as? JsonArray
