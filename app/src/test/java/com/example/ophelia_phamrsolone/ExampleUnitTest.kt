package com.example.ophelia_phamrsolone.repository

import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Timeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.IOException

class ApiCallsTest {
    private val events = mutableListOf<String>()
    private val callback = object : ApiCalls.ResultCallback<String>, ApiCalls.ActionCallback {
        override fun onSuccess(data: String) { events.add(data) }
        override fun onSuccess() { events.add("ok") }
        override fun onError(message: String) { events.add(message) }
    }

    @Test fun requestReturnsBody() {
        ApiCalls.request(TestCall(Response.success("data")), "Lỗi", callback)
        assertEquals(listOf("data"), events)
    }

    @Test fun emptyBodyOnlySucceedsForAction() {
        val empty = Response.success<String>(204, null)
        ApiCalls.request(TestCall(empty), "Thiếu dữ liệu", callback)
        ApiCalls.action(TestCall(empty), "Lỗi", callback)
        assertEquals(listOf("Thiếu dữ liệu (HTTP 204)", "ok"), events)
    }

    @Test fun serverErrorNeverSignalsSuccess() {
        val failure = Response.error<String>(403, "forbidden".toResponseBody())
        ApiCalls.action(TestCall(failure), "Lỗi", callback)
        ApiCalls.request(TestCall(failure), "Lỗi", callback)
        assertEquals(listOf("Lỗi (HTTP 403)", "Lỗi (HTTP 403)"), events)
    }

    @Test fun networkFailureDoesNotExposeExceptionDetails() {
        ApiCalls.request(TestCall(null), "Lỗi", callback)
        ApiCalls.action(TestCall(null), "Lỗi", callback)
        assertEquals(2, events.size)
        assertTrue(events.all { it.startsWith("Không thể kết nối") && "offline" !in it })
    }

    private class TestCall(private val response: Response<String>?) : Call<String> {
        override fun enqueue(callback: Callback<String>) {
            if (response == null) callback.onFailure(this, IOException("offline"))
            else callback.onResponse(this, response)
        }

        override fun execute(): Response<String> = error("Only enqueue is expected")
        override fun clone() = TestCall(response)
        override fun request(): Request = error("No network")
        override fun timeout() = Timeout.NONE
        override fun cancel() = Unit
        override fun isExecuted() = false
        override fun isCanceled() = false
    }
}
