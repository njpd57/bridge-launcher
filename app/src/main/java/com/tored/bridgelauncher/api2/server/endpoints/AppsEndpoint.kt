package com.tored.bridgelauncher.api2.server.endpoints

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.tored.bridgelauncher.api2.server.BridgeAPIEndpointAppsResponse
import com.tored.bridgelauncher.api2.server.HTTPStatusCode
import com.tored.bridgelauncher.api2.server.HttpResponseException
import com.tored.bridgelauncher.api2.server.IBridgeServerEndpoint
import com.tored.bridgelauncher.api2.server.jsonResponse
import com.tored.bridgelauncher.services.apps.InstalledAppsHolder
import kotlinx.serialization.json.Json

class AppsEndpoint(private val _installedApps: InstalledAppsHolder) : IBridgeServerEndpoint
{
    override suspend fun handle(req: WebResourceRequest): WebResourceResponse
    {
        // projects take apps that are not on the list for uninstalled, so a partial one must not be served
        if (!_installedApps.awaitInitialLoad())
            throw HttpResponseException(HTTPStatusCode.ServiceUnavailable, "The apps are still loading. Try again.")

        return jsonResponse(
            Json.encodeToString(
                BridgeAPIEndpointAppsResponse.serializer(),
                BridgeAPIEndpointAppsResponse(
                    apps = _installedApps.packageNameToInstalledAppMap.values.map { it.toSerializable() },
                )
            )
        )
    }
}