package io.github.aamir2020.horizons.horizons

import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import java.nio.charset.StandardCharsets

class HorizonsClient(
    private val restClient: RestClient,
    private val queryMapper: HorizonsQueryMapper,
) {
    fun fetchVectors(request: HorizonsVectorRequest): HorizonsClientResult {
        val queryParameters = queryMapper.toQueryParameters(request)

        return try {
            restClient
                .get()
                .uri { uriBuilder ->
                    queryParameters.forEach(uriBuilder::queryParam)
                    uriBuilder.build()
                }.exchange { _, response ->
                    val body = response.body.readAllBytes().toString(StandardCharsets.UTF_8)

                    if (response.statusCode.is2xxSuccessful) {
                        HorizonsClientResult.Success(body)
                    } else {
                        HorizonsClientResult.HttpFailure(response.statusCode.value(), body)
                    }
                }
        } catch (exception: RestClientException) {
            HorizonsClientResult.TransportFailure(
                message = exception.message ?: "Horizons request failed",
                cause = exception,
            )
        }
    }
}

sealed interface HorizonsClientResult {
    data class Success(
        val body: String,
    ) : HorizonsClientResult

    data class HttpFailure(
        val statusCode: Int,
        val body: String,
    ) : HorizonsClientResult

    data class TransportFailure(
        val message: String,
        val cause: Throwable,
    ) : HorizonsClientResult
}
