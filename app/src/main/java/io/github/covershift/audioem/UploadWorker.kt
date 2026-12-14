package io.github.covershift.audioem

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

class UploadWorker(context: Context, params: WorkerParameters): Worker(context,params) {
    override fun doWork(): Result {
        val payload = inputData.getString("payload") ?: return Result.failure()
        val token = try { ReceiverConfig.token(applicationContext) } catch (_: Exception) { return Result.failure() }
        val endpoint = ReceiverConfig.endpoint(applicationContext)
        if (endpoint.isBlank()) return Result.failure()
        val connection = try { URL(endpoint).openConnection() as HttpsURLConnection }
            catch (_: Exception) { return Result.failure() }
        return try {
            connection.requestMethod = "POST"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 12000
            connection.readTimeout = 12000
            connection.doOutput = true
            connection.setRequestProperty("Authorization","Bearer "+token)
            connection.setRequestProperty("Content-Type","application/json")
            connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            when (connection.responseCode) {
                200,201 -> {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    if (JSONObject(response).optString("id") == JSONObject(payload).getString("id")) Result.success() else Result.failure()
                }
                408,429,500,502,503,504 -> retryOrFail()
                else -> Result.failure()
            }
        } catch (_: Exception) { retryOrFail() }
        finally { connection.disconnect() }
    }
    private fun retryOrFail(): Result = if (runAttemptCount < 8) Result.retry() else Result.failure()
}
