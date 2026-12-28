package com.tored.bridgelauncher.api2.server.endpoints

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.tored.bridgelauncher.api2.server.HTTPStatusCode
import com.tored.bridgelauncher.api2.server.IBridgeServerEndpoint
import com.tored.bridgelauncher.api2.server.errorResponse
import com.tored.bridgelauncher.api2.server.jsonResponse
import com.tored.bridgelauncher.api2.server.stringQueryParamOrNull
import com.tored.bridgelauncher.services.calllog.CallLogHolder
import com.tored.bridgelauncher.services.calllog.SerializableCall
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BridgeAPIEndpointCallLogResponse(
    val calls: List<SerializableCall>,
)

class CallLogEndpoint(private val _callLog: CallLogHolder) : IBridgeServerEndpoint
{
    override suspend fun handle(req: WebResourceRequest): WebResourceResponse
    {
        if (!_callLog.canRead)
            return errorResponse(HTTPStatusCode.Forbidden, "Bridge doesn't have the call log permission.")

        val limit = req.url.stringQueryParamOrNull(QUERY_LIMIT)?.toIntOrNull()?.takeIf { it > 0 } ?: DEFAULT_LIMIT

        return jsonResponse(
            Json.encodeToString(
                BridgeAPIEndpointCallLogResponse.serializer(),
                BridgeAPIEndpointCallLogResponse(_callLog.getCalls(limit)),
            )
        )
    }

    companion object
    {
        const val QUERY_LIMIT = "limit"
        private const val DEFAULT_LIMIT = 100
    }
}
