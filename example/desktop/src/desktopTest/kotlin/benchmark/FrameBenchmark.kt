// Copyright 2026, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
@file:OptIn(InternalComposeTracingApi::class)

package benchmark

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composer
import androidx.compose.runtime.CompositionTracer
import androidx.compose.runtime.InternalComposeTracingApi
import androidx.compose.ui.input.pointer.PointerEventType
import java.io.File
import java.util.Locale

/**
 * One benchmark scenario: a screen and a script of frames played over it.
 *
 * A fresh instance is made for every run, so state the script changes starts over each time.
 */
abstract class Scenario {
    /** Frames rendered before the script starts, to settle the first composition and its effects. */
    open val settleFrames: Int = 60

    @Composable
    abstract fun Content()

    /** The measured frames. */
    abstract fun Driver.script()
}

/** Plays a script over a [BenchScene] and keeps what each frame cost. */
class Driver internal constructor(
    private val scene: BenchScene,
    private val tracer: CompositionTracer?,
    private val sink: (FrameCost) -> Unit,
) {
    val widthDp: Float get() = scene.widthDp.toFloat()
    val heightDp: Float get() = scene.heightDp.toFloat()

    /** Renders [count] frames with no input. */
    fun frames(count: Int) = repeat(count) { sink(scene.frame()) }

    /** Runs [change] (usually a state write) in the next frame's input phase, then renders it. */
    fun step(change: () -> Unit) = sink(scene.frame(change))

    /**
     * A finger drag from ([x], [fromY]) to ([x], [toY]) over [frames] frames, released on the last
     * one, so the list flings with the drag's speed.
     */
    fun drag(x: Float, fromY: Float, toY: Float, frames: Int) {
        sink(scene.frame { scene.touch(PointerEventType.Press, x, fromY) })
        for (i in 1..frames) {
            val y = fromY + (toY - fromY) * i / frames
            sink(
                scene.frame {
                    scene.touch(PointerEventType.Move, x, y)
                    if (i == frames) scene.touch(PointerEventType.Release, x, y)
                },
            )
        }
    }

    /** Renders the frames of [block] without measuring or counting them. */
    fun unmeasured(block: Driver.() -> Unit) {
        if (tracer != null) Composer.setTracer(null)
        try {
            Driver(scene, tracer = null) {}.block()
        } finally {
            if (tracer != null) Composer.setTracer(tracer)
        }
    }

    /** A tap at ([x], [y]): press in one frame, release in the next. */
    fun tap(x: Float, y: Float) {
        sink(scene.frame { scene.touch(PointerEventType.Press, x, y) })
        sink(scene.frame { scene.touch(PointerEventType.Release, x, y) })
    }
}

/**
 * Runs [scenario] [warmupRuns] times to warm the JIT, then [measuredRuns] times measuring each
 * frame, then once more counting which composable functions ran. Prints and saves the result.
 */
fun benchmark(
    name: String,
    warmupRuns: Int = 10,
    measuredRuns: Int = 15,
    scenario: () -> Scenario,
): BenchmarkResult {
    repeat(warmupRuns) { play(scenario()) {} }

    val nanos = ArrayList<Long>()
    var allocated = 0L
    repeat(measuredRuns) {
        System.gc()
        play(scenario()) { cost ->
            nanos += cost.nanos
            allocated += cost.allocatedBytes
        }
    }

    // Counted in a run of its own: the tracer slows every composable down.
    val counter = ComposableCounter()
    var countedFrames = 0
    try {
        play(scenario(), tracer = counter) { countedFrames++ }
    } finally {
        Composer.setTracer(null)
    }

    val sorted = nanos.sorted()
    val result = BenchmarkResult(
        name = name,
        frames = sorted.size / measuredRuns,
        medianMs = sorted.percentile(0.5),
        p90Ms = sorted.percentile(0.9),
        p99Ms = sorted.percentile(0.99),
        maxMs = sorted.last() / 1e6,
        allocKbPerFrame = allocated / 1024.0 / sorted.size,
        composablesPerFrame = counter.total.toDouble() / countedFrames,
        topComposables = counter.top(TOP_COMPOSABLES),
        topRoots = counter.topRoots(TOP_ROOTS),
        topLibrary = counter.topInclusive(TOP_LIBRARY),
    )
    result.report()
    return result
}

private fun play(scenario: Scenario, tracer: CompositionTracer? = null, sink: (FrameCost) -> Unit) {
    BenchScene { scenario.Content() }.use { scene ->
        repeat(scenario.settleFrames) { scene.frame() }
        if (tracer != null) Composer.setTracer(tracer)
        with(scenario) { Driver(scene, tracer, sink).script() }
    }
}

private fun List<Long>.percentile(p: Double): Double = this[((size - 1) * p).toInt()] / 1e6

/** Counts the composable functions whose body ran (skipped ones are not traced), by source location. */
private class ComposableCounter : CompositionTracer {
    private val counts = HashMap<String, Int>()
    private val roots = HashMap<String, Int>()
    private val stack = ArrayList<String>()
    private val inclusive = HashMap<String, Int>()
    private val seen = HashSet<String>()
    var total = 0
        private set

    override fun isTraceInProgress(): Boolean = true

    override fun traceEventStart(key: Int, dirty1: Int, dirty2: Int, info: String) {
        total++
        counts.merge(info, 1, Int::plus)
        // The outermost body of a pass is the scope that was invalidated and recomposed.
        if (stack.isEmpty()) roots.merge(info, 1, Int::plus)
        stack += info
        // Charges this body to every library composable it runs under, each once.
        seen.clear()
        for (frame in stack) {
            if (frame.startsWith(LIBRARY_PREFIX) && seen.add(frame)) inclusive.merge(frame, 1, Int::plus)
        }
    }

    override fun traceEventEnd() {
        stack.removeAt(stack.lastIndex)
    }

    fun top(n: Int): List<Pair<String, Int>> = counts.top(n)

    fun topRoots(n: Int): List<Pair<String, Int>> = roots.top(n)

    /** Library composables by the bodies run in their subtree, with how often each ran itself. */
    fun topInclusive(n: Int): List<Triple<String, Int, Int>> = inclusive.entries.sortedByDescending { it.value }.take(n).map { Triple(it.key, it.value, counts[it.key] ?: 0) }

    private fun Map<String, Int>.top(n: Int) = entries.sortedByDescending { it.value }.take(n).map { it.key to it.value }
}

class BenchmarkResult(
    val name: String,
    val frames: Int,
    val medianMs: Double,
    val p90Ms: Double,
    val p99Ms: Double,
    val maxMs: Double,
    val allocKbPerFrame: Double,
    val composablesPerFrame: Double,
    val topComposables: List<Pair<String, Int>>,
    val topRoots: List<Pair<String, Int>>,
    val topLibrary: List<Triple<String, Int, Int>>,
) {
    private val columns: List<Double> get() = listOf(medianMs, p90Ms, p99Ms, maxMs, allocKbPerFrame, composablesPerFrame)

    fun report() {
        val dir = File(System.getProperty("benchmark.reportDir") ?: "build/reports/benchmark").apply { mkdirs() }
        val baseline = loadBaseline()[name]
        val text = buildString {
            appendLine("== $name: $frames frames per run")
            COLUMN_NAMES.forEachIndexed { i, column ->
                val value = columns[i]
                val delta = baseline?.getOrNull(i)?.let { old -> "  (was ${old.fmt()}, ${percentChange(old, value)})" } ?: ""
                appendLine("  ${column.padEnd(22)} ${value.fmt()}$delta")
            }
            appendLine("  recomposed scopes (where each pass started), most frequent first:")
            topRoots.forEach { (info, count) -> appendLine("    ${count.toString().padStart(7)}  $info") }
            appendLine("  library composables by bodies run in their subtree (calls, subtree per call):")
            topLibrary.forEach { (info, subtree, calls) ->
                val perCall = if (calls == 0) "" else String.format(Locale.ROOT, "%7.1f", subtree.toDouble() / calls)
                appendLine("    ${subtree.toString().padStart(7)}  ${calls.toString().padStart(5)}  $perCall  $info")
            }
            appendLine("  composables run in one pass, most frequent first:")
            topComposables.forEach { (info, count) -> appendLine("    ${count.toString().padStart(7)}  $info") }
        }
        println(text)
        File(dir, "$name.txt").writeText(text)
        val summary = File(dir, "summary.tsv")
        // One test JVM per Gradle run: start the summary afresh on its first result.
        if (!summaryStarted) {
            summaryStarted = true
            summary.delete()
        }
        if (!summary.exists()) summary.writeText((listOf("scenario") + COLUMN_NAMES).joinToString("\t") + "\n")
        summary.appendText((listOf(name) + columns.map { it.fmt() }).joinToString("\t") + "\n")
    }

    private companion object {
        var summaryStarted = false

        val COLUMN_NAMES = listOf("median ms", "p90 ms", "p99 ms", "max ms", "alloc KB/frame", "composables/frame")

        fun Double.fmt(): String = String.format(Locale.ROOT, "%.3f", this)

        fun percentChange(old: Double, new: Double): String = if (old == 0.0) "n/a" else String.format(Locale.ROOT, "%+.1f%%", (new - old) / old * 100)

        fun loadBaseline(): Map<String, List<Double>> {
            val path = System.getProperty("benchmark.baseline").orEmpty()
            if (path.isEmpty()) return emptyMap()
            return File(path).readLines().drop(1).filter { it.isNotBlank() }.associate { line ->
                val cells = line.split('\t')
                cells[0] to cells.drop(1).map { it.toDouble() }
            }
        }
    }
}

private const val TOP_COMPOSABLES = 70
private const val TOP_ROOTS = 15
private const val TOP_LIBRARY = 40
private const val LIBRARY_PREFIX = "io.github.suqi8.coui.kmp."
