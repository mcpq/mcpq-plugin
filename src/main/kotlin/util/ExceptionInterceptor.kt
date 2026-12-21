package com.github.mcpq.main.util

import io.grpc.ForwardingServerCall
import io.grpc.Metadata
import io.grpc.ServerCall
import io.grpc.ServerCallHandler
import io.grpc.ServerInterceptor
import io.grpc.Status
import com.github.mcpq.main.MCPQPlugin

/**
 * Log all exceptions thrown from gRPC endpoints, and adjust Status for known exceptions.
 * Adapted from https://github.com/grpc/grpc-kotlin/issues/141
 */
class ExceptionInterceptor(val plugin: MCPQPlugin) : ServerInterceptor {

    /**
     * When closing a gRPC call, extract any error status information to top-level fields. Also
     * log the cause of errors.
     */
    private inner class ExceptionTranslatingServerCall<ReqT, RespT>(
        delegate: ServerCall<ReqT, RespT>
    ) : ForwardingServerCall.SimpleForwardingServerCall<ReqT, RespT>(delegate) {

        override fun close(status: Status, trailers: Metadata) {
            if (status.isOk) {
                return super.close(status, trailers)
            }
            if (status.code == Status.Code.CANCELLED) {
                // the client closed the call (e.g. a script with event streams ended): normal
                plugin.debug { status.cause.toString() }
            } else {
                plugin.error { status.cause.toString() }
            }
            super.close(status, trailers)
        }
    }

    override fun <ReqT : Any, RespT : Any> interceptCall(
        call: ServerCall<ReqT, RespT>,
        headers: Metadata,
        next: ServerCallHandler<ReqT, RespT>
    ): ServerCall.Listener<ReqT> {
        return next.startCall(ExceptionTranslatingServerCall(call), headers)
    }
}
