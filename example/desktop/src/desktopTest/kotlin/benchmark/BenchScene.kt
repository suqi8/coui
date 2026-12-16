// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
@file:OptIn(ExperimentalCoroutinesApi::class, ExperimentalComposeUiApi::class, InternalComposeUiApi::class)

package benchmark

import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asComposeCanvas
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.scene.ComposeScene
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import org.jetbrains.skia.PictureRecorder
import org.jetbrains.skia.Rect
import java.lang.management.ManagementFactory

/**
 * A headless Compose scene driven frame by frame on the calling thread.
 *
 * A frame runs what the UI thread runs on a device: input dispatch, composition, layout and
 * recording the draw commands. The recording is thrown away instead of rasterised: on Android the
 * RenderThread and the GPU rasterise, and the desktop software rasteriser says nothing about them.
 *
 * Coroutines run on a test dispatcher whose virtual clock moves with the frame clock, so effects
 * that `delay` land on the same frame in every run.
 */
class BenchScene(
    val widthDp: Int = 412,
    val heightDp: Int = 915,
    val density: Float = 3f,
    content: @Composable () -> Unit,
) : AutoCloseable {
    private val scheduler = TestCoroutineScheduler()
    private val widthPx = (widthDp * density).toInt()
    private val heightPx = (heightDp * density).toInt()
    private val image = ImageComposeScene(
        width = widthPx,
        height = heightPx,
        density = Density(density),
        coroutineContext = StandardTestDispatcher(scheduler),
        content = content,
    )

    // ImageComposeScene rasterises every frame; render its scene into a throwaway recording instead.
    private val scene = ImageComposeScene::class.java.getDeclaredField("scene")
        .apply { isAccessible = true }
        .get(image) as ComposeScene
    private val recorder = PictureRecorder()
    private val bounds = Rect.makeWH(widthPx.toFloat(), heightPx.toFloat())

    /** The frame clock, in nanoseconds. */
    var nanoTime: Long = 0L
        private set

    /** Runs one frame: [input] (pointer events, state writes), then the frame itself. Returns its cost. */
    fun frame(input: () -> Unit = {}): FrameCost {
        nanoTime += FRAME_NANOS
        scheduler.advanceTimeBy(FRAME_MILLIS)
        scheduler.runCurrent()
        val allocStart = allocatedBytes()
        val start = System.nanoTime()
        input()
        Snapshot.sendApplyNotifications()
        val canvas = recorder.beginRecording(bounds)
        scene.render(canvas.asComposeCanvas(), nanoTime)
        recorder.finishRecordingAsPicture().close()
        // Effects launched by this frame start right away, as they would on the main looper.
        scheduler.runCurrent()
        val nanos = System.nanoTime() - start
        return FrameCost(nanos, allocatedBytes() - allocStart)
    }

    /** Sends a touch event at ([xDp], [yDp]) stamped with the frame clock. */
    fun touch(type: PointerEventType, xDp: Float, yDp: Float) {
        image.sendPointerEvent(
            eventType = type,
            position = Offset(xDp * density, yDp * density),
            timeMillis = nanoTime / 1_000_000,
            type = PointerType.Touch,
        )
    }

    override fun close() {
        recorder.close()
        image.close()
    }

    companion object {
        const val FRAME_MILLIS = 16L
        const val FRAME_NANOS = FRAME_MILLIS * 1_000_000

        private val threadBean = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean

        private fun allocatedBytes(): Long = threadBean.getThreadAllocatedBytes(Thread.currentThread().id)
    }
}

/** What one frame cost on the UI thread. */
class FrameCost(val nanos: Long, val allocatedBytes: Long)
