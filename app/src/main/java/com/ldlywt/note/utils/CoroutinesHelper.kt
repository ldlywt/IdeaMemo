package com.ldlywt.note.utils

import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

suspend fun <T> withIO(block: suspend CoroutineScope.() -> T, ): T {
    return withContext(Dispatchers.IO, block)
}

suspend fun <T> withMain(block: suspend CoroutineScope.() -> T, ): T {
    return withContext(Dispatchers.Main, block)
}

/**
 * lunchIo/lunchMain 是「发出去就不管」的裸 scope：此前无异常处理，runner 里
 * 任何未捕获异常都会直接崩 App（全仓 39 处调用点）。统一加
 * SupervisorJob + CoroutineExceptionHandler 兜底：记录日志后吞掉，不崩；
 * 调用点签名不变。需要把失败反馈给用户的地方仍应自己 try-catch，
 * 这里只是最后一道防线（CancellationException 不会进 handler，正常取消不受影响）。
 */
private val lunchExceptionHandler = CoroutineExceptionHandler { _, throwable ->
    Log.e("CoroutinesHelper", "Uncaught exception in lunchIo/lunchMain", throwable)
}

fun lunchIo(runner: suspend CoroutineScope.() -> Unit) =
    CoroutineScope(Dispatchers.IO + SupervisorJob() + lunchExceptionHandler).launch { runner.invoke(this) }

fun lunchMain(runner: suspend CoroutineScope.() -> Unit) =
    CoroutineScope(Dispatchers.Main + SupervisorJob() + lunchExceptionHandler).launch { runner.invoke(this) }

suspend fun <A, B> Iterable<A>.pmap(f: suspend (A) -> B): List<B> = coroutineScope {
    map { async { f(it) } }.awaitAll()
}
