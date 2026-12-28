package com.quicklink.hyundai

import com.quicklink.hyundai.api.HyundaiUsaApiClient
import com.quicklink.hyundai.api.InvalidCredentialsException
import com.quicklink.hyundai.model.ActionPollStatus
import com.quicklink.hyundai.model.AuthToken
import com.quicklink.hyundai.model.ClimateOptions
import com.quicklink.hyundai.model.Credentials
import com.quicklink.hyundai.model.EngineType
import com.quicklink.hyundai.model.SeatLevel
import com.quicklink.hyundai.model.Vehicle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HyundaiUsaApiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: HyundaiUsaApiClient

    private val credentials = Credentials("driver@example.com", "secret123", "1234")
    private val token = AuthToken("access-abc", "refresh-xyz", System.currentTimeMillis() + 1_800_000L)
    private val vehicle = Vehicle(
        regId = "REG-998877",
        vin = "5NMS3DAJ7PH123456",
        nickname = "Tucson Hybrid",
        modelCode = "TUCSON",
        generation = "3",
        engineType = EngineType.ICE
    )

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = HyundaiUsaApiClient(
            baseUrl = server.url("/").toString().trimEnd('/'),
            httpClient = OkHttpClient.Builder().build(),
            utcOffsetHoursProvider = { -8 }
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun login_parsesTokensAndSendsRequiredHeaders() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"access_token":"tok123","refresh_token":"ref456","expires_in":"1800"}""")
        )

        val result = client.login("driver@example.com", "secret123")
        assertEquals("tok123", result.accessToken)
        assertEquals("ref456", result.refreshToken)
        assertFalse(result.isExpired())

        val req = server.takeRequest()
        assertEquals("/v2/ac/oauth/token", req.path)
        assertEquals("POST", req.method)
        assertEquals("H", req.getHeader("brandIndicator"))
        assertEquals("SPA", req.getHeader("from"))
        assertEquals("ISS", req.getHeader("to"))
        assertEquals("-8", req.getHeader("offset"))
        assertNotNull(req.getHeader("client_id"))
        assertNotNull(req.getHeader("clientSecret"))
    }

    @Test(expected = InvalidCredentialsException::class)
    fun login_throwsInvalidCredentialsOnIdmError() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{"errorCode":"400","systemName":"IDM","functionName":"customerLogin","errorMessage":"Incorrect username or password"}"""
                )
        )
        client.login("driver@example.com", "wrong")
    }

    @Test
    fun getVehicles_parsesEnrollmentDetails() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "enrolledVehicleDetails": [
                    {
                      "vehicleDetails": {
                        "regid": "REG-998877",
                        "vin": "5NMS3DAJ7PH123456",
                        "nickName": "My Tucson",
                        "modelCode": "TUCSON",
                        "evStatus": "N",
                        "vehicleGeneration": "3",
                        "enrollmentStatus": "ACTIVE",
                        "odometer": 12450.5
                      }
                    }
                  ]
                }
                """.trimIndent()
            )
        )

        val vehicles = client.getVehicles(credentials, token)
        assertEquals(1, vehicles.size)
        assertEquals("REG-998877", vehicles[0].regId)
        assertEquals("5NMS3DAJ7PH123456", vehicles[0].vin)
        assertEquals("My Tucson", vehicles[0].nickname)
        assertEquals(EngineType.ICE, vehicles[0].engineType)

        val req = server.takeRequest()
        assertEquals("/ac/v2/enrollment/details/driver@example.com", req.path)
        assertEquals("access-abc", req.getHeader("accessToken"))
        assertEquals("1234", req.getHeader("blueLinkServicePin"))
    }

    @Test
    fun lockAndUnlock_handleEmpty200BodyAndReturnTransactionId() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("tmsTid", "tx-lock-1")
                .setBody("")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("transactionId", "tx-unlock-2")
                .setBody("")
        )

        val lockTx = client.lockDoors(credentials, token, vehicle)
        val unlockTx = client.unlockDoors(credentials, token, vehicle)

        assertEquals("tx-lock-1", lockTx)
        assertEquals("tx-unlock-2", unlockTx)

        val lockReq = server.takeRequest()
        assertEquals("/ac/v2/rcs/rdo/off", lockReq.path)
        assertEquals(vehicle.vin, lockReq.getHeader("APPCLOUD-VIN"))

        val unlockReq = server.takeRequest()
        assertEquals("/ac/v2/rcs/rdo/on", unlockReq.path)
        assertEquals(vehicle.vin, unlockReq.getHeader("APPCLOUD-VIN"))
    }

    @Test
    fun startEngineIce_sendsExpectedClimatePayloadAndRegIdAsBodyVin() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("tmsTid", "tx-start-99")
                .setBody("")
        )

        val options = ClimateOptions(
            temperatureF = 76,
            climateOn = true,
            defrost = true,
            rearWindowAndMirrors = true,
            steeringWheelHeat = true,
            driverSeat = SeatLevel.HIGH_HEAT,
            passengerSeat = SeatLevel.LOW_COOL,
            durationMinutes = 10
        )

        val txId = client.startEngine(credentials, token, vehicle, options)
        assertEquals("tx-start-99", txId)

        val req = server.takeRequest()
        assertEquals("/ac/v2/rcs/rsc/start", req.path)
        assertEquals(vehicle.regId, req.getHeader("registrationId"))
        assertEquals(vehicle.vin, req.getHeader("vin"))

        val body = Json.parseToJsonElement(req.body.readUtf8()).jsonObject
        assertEquals(1, body["airCtrl"]!!.jsonPrimitive.int)
        assertEquals(76, body["airTemp"]!!.jsonObject["value"]!!.jsonPrimitive.int)
        assertEquals(1, body["airTemp"]!!.jsonObject["unit"]!!.jsonPrimitive.int)
        assertEquals(1, body["heating1"]!!.jsonPrimitive.int)
        assertEquals(10, body["igniOnDuration"]!!.jsonPrimitive.int)
        assertEquals(8, body["seatHeaterVentInfo"]!!.jsonObject["drvSeatHeatState"]!!.jsonPrimitive.int)
        assertEquals(3, body["seatHeaterVentInfo"]!!.jsonObject["astSeatHeatState"]!!.jsonPrimitive.int)
        assertEquals(vehicle.regId, body["vin"]!!.jsonPrimitive.content)
    }

    @Test
    fun pollActionStatus_usesGetAndResolvesSuccess() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"status":"PENDING"}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"status":"SUCCESS"}"""))

        val status = client.pollActionStatus(
            credentials = credentials,
            token = token,
            vehicle = vehicle,
            transactionId = "tx-123",
            maxAttempts = 3,
            pollIntervalMs = 1L
        )
        assertEquals(ActionPollStatus.SUCCESS, status)

        val req1 = server.takeRequest()
        assertEquals("GET", req1.method)
        assertEquals("/ac/v2/rmt/getRunningStatus", req1.path)
        assertEquals("tx-123", req1.getHeader("tid"))
        assertEquals("REMOTE_POLL", req1.getHeader("service_type"))
    }

    @Test
    fun getVehicleStatus_parsesDoorsEngineFuelAndTemp() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "vehicleStatus": {
                    "dateTime": "2026-12-27T17:15:00Z",
                    "doorLock": true,
                    "engine": false,
                    "airCtrlOn": false,
                    "airTemp": { "value": "LO", "unit": 1 },
                    "defrost": false,
                    "fuelLevel": 82,
                    "dte": { "value": 395, "unit": 3 },
                    "battery": { "batSoc": 91 }
                  }
                }
                """.trimIndent()
            )
        )

        val status = client.getVehicleStatus(credentials, token, vehicle, forceRefresh = true)
        assertEquals(true, status.isLocked)
        assertEquals(false, status.engineRunning)
        assertEquals(com.quicklink.hyundai.model.TempScale.LO, status.targetTempF)
        assertEquals(82, status.fuelLevelPercent)
        assertEquals(395, status.fuelRangeMiles)
        assertEquals(91, status.battery12vPercent)

        val req = server.takeRequest()
        assertEquals("true", req.getHeader("REFRESH"))
        assertTrue(req.path!!.endsWith("/rcs/rvs/vehicleStatus"))
    }

    @Test
    fun startEngineIce_encodesHiAndLoStrings() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).addHeader("tmsTid", "tx-hi").setBody(""))
        server.enqueue(MockResponse().setResponseCode(200).addHeader("tmsTid", "tx-lo").setBody(""))

        client.startEngine(
            credentials,
            token,
            vehicle,
            ClimateOptions(temperatureF = com.quicklink.hyundai.model.TempScale.HI, durationMinutes = 10)
        )
        client.startEngine(
            credentials,
            token,
            vehicle,
            ClimateOptions(temperatureF = com.quicklink.hyundai.model.TempScale.LO, durationMinutes = 5)
        )

        val hiReq = server.takeRequest()
        val hiBody = Json.parseToJsonElement(hiReq.body.readUtf8()).jsonObject
        assertEquals("HI", hiBody["airTemp"]!!.jsonObject["value"]!!.jsonPrimitive.content)

        val loReq = server.takeRequest()
        val loBody = Json.parseToJsonElement(loReq.body.readUtf8()).jsonObject
        assertEquals("LO", loBody["airTemp"]!!.jsonObject["value"]!!.jsonPrimitive.content)
        assertEquals(5, loBody["igniOnDuration"]!!.jsonPrimitive.int)
    }
}
