package org.recoverytrack.app.data

import org.recoverytrack.app.logic.AppReleaseInfo
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

object ApiClient {
    fun postSubscribe(jsonBody: String): Result<Unit> {
        return try {
            val connection = open(AppReleaseInfo.SUBSCRIBE_URL, "POST")
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.instanceFollowRedirects = false
            connection.outputStream.use { stream ->
                stream.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            val code = connection.responseCode
            connection.disconnect()
            if (code in 200..299) Result.success(Unit) else Result.failure(IOException("server"))
        } catch (_: Exception) {
            Result.failure(IOException("network"))
        }
    }

    fun getLatest(): Result<String> = get(AppReleaseInfo.LATEST_URL)

    fun getText(url: String): Result<String> = get(url)

    private fun get(url: String): Result<String> {
        return try {
            val connection = open(url, "GET")
            val code = connection.responseCode
            if (code !in 200..299) {
                connection.disconnect()
                return Result.failure(IOException("server"))
            }
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            connection.disconnect()
            Result.success(body)
        } catch (_: Exception) {
            Result.failure(IOException("network"))
        }
    }

    private fun open(url: String, method: String): HttpURLConnection {
        val connection = (URL(url).openConnection() as HttpURLConnection)
        connection.requestMethod = method
        connection.connectTimeout = 12_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", AppReleaseInfo.USER_AGENT)
        return connection
    }
}
